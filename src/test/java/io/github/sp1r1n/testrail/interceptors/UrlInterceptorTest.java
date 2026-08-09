package io.github.sp1r1n.testrail.interceptors;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The URL rewrite is the one piece of this client that looks wrong until you know TestRail's
 * routing, so it is pinned down here rather than left to integration testing.
 */
public class UrlInterceptorTest {

    private static final String HOST = "https://acme.testrail.io/";

    @Test
    public void insertsTheQueryMarkerBeforeTheApiPath() {
        assertThat(UrlInterceptor.rewrite(HOST + "index.php/api/v2/get_case/42"))
                .isEqualTo(HOST + "index.php?/api/v2/get_case/42");
    }

    @Test
    public void turnsTheFirstQuerySeparatorIntoAnAmpersand() {
        assertThat(UrlInterceptor.rewrite(HOST + "index.php/api/v2/get_cases/1?suite_id=2"))
                .isEqualTo(HOST + "index.php?/api/v2/get_cases/1&suite_id=2");
    }

    @Test
    public void keepsSubsequentSeparatorsIntact() {
        assertThat(UrlInterceptor.rewrite(HOST + "index.php/api/v2/get_cases/1?suite_id=2&limit=250&offset=0"))
                .isEqualTo(HOST + "index.php?/api/v2/get_cases/1&suite_id=2&limit=250&offset=0");
    }

    @Test
    public void leavesPercentEncodedQuestionMarksInValuesAlone() {
        assertThat(UrlInterceptor.rewrite(HOST + "index.php/api/v2/get_cases/1?filter=what%3F"))
                .isEqualTo(HOST + "index.php?/api/v2/get_cases/1&filter=what%3F");
    }

    @Test
    public void isIdempotentOnAnAlreadyRewrittenUrl() {
        String rewritten = UrlInterceptor.rewrite(HOST + "index.php/api/v2/get_case/42");

        // Re-running must not double-convert the marker into an ampersand.
        assertThat(UrlInterceptor.rewrite(rewritten)).isEqualTo(rewritten);
    }
}
