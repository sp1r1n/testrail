package io.github.sp1r1n.testrail;

/**
 * TestRail's built-in result statuses and their ids.
 *
 * <p>Ids 1&ndash;5 are fixed in every TestRail instance. Custom statuses start at 6 and vary per
 * instance, so they are deliberately not modelled here &mdash; pass the id directly when you
 * need one.
 */
public enum Status {

    PASSED(1),
    BLOCKED(2),
    UNTESTED(3),
    RETEST(4),
    FAILED(5);

    private final int code;

    Status(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    /**
     * @throws IllegalArgumentException if the id is not one of the built-in statuses
     */
    public static Status fromCode(int code) {
        for (Status status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown TestRail status id: " + code);
    }
}
