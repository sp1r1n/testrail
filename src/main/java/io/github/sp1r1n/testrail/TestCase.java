package io.github.sp1r1n.testrail;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Links a test method to one or more TestRail cases.
 *
 * <p>{@link TestRailListener} reports a result for every id listed. Methods without this
 * annotation are ignored, so the listener can stay installed suite-wide while only annotated
 * tests reach TestRail.
 *
 * <pre>{@code
 * @Test
 * @TestCase({1042, 1043})
 * public void userCanResetPassword() { … }
 * }</pre>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface TestCase {

    /** TestRail case ids, without the {@code C} prefix shown in the UI. */
    int[] value();
}
