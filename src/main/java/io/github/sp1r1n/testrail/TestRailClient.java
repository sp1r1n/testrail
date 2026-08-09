package io.github.sp1r1n.testrail;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.sp1r1n.testrail.interceptors.AuthInterceptor;
import io.github.sp1r1n.testrail.interceptors.LoggingInterceptor;
import io.github.sp1r1n.testrail.interceptors.UrlInterceptor;
import io.github.sp1r1n.testrail.models.Case;
import io.github.sp1r1n.testrail.models.Cases;
import io.github.sp1r1n.testrail.models.EnvelopeDeserializer;
import io.github.sp1r1n.testrail.models.Result;
import io.github.sp1r1n.testrail.models.Results;
import io.github.sp1r1n.testrail.models.Run;
import io.github.sp1r1n.testrail.models.Runs;
import io.github.sp1r1n.testrail.models.Suite;
import io.github.sp1r1n.testrail.models.Suites;
import io.github.sp1r1n.testrail.services.CaseService;
import io.github.sp1r1n.testrail.services.ResultService;
import io.github.sp1r1n.testrail.services.RunService;
import io.github.sp1r1n.testrail.services.SuiteService;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.Closeable;
import java.io.IOException;

/**
 * Retrofit-backed TestRail API client.
 *
 * <p>Usable on its own, independently of TestNG:
 *
 * <pre>{@code
 * TestRailConfig config = TestRailConfig.builder()
 *         .baseUrl("https://acme.testrail.io")
 *         .username("qa@acme.io")
 *         .apiKey(System.getenv("TESTRAIL_API_KEY"))
 *         .build();
 *
 * try (TestRailClient client = new TestRailClient(config)) {
 *     Cases cases = client.execute(client.cases().getCases(1, 2, null, 250, 0));
 *     cases.items().forEach(c -> System.out.println(c.title));
 * }
 * }</pre>
 *
 * <p>The instance is thread-safe and meant to be shared: it owns an OkHttp connection pool,
 * and creating one per request would defeat connection reuse.
 */
public class TestRailClient implements Closeable {

    /** Longest error body quoted in an exception message. */
    private static final int MAX_ERROR_BODY_CHARS = 2_000;

    private final OkHttpClient httpClient;
    private final CaseService caseService;
    private final ResultService resultService;
    private final RunService runService;
    private final SuiteService suiteService;

    public TestRailClient(TestRailConfig config) {
        config.validate();

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(config.timeout())
                .readTimeout(config.timeout())
                .writeTimeout(config.timeout())
                // Order matters: the URL is rewritten into TestRail's shape first, then
                // authenticated, and logging sees exactly what goes on the wire.
                .addInterceptor(new UrlInterceptor())
                .addInterceptor(new AuthInterceptor(config.username(), config.apiKey()))
                .addInterceptor(new LoggingInterceptor(config.logLevel()))
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .client(httpClient)
                .baseUrl(config.apiBaseUrl())
                .addConverterFactory(GsonConverterFactory.create(gson()))
                .build();

        this.caseService = retrofit.create(CaseService.class);
        this.resultService = retrofit.create(ResultService.class);
        this.runService = retrofit.create(RunService.class);
        this.suiteService = retrofit.create(SuiteService.class);
    }

    /**
     * Gson's default of omitting null fields is load-bearing here: TestRail treats a field
     * present in the body as an instruction to set it, so serializing nulls would blank out
     * values the caller never touched.
     */
    static Gson gson() {
        return new GsonBuilder()
                .registerTypeAdapter(Cases.class,
                        new EnvelopeDeserializer<>(Cases::new, Case.class, "cases"))
                .registerTypeAdapter(Results.class,
                        new EnvelopeDeserializer<>(Results::new, Result.class, "results"))
                .registerTypeAdapter(Runs.class,
                        new EnvelopeDeserializer<>(Runs::new, Run.class, "runs"))
                .registerTypeAdapter(Suites.class,
                        new EnvelopeDeserializer<>(Suites::new, Suite.class, "suites"))
                .create();
    }

    public CaseService cases() {
        return caseService;
    }

    public ResultService results() {
        return resultService;
    }

    public RunService runs() {
        return runService;
    }

    public SuiteService suites() {
        return suiteService;
    }

    /**
     * Runs a call and returns its body, turning transport errors and non-2xx responses into
     * {@link TestRailException}. TestRail reports problems in the body ({@code {"error": "…"}}),
     * so the body is quoted in the message rather than just the status code.
     *
     * @throws TestRailException on any failure, including a 2xx response with no body
     */
    public <T> T execute(Call<T> call) {
        Response<T> response;
        try {
            response = call.execute();
        } catch (IOException e) {
            throw new TestRailException(
                    "TestRail request failed: " + call.request().method() + " " + call.request().url(), e);
        }

        if (!response.isSuccessful()) {
            throw new TestRailException(
                    "TestRail returned " + response.code() + " for "
                            + call.request().method() + " " + call.request().url()
                            + ": " + readErrorBody(response),
                    response.code(), null);
        }

        T body = response.body();
        if (body == null) {
            throw new TestRailException(
                    "TestRail returned an empty body for "
                            + call.request().method() + " " + call.request().url(),
                    response.code(), null);
        }
        return body;
    }

    private static String readErrorBody(Response<?> response) {
        try (ResponseBody errorBody = response.errorBody()) {
            if (errorBody == null) {
                return "<no body>";
            }
            String text = errorBody.string();
            return text.length() > MAX_ERROR_BODY_CHARS
                    ? text.substring(0, MAX_ERROR_BODY_CHARS) + "…"
                    : text;
        } catch (IOException e) {
            return "<unreadable body: " + e.getMessage() + ">";
        }
    }

    /**
     * Releases the connection pool and dispatcher. OkHttp's idle threads keep the JVM from
     * exiting promptly, which shows up as a test run that hangs for a minute after the last test.
     */
    @Override
    public void close() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
