package io.github.sp1r1n.testrail.interceptors;

import okhttp3.Credentials;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.Objects;

/**
 * Adds the TestRail Basic-auth header.
 *
 * <p>The credential is computed once at construction rather than per request: it never
 * changes for the life of a run, and rebuilding it each time would put the secret through
 * a fresh string on every call.
 */
public final class AuthInterceptor implements Interceptor {

    private final String credential;

    /**
     * @param apiKey API key from <em>My Settings &rarr; API Keys</em>; an account password
     *               also authenticates, but cannot be revoked independently
     */
    public AuthInterceptor(String username, String apiKey) {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(apiKey, "apiKey");
        this.credential = Credentials.basic(username, apiKey);
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request().newBuilder()
                .header("Authorization", credential)
                .header("Accept", "application/json")
                .build();
        return chain.proceed(request);
    }
}
