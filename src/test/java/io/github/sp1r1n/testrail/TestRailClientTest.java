package io.github.sp1r1n.testrail;

import io.github.sp1r1n.testrail.interceptors.LoggingInterceptor;
import io.github.sp1r1n.testrail.models.Cases;
import io.github.sp1r1n.testrail.models.Run;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** End-to-end checks of the request TestRail actually receives. */
public class TestRailClientTest {

    private MockWebServer server;
    private TestRailClient client;

    @BeforeMethod
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        client = new TestRailClient(config().build());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() throws IOException {
        if (client != null) {
            client.close();
        }
        server.shutdown();
    }

    private TestRailConfig.Builder config() {
        return TestRailConfig.builder()
                .baseUrl(server.url("/").toString())
                .username("qa@acme.io")
                .apiKey("secret-key")
                .enabled(true)
                .logLevel(LoggingInterceptor.Level.NONE);
    }

    @Test
    public void buildsTheUrlShapeTestRailExpects() throws InterruptedException {
        server.enqueue(new MockResponse().setBody("{\"offset\":0,\"limit\":250,\"size\":0,\"cases\":[]}"));

        client.execute(client.cases().getCases(1, 2, null, 250, 0));

        RecordedRequest request = server.takeRequest();
        assertThat(request.getPath())
                .startsWith("/index.php?/api/v2/get_cases/1")
                .contains("&suite_id=2")
                .contains("&limit=250")
                .contains("&offset=0")
                // Only the single marker after index.php may be a question mark.
                .satisfies(path -> assertThat(path.chars().filter(c -> c == '?').count()).isEqualTo(1));
    }

    @Test
    public void omitsNullQueryParameters() throws InterruptedException {
        server.enqueue(new MockResponse().setBody("{\"cases\":[]}"));

        client.execute(client.cases().getCases(1, 2, null, 250, 0));

        assertThat(server.takeRequest().getPath()).doesNotContain("section_id");
    }

    @Test
    public void sendsBasicAuthentication() throws InterruptedException {
        server.enqueue(new MockResponse().setBody("{\"cases\":[]}"));

        client.execute(client.cases().getCases(1, null, null, null, null));

        String authorization = server.takeRequest().getHeader("Authorization");
        assertThat(authorization).startsWith("Basic ");
        String decoded = new String(
                Base64.getDecoder().decode(authorization.substring("Basic ".length())),
                StandardCharsets.UTF_8);
        assertThat(decoded).isEqualTo("qa@acme.io:secret-key");
    }

    @Test
    public void parsesAPaginatedResponse() {
        server.enqueue(new MockResponse().setBody(
                "{\"offset\":0,\"limit\":250,\"size\":1,\"cases\":[{\"id\":42,\"title\":\"Checkout\"}]}"));

        Cases cases = client.execute(client.cases().getCases(1, null, null, null, null));

        assertThat(cases.items()).singleElement().satisfies(c -> {
            assertThat(c.id).isEqualTo(42);
            assertThat(c.title).isEqualTo("Checkout");
        });
    }

    @Test
    public void serializesRequestBodiesWithTestRailFieldNames() throws InterruptedException {
        server.enqueue(new MockResponse().setBody("{\"id\":7,\"suite_id\":2,\"name\":\"Nightly\"}"));

        Run created = client.execute(client.runs().addRun(1, Run.of(2, "Nightly")));

        assertThat(created.id).isEqualTo(7);
        assertThat(created.suiteId).isEqualTo(2);

        String body = server.takeRequest().getBody().readUtf8();
        assertThat(body).contains("\"suite_id\":2")
                .contains("\"include_all\":true")
                .contains("\"name\":\"Nightly\"");
    }

    @Test
    public void surfacesTheTestRailErrorMessage() {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"error\":\"Field :suite_id is a required field\"}"));

        assertThatThrownBy(() -> client.execute(client.cases().getCases(1, null, null, null, null)))
                .isInstanceOf(TestRailException.class)
                .hasMessageContaining("400")
                .hasMessageContaining("Field :suite_id is a required field")
                .satisfies(e -> assertThat(((TestRailException) e).statusCode()).isEqualTo(400));
    }

    @Test
    public void reportsRateLimitingAsAnOrdinaryFailure() {
        server.enqueue(new MockResponse().setResponseCode(429).setBody("{\"error\":\"Too many requests\"}"));

        assertThatThrownBy(() -> client.execute(client.cases().getCases(1, null, null, null, null)))
                .isInstanceOf(TestRailException.class)
                .satisfies(e -> assertThat(((TestRailException) e).statusCode()).isEqualTo(429));
    }

    @Test
    public void wrapsTransportFailures() throws IOException {
        server.shutdown();

        assertThatThrownBy(() -> client.execute(client.cases().getCases(1, null, null, null, null)))
                .isInstanceOf(TestRailException.class)
                .hasMessageContaining("TestRail request failed")
                .satisfies(e -> assertThat(((TestRailException) e).statusCode()).isZero());
    }

    @Test
    public void rejectsIncompleteConfiguration() {
        TestRailConfig incomplete = TestRailConfig.builder()
                .baseUrl(server.url("/").toString())
                .username(null)
                .apiKey(null)
                .enabled(true)
                .build();

        assertThatThrownBy(() -> new TestRailClient(incomplete))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TESTRAIL_USERNAME");
    }

    @Test
    public void normalizesTrailingSlashesInTheBaseUrl() {
        TestRailConfig config = TestRailConfig.builder()
                .baseUrl("https://acme.testrail.io///")
                .username("qa")
                .apiKey("key")
                .build();

        assertThat(config.apiBaseUrl()).isEqualTo("https://acme.testrail.io/index.php/api/v2/");
    }
}
