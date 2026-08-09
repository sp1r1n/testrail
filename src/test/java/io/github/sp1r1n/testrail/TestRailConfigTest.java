package io.github.sp1r1n.testrail;

import io.github.sp1r1n.testrail.interceptors.LoggingInterceptor;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The documented precedence — builder over system property over environment — is a contract. */
public class TestRailConfigTest {

    private static final List<String> PROPERTIES = List.of(
            "testrail.url", "testrail.username", "testrail.apiKey", "testrail.enabled",
            "testrail.projectId", "testrail.suiteId", "testrail.runId", "testrail.runName",
            "testrail.closeRun", "testrail.skipAssigned", "testrail.logLevel",
            "testrail.timeoutSeconds");

    @AfterMethod(alwaysRun = true)
    public void clearProperties() {
        PROPERTIES.forEach(System::clearProperty);
    }

    @Test
    public void readsSystemProperties() {
        System.setProperty("testrail.url", "https://acme.testrail.io");
        System.setProperty("testrail.username", "qa@acme.io");
        System.setProperty("testrail.apiKey", "key");
        System.setProperty("testrail.projectId", "3");
        System.setProperty("testrail.suiteId", "4");
        System.setProperty("testrail.runName", "Nightly");
        System.setProperty("testrail.logLevel", "body");
        System.setProperty("testrail.timeoutSeconds", "5");

        TestRailConfig config = TestRailConfig.fromEnvironment();

        assertThat(config.baseUrl()).isEqualTo("https://acme.testrail.io/");
        assertThat(config.username()).isEqualTo("qa@acme.io");
        assertThat(config.projectId()).contains(3);
        assertThat(config.suiteId()).contains(4);
        assertThat(config.runName()).isEqualTo("Nightly");
        assertThat(config.logLevel()).isEqualTo(LoggingInterceptor.Level.BODY);
        assertThat(config.timeout()).isEqualTo(Duration.ofSeconds(5));
    }

    @Test
    public void letsTheBuilderWinOverASystemProperty() {
        System.setProperty("testrail.url", "https://from-property.testrail.io");

        TestRailConfig config = TestRailConfig.builder()
                .baseUrl("https://from-builder.testrail.io")
                .username("qa")
                .apiKey("key")
                .build();

        assertThat(config.baseUrl()).isEqualTo("https://from-builder.testrail.io/");
    }

    @Test
    public void enablesItselfOnceAUrlIsPresent() {
        assertThat(TestRailConfig.builder().baseUrl("https://acme.testrail.io").build().isEnabled())
                .isTrue();
        assertThat(TestRailConfig.builder().baseUrl(null).build().isEnabled()).isFalse();
    }

    @Test
    public void staysDisabledWhenExplicitlyTurnedOff() {
        System.setProperty("testrail.enabled", "false");

        TestRailConfig config = TestRailConfig.builder().baseUrl("https://acme.testrail.io").build();

        assertThat(config.isEnabled()).isFalse();
        // A disabled configuration must not complain about missing credentials.
        config.validate();
    }

    @Test
    public void appliesDocumentedDefaults() {
        TestRailConfig config = TestRailConfig.builder().baseUrl("https://acme.testrail.io").build();

        assertThat(config.runName()).isEqualTo("Automated run");
        assertThat(config.timeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(config.logLevel()).isEqualTo(LoggingInterceptor.Level.BASIC);
        assertThat(config.isCloseRunOnFinish()).isFalse();
        assertThat(config.isSkipAssignedResults()).isFalse();
        assertThat(config.runId()).isEmpty();
    }

    @Test
    public void namesTheMissingSettingWhenValidationFails() {
        assertThatThrownBy(() -> TestRailConfig.builder()
                .baseUrl(null).username(null).apiKey(null).enabled(true).build().validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("testrail.url");
    }

    @Test
    public void rejectsANonNumericId() {
        System.setProperty("testrail.projectId", "not-a-number");

        assertThatThrownBy(TestRailConfig::fromEnvironment)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("testrail.projectId");
    }

    @Test
    public void rejectsAnUnknownLogLevel() {
        System.setProperty("testrail.logLevel", "verbose");

        assertThatThrownBy(TestRailConfig::fromEnvironment)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NONE, BASIC, HEADERS, BODY");
    }

    @Test
    public void keepsTheApiKeyOutOfToString() {
        TestRailConfig config = TestRailConfig.builder()
                .baseUrl("https://acme.testrail.io")
                .username("qa@acme.io")
                .apiKey("super-secret")
                .build();

        assertThat(config.toString()).doesNotContain("super-secret").contains("qa@acme.io");
    }
}
