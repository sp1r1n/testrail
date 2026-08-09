package io.github.sp1r1n.testrail;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.github.sp1r1n.testrail.models.Cases;
import io.github.sp1r1n.testrail.models.Results;
import io.github.sp1r1n.testrail.models.Suites;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * TestRail 6.7 wrapped list endpoints in a pagination envelope, and not every endpoint or
 * instance made the move. Both shapes have to parse.
 */
public class EnvelopeDeserializerTest {

    private final Gson gson = TestRailClient.gson();

    @Test
    public void readsThePaginatedEnvelope() {
        String json = """
                {"offset":0,"limit":250,"size":2,
                 "cases":[{"id":1,"title":"Login"},{"id":2,"title":"Logout"}]}
                """;

        Cases cases = gson.fromJson(json, Cases.class);

        assertThat(cases.items()).extracting(c -> c.title).containsExactly("Login", "Logout");
        assertThat(cases.offset).isZero();
        assertThat(cases.limit).isEqualTo(250);
        assertThat(cases.size).isEqualTo(2);
    }

    @Test
    public void readsABareArrayFromOlderInstances() {
        String json = """
                [{"id":1,"name":"Regression"},{"id":2,"name":"Smoke"}]
                """;

        Suites suites = gson.fromJson(json, Suites.class);

        assertThat(suites.items()).extracting(s -> s.name).containsExactly("Regression", "Smoke");
        assertThat(suites.offset).isNull();
    }

    @Test
    public void mapsSnakeCaseFieldsOntoJavaNames() {
        String json = """
                {"results":[{"id":9,"test_id":3,"case_id":42,"status_id":5,"assignedto_id":7}]}
                """;

        Results results = gson.fromJson(json, Results.class);

        assertThat(results.items()).singleElement().satisfies(result -> {
            assertThat(result.testId).isEqualTo(3);
            assertThat(result.caseId).isEqualTo(42);
            assertThat(result.statusId).isEqualTo(Status.FAILED.code());
            assertThat(result.assignedToId).isEqualTo(7);
            assertThat(result.isAssigned()).isTrue();
        });
    }

    @Test
    public void treatsAMissingAssigneeAsUnassigned() {
        Results results = gson.fromJson("{\"results\":[{\"id\":9,\"status_id\":1}]}", Results.class);

        assertThat(results.items()).singleElement()
                .satisfies(result -> assertThat(result.isAssigned()).isFalse());
    }

    @Test
    public void reportsAnEmptyPageRatherThanNull() {
        Results results = gson.fromJson("{\"offset\":0,\"limit\":250,\"size\":0,\"results\":[]}", Results.class);

        assertThat(results.items()).isEmpty();
        assertThat(results.hasMore()).isFalse();
    }

    @Test
    public void flagsAFullPageAsPossiblyIncomplete() {
        Cases cases = gson.fromJson("{\"offset\":0,\"limit\":2,\"size\":2,\"cases\":[{\"id\":1},{\"id\":2}]}",
                Cases.class);

        assertThat(cases.hasMore()).isTrue();
    }

    @Test
    public void failsLoudlyWhenTheExpectedArrayIsMissing() {
        assertThatThrownBy(() -> gson.fromJson("{\"error\":\"Field :suite_id is a required field\"}", Cases.class))
                .isInstanceOf(JsonParseException.class)
                .hasMessageContaining("cases");
    }

    @Test
    public void omitsNullFieldsSoPartialUpdatesStayPartial() {
        String json = gson.toJson(io.github.sp1r1n.testrail.models.Result.forCase(42, Status.PASSED));

        assertThat(json).contains("\"case_id\":42").contains("\"status_id\":1");
        assertThat(json).doesNotContain("defects").doesNotContain("comment");
    }
}
