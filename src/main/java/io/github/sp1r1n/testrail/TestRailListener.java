package io.github.sp1r1n.testrail;

import io.github.sp1r1n.testrail.models.Result;
import io.github.sp1r1n.testrail.models.ResultBody;
import io.github.sp1r1n.testrail.models.Results;
import io.github.sp1r1n.testrail.models.Run;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reports TestNG results to TestRail.
 *
 * <p>Install it the usual way and annotate the tests that map to TestRail cases:
 *
 * <pre>{@code
 * @Listeners(TestRailListener.class)
 * public class CheckoutTest {
 *
 *     @Test
 *     @TestCase(1042)
 *     public void guestCanCheckOut() { … }
 * }
 * }</pre>
 *
 * <p>Configuration comes from {@link TestRailConfig}, which reads system properties and
 * environment variables — TestNG builds listeners reflectively, so there is nothing to pass in.
 *
 * <h2>Design notes</h2>
 * <ul>
 *   <li><b>Results are batched.</b> They accumulate in memory and go out as a single
 *       {@code add_results_for_cases} request per context, rather than one request per test.
 *       On a suite of a few hundred tests that is the difference between one HTTP round trip
 *       and several hundred.</li>
 *   <li><b>The worst status wins.</b> When several tests map to the same case, or a test is
 *       retried, the case ends up reflecting the most severe outcome — a green retry does not
 *       paper over a red first attempt.</li>
 *   <li><b>Reporting never fails the suite.</b> Every TestRail interaction is caught and
 *       logged. An unreachable TestRail is a reporting problem, not a test failure, and it
 *       must not turn a green build red.</li>
 * </ul>
 */
public class TestRailListener implements ITestListener, ISuiteListener {

    private static final Logger log = LoggerFactory.getLogger(TestRailListener.class);

    private static final DateTimeFormatter RUN_NAME_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");

    /** Longest failure message copied into a TestRail comment. */
    private static final int MAX_COMMENT_CHARS = 4_000;

    /** Set through {@link #useRun(int)} before the suite starts. */
    private static volatile Integer runIdOverride;

    private final TestRailConfig config;
    private final Map<Integer, Result> pendingByCaseId = new ConcurrentHashMap<>();

    private volatile TestRailClient client;
    private volatile Integer runId;
    private boolean initialized;
    private boolean createdRun;

    /** Used by TestNG. Reads configuration from system properties and the environment. */
    public TestRailListener() {
        this(TestRailConfig.fromEnvironment());
    }

    /** Used by tests and by projects that register listeners programmatically. */
    public TestRailListener(TestRailConfig config) {
        this.config = config;
    }

    /**
     * Reports into an existing run, overriding configuration. Call it before the suite starts
     * — for instance from a {@code @BeforeSuite} in a base class, or from a build step that
     * created the run itself.
     */
    public static void useRun(int runId) {
        runIdOverride = runId;
        log.info("TestRail run id overridden: {}", runId);
    }

    /** Clears an override set by {@link #useRun(int)}. Mainly useful between tests. */
    public static void clearRunOverride() {
        runIdOverride = null;
    }

    /** The run results are being reported into, or null when reporting is off. */
    public Integer runId() {
        return runId;
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onStart(ISuite suite) {
        ensureInitialized();
    }

    @Override
    public void onStart(ITestContext context) {
        // Also hooked here because a listener registered through @Listeners may be attached
        // after the suite has already started, in which case onStart(ISuite) never fires.
        ensureInitialized();
    }

    @Override
    public void onFinish(ITestContext context) {
        flush();
    }

    @Override
    public void onFinish(ISuite suite) {
        flush();
        closeRunIfRequested();
        TestRailClient current = client;
        if (current != null) {
            current.close();
            client = null;
        }
    }

    private synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        initialized = true;

        if (!config.isEnabled()) {
            log.info("TestRail reporting is disabled; results will not be sent.");
            return;
        }

        try {
            client = new TestRailClient(config);
            runId = resolveRunId();
        } catch (RuntimeException e) {
            log.error("TestRail reporting is disabled for this run: {}", e.getMessage(), e);
            client = null;
            runId = null;
        }

        if (runId == null) {
            log.warn("No TestRail run available; results will not be sent. "
                    + "Set testrail.runId, or set testrail.projectId and testrail.suiteId "
                    + "so a run can be created.");
        }
    }

    /**
     * @return the run to report into, or null when neither an existing run nor enough
     *         configuration to create one was supplied
     */
    private Integer resolveRunId() {
        Integer override = runIdOverride;
        if (override != null) {
            log.info("Reporting into TestRail run {} (override)", override);
            return override;
        }
        if (config.runId().isPresent()) {
            Integer configured = config.runId().get();
            log.info("Reporting into TestRail run {} (configured)", configured);
            return configured;
        }
        if (config.projectId().isEmpty() || config.suiteId().isEmpty()) {
            return null;
        }

        String name = config.runName() + " " + RUN_NAME_TIMESTAMP.format(LocalDateTime.now());
        Run created = client.execute(
                client.runs().addRun(config.projectId().get(), Run.of(config.suiteId().get(), name)));
        createdRun = true;
        log.info("Created TestRail run {} '{}'", created.id, name);
        return created.id;
    }

    // ------------------------------------------------------------------ result capture

    @Override
    public void onTestSuccess(ITestResult result) {
        record(result, Status.PASSED);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        record(result, Status.FAILED);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        // TestRail has no "skipped"; BLOCKED is the conventional stand-in, and it keeps the
        // case visibly unverified instead of silently counting as untested.
        record(result, Status.BLOCKED);
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
        record(result, Status.FAILED);
    }

    private void record(ITestResult testResult, Status status) {
        if (client == null || runId == null) {
            return;
        }
        Method method = testMethod(testResult);
        if (method == null) {
            return;
        }
        TestCase testCase = method.getAnnotation(TestCase.class);
        if (testCase == null) {
            return; // Not mapped to TestRail — nothing to report.
        }

        Defects defects = method.getAnnotation(Defects.class);
        String comment = commentFor(testResult, status);

        for (int caseId : testCase.value()) {
            Result candidate = Result.forCase(caseId, status).withComment(comment);
            if (defects != null) {
                candidate.withDefects(defects.value());
            }
            pendingByCaseId.merge(caseId, candidate, TestRailListener::worse);
        }
    }

    private static Method testMethod(ITestResult result) {
        return result.getMethod() == null || result.getMethod().getConstructorOrMethod() == null
                ? null
                : result.getMethod().getConstructorOrMethod().getMethod();
    }

    private static String commentFor(ITestResult result, Status status) {
        String name = result.getMethod().getQualifiedName();
        if (status == Status.PASSED) {
            return "Automated: " + name;
        }
        Throwable throwable = result.getThrowable();
        if (throwable == null) {
            return "Automated: " + name + " — " + status;
        }
        String detail = throwable.getClass().getName()
                + (throwable.getMessage() == null ? "" : ": " + throwable.getMessage());
        String comment = "Automated: " + name + "\n" + detail;
        return comment.length() > MAX_COMMENT_CHARS
                ? comment.substring(0, MAX_COMMENT_CHARS) + "…"
                : comment;
    }

    /** Keeps whichever result is more severe, so a passing retry cannot mask a failure. */
    private static Result worse(Result current, Result candidate) {
        return severity(candidate.statusId) > severity(current.statusId) ? candidate : current;
    }

    private static int severity(Integer statusId) {
        if (statusId == null) {
            return 0;
        }
        if (statusId == Status.FAILED.code()) {
            return 3;
        }
        if (statusId == Status.BLOCKED.code()) {
            return 2;
        }
        if (statusId == Status.RETEST.code()) {
            return 1;
        }
        return 0;
    }

    // ------------------------------------------------------------------ submission

    /**
     * Sends everything collected so far in one request and clears the buffer, so a second call
     * with nothing new is a no-op. Called per test context, then once more when the suite ends.
     */
    private void flush() {
        TestRailClient current = client;
        Integer run = runId;
        if (current == null || run == null || pendingByCaseId.isEmpty()) {
            return;
        }

        // Drain first: if submission fails, results are dropped rather than resent forever,
        // and the failure is logged loudly.
        Map<Integer, Result> batch = new LinkedHashMap<>(pendingByCaseId);
        batch.keySet().forEach(pendingByCaseId::remove);

        try {
            List<Result> results = config.isSkipAssignedResults()
                    ? withoutAssigned(current, run, batch)
                    : new ArrayList<>(batch.values());

            if (results.isEmpty()) {
                log.info("All {} TestRail case(s) already have assigned results; nothing sent.",
                        batch.size());
                return;
            }

            Results sent = current.execute(current.results().addResultsForCases(run, new ResultBody(results)));
            log.info("Reported {} result(s) to TestRail run {} ({} accepted)",
                    results.size(), run, sent.items().size());
        } catch (RuntimeException e) {
            log.error("Failed to report {} result(s) to TestRail run {}: {}",
                    batch.size(), run, e.getMessage(), e);
        }
    }

    /**
     * Drops cases whose latest result someone has taken ownership of.
     *
     * <p>Costs one request per case, which is why it is opt-in: on a large suite the saving in
     * preserved triage rarely justifies the round trips unless the team actually works that way.
     */
    private List<Result> withoutAssigned(TestRailClient current, int run, Map<Integer, Result> batch) {
        List<Result> keep = new ArrayList<>(batch.size());
        for (Map.Entry<Integer, Result> entry : batch.entrySet()) {
            if (hasAssignedResult(current, run, entry.getKey())) {
                log.debug("Case {} has an assigned result in run {}; leaving it untouched.",
                        entry.getKey(), run);
                continue;
            }
            keep.add(entry.getValue());
        }
        return keep;
    }

    private boolean hasAssignedResult(TestRailClient current, int run, int caseId) {
        try {
            Results existing = current.execute(current.results().getResultsForCase(run, caseId));
            return existing.items().stream().anyMatch(Result::isAssigned);
        } catch (TestRailException e) {
            // A case that is not part of the run answers 400; that is not an assignment.
            log.debug("Could not read results for case {} in run {}: {}", caseId, run, e.getMessage());
            return false;
        }
    }

    private void closeRunIfRequested() {
        TestRailClient current = client;
        if (current == null || runId == null || !config.isCloseRunOnFinish()) {
            return;
        }
        if (!createdRun) {
            log.info("Run {} was not created by this listener; leaving it open.", runId);
            return;
        }
        try {
            current.execute(current.runs().closeRun(runId));
            log.info("Closed TestRail run {}", runId);
        } catch (RuntimeException e) {
            log.error("Failed to close TestRail run {}: {}", runId, e.getMessage(), e);
        }
    }
}
