package io.github.sp1r1n.testrail;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Attaches known defect references to the results a test produces.
 *
 * <p>Use it for a test kept in the suite while a bug is open: the result lands in TestRail
 * already linked to the ticket, so triage does not have to rediscover why it failed.
 *
 * <pre>{@code
 * @Test
 * @TestCase(1042)
 * @Defects("JIRA-317")
 * public void userCanResetPassword() { … }
 * }</pre>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Defects {

    /** Comma-separated references, matching the format TestRail's defect field expects. */
    String value();
}
