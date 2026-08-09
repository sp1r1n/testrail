package io.github.sp1r1n.testrail.interceptors;

import okhttp3.Headers;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Logs TestRail traffic through SLF4J.
 *
 * <p>Headers carrying credentials are replaced with {@code ██} before anything is written.
 * Test logs are routinely attached to CI artifacts and bug reports, so a Basic-auth header
 * printed verbatim is a credential leak with a long tail.
 *
 * <p>Bodies are truncated at {@value #MAX_BODY_BYTES} bytes; TestRail case listings run to
 * megabytes and would otherwise drown the log.
 */
public final class LoggingInterceptor implements Interceptor {

    /** Longest body fragment written to the log, in bytes. */
    public static final int MAX_BODY_BYTES = 8 * 1024;

    private static final String REDACTED = "██";

    /** Compared case-insensitively. */
    private static final Set<String> REDACTED_HEADERS = Set.of(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key");

    private final Logger logger;
    private volatile Level level;

    public LoggingInterceptor(Level level) {
        this(level, LoggerFactory.getLogger(LoggingInterceptor.class));
    }

    LoggingInterceptor(Level level, Logger logger) {
        this.level = level == null ? Level.BASIC : level;
        this.logger = logger;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level == null ? Level.NONE : level;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Level current = this.level;
        Request request = chain.request();

        if (current == Level.NONE) {
            return chain.proceed(request);
        }

        StringBuilder log = new StringBuilder(256);
        String thread = Thread.currentThread().getName();

        log.append('[').append(thread).append("] --> ")
                .append(request.method()).append(' ').append(request.url());

        if (current.atLeast(Level.HEADERS)) {
            appendHeaders(log, thread, request.headers(), "-->");
        }
        if (current == Level.BODY) {
            appendRequestBody(log, thread, request.body());
        }

        long startNs = System.nanoTime();
        Response response;
        try {
            response = chain.proceed(request);
        } catch (IOException | RuntimeException e) {
            log.append('\n').append('[').append(thread).append("] <-- HTTP FAILED: ").append(e);
            logger.error(log.toString(), e);
            throw e;
        }

        long tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs);
        log.append('\n').append('[').append(thread).append("] <-- ")
                .append(response.code()).append(' ').append(response.message())
                .append(" (").append(tookMs).append("ms)");

        String requestId = response.header("x-request-id");
        if (requestId != null) {
            log.append(" x-request-id: ").append(requestId);
        }

        if (current.atLeast(Level.HEADERS)) {
            appendHeaders(log, thread, response.headers(), "<--");
        }
        if (current == Level.BODY) {
            appendResponseBody(log, thread, response);
        }

        // A non-2xx response is the caller's to handle, but it belongs at WARN either way.
        if (response.isSuccessful()) {
            logger.debug(log.toString());
        } else {
            logger.warn(log.toString());
        }
        return response;
    }

    private void appendHeaders(StringBuilder log, String thread, Headers headers, String arrow) {
        for (int i = 0; i < headers.size(); i++) {
            String name = headers.name(i);
            String value = isSensitive(name) ? REDACTED : headers.value(i);
            log.append('\n').append('[').append(thread).append("] ").append(arrow).append(' ')
                    .append(name).append(": ").append(value);
        }
    }

    private void appendRequestBody(StringBuilder log, String thread, RequestBody body) {
        if (body == null) {
            return;
        }
        try {
            Buffer buffer = new Buffer();
            body.writeTo(buffer);
            long size = buffer.size();

            if (!isPlaintext(buffer)) {
                log.append('\n').append('[').append(thread)
                        .append("] --> (binary ").append(size).append("-byte body omitted)");
                return;
            }
            log.append('\n').append('[').append(thread).append("] --> body: ")
                    .append(readTruncated(buffer, charsetOf(body.contentType()), size));
        } catch (IOException e) {
            log.append('\n').append('[').append(thread)
                    .append("] --> (request body unreadable: ").append(e).append(')');
        }
    }

    private void appendResponseBody(StringBuilder log, String thread, Response response) {
        try {
            // peekBody leaves the body intact for the caller; the cap keeps it out of memory.
            ResponseBody peeked = response.peekBody(MAX_BODY_BYTES);
            Buffer buffer = new Buffer().write(peeked.bytes());
            long declared = response.body() == null ? -1 : response.body().contentLength();

            if (!isPlaintext(buffer)) {
                log.append('\n').append('[').append(thread).append("] <-- (binary body omitted)");
                return;
            }
            log.append('\n').append('[').append(thread).append("] <-- body: ")
                    .append(readTruncated(buffer, charsetOf(peeked.contentType()), declared));
        } catch (IOException e) {
            log.append('\n').append('[').append(thread)
                    .append("] <-- (response body unreadable: ").append(e).append(')');
        }
    }

    /**
     * @param declaredSize full body size when known, or a negative value; used only to say how
     *                     much was cut, so an unknown size degrades to a plain truncation notice
     */
    private static String readTruncated(Buffer buffer, Charset charset, long declaredSize)
            throws IOException {
        boolean truncated = buffer.size() > MAX_BODY_BYTES;
        long toRead = Math.min(buffer.size(), MAX_BODY_BYTES);
        String text = buffer.readString(toRead, charset);

        if (!truncated && (declaredSize < 0 || declaredSize <= MAX_BODY_BYTES)) {
            return text;
        }
        String total = declaredSize < 0 ? "unknown" : String.valueOf(declaredSize);
        return text + "… (truncated at " + MAX_BODY_BYTES + " of " + total + " bytes)";
    }

    private static Charset charsetOf(MediaType contentType) {
        return contentType == null ? StandardCharsets.UTF_8 : contentType.charset(StandardCharsets.UTF_8);
    }

    static boolean isSensitive(String headerName) {
        return REDACTED_HEADERS.contains(headerName.toLowerCase());
    }

    /**
     * Samples the first code points for ISO control characters, the cheap tell that a payload
     * is binary rather than text. Borrowed from OkHttp's own logging interceptor.
     */
    static boolean isPlaintext(Buffer buffer) {
        try {
            Buffer prefix = new Buffer();
            long byteCount = Math.min(buffer.size(), 64);
            buffer.copyTo(prefix, 0, byteCount);
            for (int i = 0; i < 16 && !prefix.exhausted(); i++) {
                if (Character.isISOControl(prefix.readUtf8CodePoint())) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false; // Truncated UTF-8 sequence, or a source that cannot be sampled.
        }
    }

    /** How much of each exchange reaches the log. */
    public enum Level {
        /** Nothing. */
        NONE,
        /** Method, URL, status code and duration. */
        BASIC,
        /** {@link #BASIC} plus headers, with credentials redacted. */
        HEADERS,
        /** {@link #HEADERS} plus truncated bodies. */
        BODY;

        boolean atLeast(Level other) {
            return ordinal() >= other.ordinal();
        }
    }
}
