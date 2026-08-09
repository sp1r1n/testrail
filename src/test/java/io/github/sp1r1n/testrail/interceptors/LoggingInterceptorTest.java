package io.github.sp1r1n.testrail.interceptors;

import okhttp3.Credentials;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the property that matters most here: a credential must never reach the log, no matter
 * how verbose the level.
 */
public class LoggingInterceptorTest {

    private MockWebServer server;
    private PrintStream originalErr;
    private ByteArrayOutputStream captured;

    @BeforeMethod
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();

        // slf4j-simple resolves System.err per write, so swapping it captures the output.
        originalErr = System.err;
        captured = new ByteArrayOutputStream();
        System.setErr(new PrintStream(captured, true, StandardCharsets.UTF_8));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() throws IOException {
        System.setErr(originalErr);
        server.shutdown();
    }

    @Test
    public void redactsTheAuthorizationHeader() throws IOException {
        String secret = "top-secret-api-key";
        server.enqueue(new MockResponse().setBody("{\"id\":1}"));

        call(LoggingInterceptor.Level.HEADERS,
                new Request.Builder()
                        .url(server.url("/index.php"))
                        .header("Authorization", Credentials.basic("qa@acme.io", secret))
                        .build());

        String log = log();
        assertThat(log).contains("Authorization: ██");
        assertThat(log).doesNotContain(secret);
        // The Base64 form must not slip through either.
        assertThat(log).doesNotContain(Credentials.basic("qa@acme.io", secret).substring("Basic ".length()));
    }

    @Test
    public void redactsCookiesToo() throws IOException {
        server.enqueue(new MockResponse().setBody("{}"));

        call(LoggingInterceptor.Level.HEADERS,
                new Request.Builder()
                        .url(server.url("/index.php"))
                        .header("Cookie", "session=abc123")
                        .build());

        assertThat(log()).contains("Cookie: ██").doesNotContain("abc123");
    }

    @Test
    public void basicLevelOmitsHeadersEntirely() throws IOException {
        server.enqueue(new MockResponse().setBody("{\"id\":1}"));

        call(LoggingInterceptor.Level.BASIC,
                new Request.Builder()
                        .url(server.url("/index.php"))
                        .header("Authorization", Credentials.basic("qa@acme.io", "secret"))
                        .build());

        String log = log();
        assertThat(log).contains("GET").doesNotContain("Authorization");
    }

    @Test
    public void noneLevelLogsNothing() throws IOException {
        server.enqueue(new MockResponse().setBody("{\"id\":1}"));

        call(LoggingInterceptor.Level.NONE, new Request.Builder().url(server.url("/index.php")).build());

        assertThat(log()).doesNotContain("index.php");
    }

    @Test
    public void bodyLevelLogsTheResponseBody() throws IOException {
        server.enqueue(new MockResponse().setBody("{\"title\":\"Checkout works\"}"));

        call(LoggingInterceptor.Level.BODY, new Request.Builder().url(server.url("/index.php")).build());

        assertThat(log()).contains("Checkout works");
    }

    @Test
    public void truncatesAnOversizedResponseBody() throws IOException {
        String huge = "x".repeat(LoggingInterceptor.MAX_BODY_BYTES * 2);
        server.enqueue(new MockResponse().setBody(huge));

        call(LoggingInterceptor.Level.BODY, new Request.Builder().url(server.url("/index.php")).build());

        String log = log();
        assertThat(log).contains("truncated at " + LoggingInterceptor.MAX_BODY_BYTES);
        assertThat(log.length()).isLessThan(huge.length());
    }

    @Test
    public void leavesTheResponseBodyReadableForTheCaller() throws IOException {
        server.enqueue(new MockResponse().setBody("{\"id\":7}"));

        try (Response response = call(LoggingInterceptor.Level.BODY,
                new Request.Builder().url(server.url("/index.php")).build())) {
            assertThat(response.body()).isNotNull();
            assertThat(response.body().string()).isEqualTo("{\"id\":7}");
        }
    }

    private Response call(LoggingInterceptor.Level level, Request request) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(new LoggingInterceptor(level))
                .build();
        return client.newCall(request).execute();
    }

    private String log() {
        return captured.toString(StandardCharsets.UTF_8);
    }
}
