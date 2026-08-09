package io.github.sp1r1n.testrail;

import com.google.gson.Gson;
import io.github.sp1r1n.testrail.interceptors.LoggingInterceptor;
import io.github.sp1r1n.testrail.models.Result;
import io.github.sp1r1n.testrail.models.ResultBody;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.testng.ITestNGListener;
import org.testng.TestNG;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Drives a real TestNG suite against a mock TestRail and asserts on what went over the wire.
 *
 * <p>Running TestNG inside TestNG looks odd, but the listener's contract <em>is</em> its
 * interaction with the framework — annotation lookup, callback ordering, the suite lifecycle.
 * Calling the callbacks by hand would test a model of TestNG rather than TestNG.
 */
public class TestRailListenerTest {

    private static final Gson GSON = new Gson();

    private MockWebServer server;

    @BeforeMethod
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        TestRailListener.clearRunOverride();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() throws IOException {
        TestRailListener.clearRunOverride();
        server.shutdown();
    }

    @Test
    public void createsARunAndReportsEveryMappedCaseInOneRequest() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\":7,\"suite_id\":2,\"name\":\"Nightly\"}"));
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        TestRailListener listener = new TestRailListener(config().projectId(1).suiteId(2).build());
        runSampleSuite(listener);

        assertThat(listener.runId()).isEqualTo(7);

        RecordedRequest createRun = server.takeRequest();
        assertThat(createRun.getPath()).isEqualTo("/index.php?/api/v2/add_run/1");
        assertThat(createRun.getBody().readUtf8()).contains("\"suite_id\":2");

        RecordedRequest submit = server.takeRequest();
        assertThat(submit.getPath()).isEqualTo("/index.php?/api/v2/add_results_for_cases/7");

        // One request for the whole suite is the point of batching.
        assertThat(server.getRequestCount()).isEqualTo(2);

        Map<Integer, Result> byCase = submittedResults(submit);
        assertThat(byCase).containsOnlyKeys(1001, 1002, 1003, 1004);
        assertThat(byCase.get(1001).statusId).isEqualTo(Status.PASSED.code());
        assertThat(byCase.get(1002).statusId).isEqualTo(Status.FAILED.code());
        assertThat(byCase.get(1003).statusId).isEqualTo(Status.BLOCKED.code());
    }

    @Test
    public void keepsTheWorstStatusWhenTwoTestsShareACase() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\":7}"));
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        runSampleSuite(new TestRailListener(config().projectId(1).suiteId(2).build()));

        server.takeRequest(); // add_run
        Result shared = submittedResults(server.takeRequest()).get(1004);

        assertThat(shared.statusId)
                .as("a passing test must not mask a failing one on the same case")
                .isEqualTo(Status.FAILED.code());
    }

    @Test
    public void carriesDefectReferencesFromTheAnnotation() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\":7}"));
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        runSampleSuite(new TestRailListener(config().projectId(1).suiteId(2).build()));

        server.takeRequest();
        Map<Integer, Result> byCase = submittedResults(server.takeRequest());

        assertThat(byCase.get(1002).defects).isEqualTo("JIRA-7");
        assertThat(byCase.get(1001).defects).isNull();
    }

    @Test
    public void putsTheFailureMessageInTheComment() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\":7}"));
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        runSampleSuite(new TestRailListener(config().projectId(1).suiteId(2).build()));

        server.takeRequest();
        Map<Integer, Result> byCase = submittedResults(server.takeRequest());

        assertThat(byCase.get(1002).comment)
                .contains("mappedAndFailing")
                .contains("expected 2 but was 3");
    }

    @Test
    public void reusesAConfiguredRunInsteadOfCreatingOne() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        TestRailListener listener = new TestRailListener(config().runId(99).build());
        runSampleSuite(listener);

        assertThat(listener.runId()).isEqualTo(99);
        assertThat(server.getRequestCount()).isEqualTo(1);
        assertThat(server.takeRequest().getPath()).isEqualTo("/index.php?/api/v2/add_results_for_cases/99");
    }

    @Test
    public void honoursAProgrammaticRunOverride() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        TestRailListener.useRun(123);
        TestRailListener listener = new TestRailListener(config().projectId(1).suiteId(2).build());
        runSampleSuite(listener);

        assertThat(listener.runId()).isEqualTo(123);
        assertThat(server.takeRequest().getPath()).isEqualTo("/index.php?/api/v2/add_results_for_cases/123");
    }

    @Test
    public void sendsNothingWhenReportingIsDisabled() throws Exception {
        runSampleSuite(new TestRailListener(config().runId(99).enabled(false).build()));

        assertThat(server.getRequestCount()).isZero();
    }

    @Test
    public void sendsNothingWhenNoRunCanBeResolved() throws Exception {
        // Enabled and reachable, but without a run id or a project/suite pair there is
        // nowhere to report to.
        runSampleSuite(new TestRailListener(config().build()));

        assertThat(server.getRequestCount()).isZero();
    }

    @Test
    public void doesNotFailTheSuiteWhenTestRailIsDown() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(500).setBody("{\"error\":\"boom\"}"));

        TestRailListener listener = new TestRailListener(config().runId(99).build());

        // The assertion is that this returns instead of propagating: a reporting outage must
        // not turn into a build failure.
        runSampleSuite(listener);

        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    @Test
    public void skipsCasesWithAnAssignedResultWhenAskedTo() throws Exception {
        // One get_results_for_case per pending case, then the filtered submission.
        server.enqueue(new MockResponse().setBody("{\"results\":[{\"id\":1,\"assignedto_id\":5}]}")); // 1001
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));                              // 1002
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));                              // 1003
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));                              // 1004
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));                              // submit

        runSampleSuite(new TestRailListener(config().runId(99).skipAssignedResults(true).build()));

        RecordedRequest submit = null;
        for (int i = 0; i < 5; i++) {
            RecordedRequest request = server.takeRequest(5, TimeUnit.SECONDS);
            if (request != null && request.getPath().contains("add_results_for_cases")) {
                submit = request;
            }
        }

        assertThat(submit).isNotNull();
        assertThat(submittedResults(submit)).doesNotContainKey(1001).containsKeys(1002, 1003, 1004);
    }

    @Test
    public void closesTheRunItCreatedWhenConfiguredTo() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"id\":7}"));
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));
        server.enqueue(new MockResponse().setBody("{\"id\":7,\"is_completed\":true}"));

        runSampleSuite(new TestRailListener(
                config().projectId(1).suiteId(2).closeRunOnFinish(true).build()));

        assertThat(server.getRequestCount()).isEqualTo(3);
        server.takeRequest();
        server.takeRequest();
        assertThat(server.takeRequest().getPath()).isEqualTo("/index.php?/api/v2/close_run/7");
    }

    @Test
    public void leavesAPreexistingRunOpen() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"results\":[]}"));

        runSampleSuite(new TestRailListener(config().runId(99).closeRunOnFinish(true).build()));

        // Closing a run somebody else owns would lock them out of adding results.
        assertThat(server.getRequestCount()).isEqualTo(1);
    }

    // ------------------------------------------------------------------ helpers

    private TestRailConfig.Builder config() {
        return TestRailConfig.builder()
                .baseUrl(server.url("/").toString())
                .username("qa@acme.io")
                .apiKey("secret-key")
                .enabled(true)
                .projectId(null)
                .suiteId(null)
                .runId(null)
                .skipAssignedResults(false)
                .closeRunOnFinish(false)
                .logLevel(LoggingInterceptor.Level.NONE);
    }

    private void runSampleSuite(TestRailListener listener) throws IOException {
        TestNG testng = new TestNG();
        testng.setUseDefaultListeners(false);
        testng.setOutputDirectory(Files.createTempDirectory("testng-out").toString());
        testng.setTestClasses(new Class[]{SampleScenarios.class});
        testng.addListener((ITestNGListener) listener);
        testng.run();
    }

    private static Map<Integer, Result> submittedResults(RecordedRequest request) {
        ResultBody body = GSON.fromJson(request.getBody().readUtf8(), ResultBody.class);
        List<Result> results = body.results;
        return results.stream().collect(Collectors.toMap(r -> r.caseId, Function.identity()));
    }
}
