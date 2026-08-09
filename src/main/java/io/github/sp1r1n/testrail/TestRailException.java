package io.github.sp1r1n.testrail;

/**
 * Thrown when TestRail rejects a request or is unreachable.
 *
 * <p>Unchecked on purpose: reporting failures surface inside a TestNG listener, which cannot
 * declare checked exceptions, and the listener converts them to log output rather than letting
 * a reporting problem fail an otherwise green suite.
 */
public class TestRailException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public TestRailException(String message) {
        this(message, 0, null);
    }

    public TestRailException(String message, Throwable cause) {
        this(message, 0, cause);
    }

    public TestRailException(String message, int statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    /** HTTP status that caused the failure, or 0 when the request never got a response. */
    public int statusCode() {
        return statusCode;
    }
}
