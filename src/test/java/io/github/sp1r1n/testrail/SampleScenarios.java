package io.github.sp1r1n.testrail;

import org.testng.SkipException;
import org.testng.annotations.Test;

/**
 * Fixture suite driven by {@link TestRailListenerTest} through a nested TestNG run.
 *
 * <p>Deliberately named so Surefire's default include patterns skip it: these methods are meant
 * to fail, and only the nested run should ever execute them.
 */
public class SampleScenarios {

    @Test
    @TestCase(1001)
    public void mappedAndPassing() {
        // Passes.
    }

    @Test
    @TestCase(1002)
    @Defects("JIRA-7")
    public void mappedAndFailing() {
        throw new AssertionError("expected 2 but was 3");
    }

    @Test
    @TestCase(1003)
    public void mappedAndSkipped() {
        throw new SkipException("environment not ready");
    }

    @Test
    public void notMappedToTestRail() {
        // Passes, but carries no @TestCase, so it must not reach TestRail.
    }

    /** Shares case 1004 with {@link #sharedCaseFailing()} to exercise the merge rule. */
    @Test
    @TestCase(1004)
    public void sharedCasePassing() {
        // Passes.
    }

    @Test
    @TestCase(1004)
    public void sharedCaseFailing() {
        throw new AssertionError("the other half of case 1004 is broken");
    }
}
