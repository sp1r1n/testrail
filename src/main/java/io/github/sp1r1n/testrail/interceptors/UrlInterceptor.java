package io.github.sp1r1n.testrail.interceptors;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

/**
 * Rewrites outgoing URLs into the shape TestRail's API expects.
 *
 * <p>TestRail routes its API through a single PHP entry point and puts the whole API path
 * inside the query string:
 *
 * <pre>https://acme.testrail.io/index.php?/api/v2/get_case/42&amp;suite_id=3</pre>
 *
 * <p>That is not a URL Retrofit can produce. Retrofit rejects {@code ?} in a base URL, and it
 * joins query parameters with {@code ?} and {@code &amp;} in the usual way. So the client is
 * configured with the marker-free path {@code index.php/api/v2/}, Retrofit builds an ordinary
 * URL, and this interceptor performs the last-mile translation:
 *
 * <ol>
 *   <li>every {@code ?} becomes {@code &amp;} &mdash; at this point the only ones present are
 *       Retrofit's query separators, since the base URL has no marker of its own;</li>
 *   <li>the single {@code ?} TestRail wants is inserted after {@code index.php}.</li>
 * </ol>
 *
 * <p>Order matters: doing it the other way round would immediately convert the marker back.
 */
public final class UrlInterceptor implements Interceptor {

    static final String PLAIN_API_PATH = "index.php/api/v2/";
    static final String TESTRAIL_API_PATH = "index.php?/api/v2/";

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String rewritten = rewrite(original.url().toString());

        HttpUrl url = HttpUrl.parse(rewritten);
        if (url == null) {
            throw new IOException("Rewritten TestRail URL is not valid: " + rewritten);
        }
        return chain.proceed(original.newBuilder().url(url).build());
    }

    /** Package-private so the rewrite can be asserted on directly. */
    static String rewrite(String url) {
        if (url.contains(TESTRAIL_API_PATH)) {
            // Already rewritten. Registering the interceptor twice is an easy mistake, and
            // without this guard the second pass would eat the marker it just inserted.
            return url;
        }
        return url.replace('?', '&').replace(PLAIN_API_PATH, TESTRAIL_API_PATH);
    }
}
