package io.github.sp1r1n.testrail;

import io.github.sp1r1n.testrail.interceptors.LoggingInterceptor;

import java.time.Duration;
import java.util.Optional;

/**
 * Configuration for {@link TestRailClient} and {@link TestRailListener}.
 *
 * <p>Values are resolved in this order: explicit {@link Builder} call, then JVM system
 * property, then environment variable, then the documented default. That order lets a
 * project hard-code sensible defaults in code while CI still overrides credentials
 * without touching the source.
 *
 * <table border="1">
 *   <caption>Recognised settings</caption>
 *   <tr><th>Builder</th><th>System property</th><th>Environment</th><th>Default</th></tr>
 *   <tr><td>baseUrl</td><td>testrail.url</td><td>TESTRAIL_URL</td><td>&mdash;</td></tr>
 *   <tr><td>username</td><td>testrail.username</td><td>TESTRAIL_USERNAME</td><td>&mdash;</td></tr>
 *   <tr><td>apiKey</td><td>testrail.apiKey</td><td>TESTRAIL_API_KEY</td><td>&mdash;</td></tr>
 *   <tr><td>enabled</td><td>testrail.enabled</td><td>TESTRAIL_ENABLED</td><td>true when a URL is set</td></tr>
 *   <tr><td>projectId</td><td>testrail.projectId</td><td>TESTRAIL_PROJECT_ID</td><td>&mdash;</td></tr>
 *   <tr><td>suiteId</td><td>testrail.suiteId</td><td>TESTRAIL_SUITE_ID</td><td>&mdash;</td></tr>
 *   <tr><td>runId</td><td>testrail.runId</td><td>TESTRAIL_RUN_ID</td><td>&mdash; (a run is created)</td></tr>
 *   <tr><td>runName</td><td>testrail.runName</td><td>TESTRAIL_RUN_NAME</td><td>Automated run</td></tr>
 *   <tr><td>closeRunOnFinish</td><td>testrail.closeRun</td><td>TESTRAIL_CLOSE_RUN</td><td>false</td></tr>
 *   <tr><td>skipAssignedResults</td><td>testrail.skipAssigned</td><td>TESTRAIL_SKIP_ASSIGNED</td><td>false</td></tr>
 *   <tr><td>logLevel</td><td>testrail.logLevel</td><td>TESTRAIL_LOG_LEVEL</td><td>BASIC</td></tr>
 *   <tr><td>timeout</td><td>testrail.timeoutSeconds</td><td>TESTRAIL_TIMEOUT_SECONDS</td><td>30</td></tr>
 * </table>
 */
public final class TestRailConfig {

    /** Path appended to the instance URL to reach the API. See {@code UrlInterceptor}. */
    static final String API_PATH = "index.php/api/v2/";

    private static final String DEFAULT_RUN_NAME = "Automated run";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);

    private final String baseUrl;
    private final String username;
    private final String apiKey;
    private final boolean enabled;
    private final Integer projectId;
    private final Integer suiteId;
    private final Integer runId;
    private final String runName;
    private final boolean closeRunOnFinish;
    private final boolean skipAssignedResults;
    private final LoggingInterceptor.Level logLevel;
    private final Duration timeout;

    private TestRailConfig(Builder builder) {
        this.baseUrl = normalizeBaseUrl(builder.baseUrl);
        this.username = builder.username;
        this.apiKey = builder.apiKey;
        this.enabled = builder.enabled != null ? builder.enabled : this.baseUrl != null;
        this.projectId = builder.projectId;
        this.suiteId = builder.suiteId;
        this.runId = builder.runId;
        this.runName = builder.runName != null ? builder.runName : DEFAULT_RUN_NAME;
        this.closeRunOnFinish = Boolean.TRUE.equals(builder.closeRunOnFinish);
        this.skipAssignedResults = Boolean.TRUE.equals(builder.skipAssignedResults);
        this.logLevel = builder.logLevel != null ? builder.logLevel : LoggingInterceptor.Level.BASIC;
        this.timeout = builder.timeout != null ? builder.timeout : DEFAULT_TIMEOUT;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builds a configuration purely from system properties and environment variables.
     * This is what {@link TestRailListener}'s no-argument constructor uses, because TestNG
     * instantiates listeners reflectively and cannot pass arguments.
     */
    public static TestRailConfig fromEnvironment() {
        return builder().build();
    }

    /**
     * Retrofit requires a base URL ending in {@code /} and rejects {@code ?} inside it, so the
     * API path is appended without the query marker that TestRail expects. {@code UrlInterceptor}
     * puts the marker back on the way out.
     */
    public String apiBaseUrl() {
        return baseUrl + API_PATH;
    }

    /**
     * @throws IllegalStateException when reporting is enabled but credentials are incomplete
     */
    public void validate() {
        if (!enabled) {
            return;
        }
        requireSet(baseUrl, "testrail.url / TESTRAIL_URL");
        requireSet(username, "testrail.username / TESTRAIL_USERNAME");
        requireSet(apiKey, "testrail.apiKey / TESTRAIL_API_KEY");
    }

    private static void requireSet(String value, String setting) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "TestRail reporting is enabled but " + setting + " is not set. "
                            + "Set it, or disable reporting with testrail.enabled=false.");
        }
    }

    /** Trims trailing slashes down to exactly one, as Retrofit demands. */
    private static String normalizeBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed + "/";
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String username() {
        return username;
    }

    public String apiKey() {
        return apiKey;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Optional<Integer> projectId() {
        return Optional.ofNullable(projectId);
    }

    public Optional<Integer> suiteId() {
        return Optional.ofNullable(suiteId);
    }

    public Optional<Integer> runId() {
        return Optional.ofNullable(runId);
    }

    public String runName() {
        return runName;
    }

    public boolean isCloseRunOnFinish() {
        return closeRunOnFinish;
    }

    public boolean isSkipAssignedResults() {
        return skipAssignedResults;
    }

    public LoggingInterceptor.Level logLevel() {
        return logLevel;
    }

    public Duration timeout() {
        return timeout;
    }

    /** Never includes the API key, so it is safe to log. */
    @Override
    public String toString() {
        return "TestRailConfig{baseUrl=" + baseUrl
                + ", username=" + username
                + ", enabled=" + enabled
                + ", projectId=" + projectId
                + ", suiteId=" + suiteId
                + ", runId=" + runId
                + ", runName='" + runName + '\''
                + ", closeRunOnFinish=" + closeRunOnFinish
                + ", skipAssignedResults=" + skipAssignedResults
                + ", logLevel=" + logLevel
                + ", timeout=" + timeout + '}';
    }

    public static final class Builder {
        private String baseUrl = resolve("testrail.url", "TESTRAIL_URL");
        private String username = resolve("testrail.username", "TESTRAIL_USERNAME");
        private String apiKey = resolve("testrail.apiKey", "TESTRAIL_API_KEY");
        private Boolean enabled = resolveBoolean("testrail.enabled", "TESTRAIL_ENABLED");
        private Integer projectId = resolveInt("testrail.projectId", "TESTRAIL_PROJECT_ID");
        private Integer suiteId = resolveInt("testrail.suiteId", "TESTRAIL_SUITE_ID");
        private Integer runId = resolveInt("testrail.runId", "TESTRAIL_RUN_ID");
        private String runName = resolve("testrail.runName", "TESTRAIL_RUN_NAME");
        private Boolean closeRunOnFinish = resolveBoolean("testrail.closeRun", "TESTRAIL_CLOSE_RUN");
        private Boolean skipAssignedResults = resolveBoolean("testrail.skipAssigned", "TESTRAIL_SKIP_ASSIGNED");
        private LoggingInterceptor.Level logLevel = resolveLevel();
        private Duration timeout = resolveTimeout();

        /** Instance URL, for example {@code https://acme.testrail.io}. */
        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        /**
         * TestRail API key, generated under <em>My Settings &rarr; API Keys</em>. An account
         * password also works, but a key can be revoked on its own and is the safer choice.
         */
        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder projectId(Integer projectId) {
            this.projectId = projectId;
            return this;
        }

        public Builder suiteId(Integer suiteId) {
            this.suiteId = suiteId;
            return this;
        }

        /** Report into an existing run instead of creating one. */
        public Builder runId(Integer runId) {
            this.runId = runId;
            return this;
        }

        public Builder runName(String runName) {
            this.runName = runName;
            return this;
        }

        public Builder closeRunOnFinish(boolean closeRunOnFinish) {
            this.closeRunOnFinish = closeRunOnFinish;
            return this;
        }

        /**
         * When enabled, a case that already has a result assigned to someone is left alone,
         * so a manual triage decision is not overwritten by the next automated run.
         */
        public Builder skipAssignedResults(boolean skipAssignedResults) {
            this.skipAssignedResults = skipAssignedResults;
            return this;
        }

        public Builder logLevel(LoggingInterceptor.Level logLevel) {
            this.logLevel = logLevel;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public TestRailConfig build() {
            return new TestRailConfig(this);
        }

        private static String resolve(String property, String environmentVariable) {
            String value = System.getProperty(property);
            if (value == null || value.isBlank()) {
                value = System.getenv(environmentVariable);
            }
            return value == null || value.isBlank() ? null : value.trim();
        }

        private static Boolean resolveBoolean(String property, String environmentVariable) {
            String value = resolve(property, environmentVariable);
            return value == null ? null : Boolean.parseBoolean(value);
        }

        private static Integer resolveInt(String property, String environmentVariable) {
            String value = resolve(property, environmentVariable);
            if (value == null) {
                return null;
            }
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        property + " must be an integer but was '" + value + "'", e);
            }
        }

        private static LoggingInterceptor.Level resolveLevel() {
            String value = resolve("testrail.logLevel", "TESTRAIL_LOG_LEVEL");
            if (value == null) {
                return null;
            }
            try {
                return LoggingInterceptor.Level.valueOf(value.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "testrail.logLevel must be one of NONE, BASIC, HEADERS, BODY but was '"
                                + value + "'", e);
            }
        }

        private static Duration resolveTimeout() {
            Integer seconds = resolveInt("testrail.timeoutSeconds", "TESTRAIL_TIMEOUT_SECONDS");
            return seconds == null ? null : Duration.ofSeconds(seconds);
        }
    }
}
