package io.github.sp1r1n.testrail.models;

/**
 * A page of {@link Suite} entries, as returned by {@code get_suites}. This endpoint is not
 * paginated on every TestRail version, which is why the envelope also accepts a bare array.
 */
public class Suites extends Envelope<Suite> {
}
