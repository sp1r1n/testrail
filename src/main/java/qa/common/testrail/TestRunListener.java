package qa.common.testrail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import qa.common.testrail.models.Result;
import qa.common.testrail.models.Run;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Optional;

public class TestRunListener implements ITestListener {

    public static boolean isCreateTestRun = false;
    public static String runName = "autotestrun";
    public static Integer suiteId = 0;
    public static Integer projectId = 0;
    private static Logger logger = LoggerFactory.getLogger(TestRunListener.class);
    private static TestRailClient testRailClient = new TestRailClient();
    private static Integer runId = 0;
    private static String defectId = "";

    public static void setRunId(Integer runId) {
        if (TestRunListener.runId == 0) {
            TestRunListener.runId = runId;
            logger.info("Test Run is set manually, ID: " + TestRunListener.runId);
        }
    }

    public static void setDefectId(String defectId) {
        if (TestRunListener.defectId.isEmpty()) {
            TestRunListener.defectId = defectId;
            logger.info("Defect is set manually, ID: " + TestRunListener.defectId);
        }
    }

    public static void createTestRun() {
        if (projectId != 0 && suiteId != 0) {
            if (runId == 0) {
                Run run = new Run();
                run.suite_id = suiteId;
                run.name = runName + " " +
                        DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss").format(LocalDateTime.now());
                try {
                    TestRunListener.runId = testRailClient.testRun.addRun(projectId, run).execute().body().id;
                } catch (IOException e) {
                    e.printStackTrace();
                }
                logger.info("TestRun is created, ID: " + TestRunListener.runId);
                return;
            }
        }
        logger.info("TestRun is not created, please specify projectId or/and suiteId");
    }

    private TestCase getTestCaseAnnotation(ITestResult result) {
        TestCase testCase = result.getMethod().getConstructorOrMethod().getMethod().getAnnotation(TestCase.class);
        return testCase;
    }

    private Defects getDefectsAnnotation(ITestResult result) {
        Defects defects = result.getMethod().getConstructorOrMethod().getMethod().getAnnotation(Defects.class);
        return defects;
    }

    private void setResultsForCases(Result result, TestCase testCase) {
        Arrays.stream(testCase.value()).forEach(id -> {
            try {
                if (testRailClient.testResult.getResultsForCase(TestRunListener.runId, id).execute().body() != null &&
                        !testRailClient.testResult.getResultsForCase(TestRunListener.runId, id).execute().body().isEmpty()) {
                    for (Result r : testRailClient.testResult.getResultsForCase(TestRunListener.runId, id).execute().body()) {
                        try {
                            if (!r.assignedToId.equals(null)) {
                                return;
                            }
                        } catch (NullPointerException e) {
                            continue;
                        }
                    }
                }
                testRailClient.testResult.addResultsForCase(TestRunListener.runId, id, result).execute();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private void sendResult(ITestResult result) {
        try {
            if (TestRunListener.runId == 0) return;
            TestCase testCase = getTestCaseAnnotation(result);
            Defects defects = getDefectsAnnotation(result);
            if (testCase == null) return;
            Status status = result.getStatus() == 1 ? Status.PASSED : result.getStatus() == 2 ? Status.FAILED : Status.BLOCKED;
            Result res = new Result();
            res.status_id = status.getStatusCode();
            Optional.ofNullable(defects).ifPresent(defectsAnnotation -> res.defects = defectsAnnotation.value());
            setResultsForCases(res, testCase);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendFailureResult(ITestResult result) {
        try {
            if (TestRunListener.runId == 0) return;
            TestCase testCase = getTestCaseAnnotation(result);
            if (testCase == null) return;
            Status status = result.getStatus() == 1 ? Status.PASSED : result.getStatus() == 2 ? Status.FAILED : Status.BLOCKED;
            Result res = new Result();
            res.status_id = status.getStatusCode();
            if (TestRunListener.defectId != null && !TestRunListener.defectId.isEmpty()) {
                res.defects = defectId;
            }
            setResultsForCases(res, testCase);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onTestStart(ITestResult iTestResult) {

    }

    @Override
    public void onTestSuccess(ITestResult result) {
        sendResult(result);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        if (defectId.isEmpty()) {
            sendResult(result);
        } else sendFailureResult(result);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        sendResult(result);
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult iTestResult) {

    }

    @Override
    public void onStart(ITestContext iTestContext) {

    }

    @Override
    public void onFinish(ITestContext iTestContext) {

    }
}
