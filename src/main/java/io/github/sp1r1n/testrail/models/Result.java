package io.github.sp1r1n.testrail.models;

import com.google.gson.annotations.SerializedName;
import io.github.sp1r1n.testrail.Status;

/**
 * A single test result.
 *
 * <p>Serves both directions: TestRail returns it with {@link #testId} and {@link #assignedToId}
 * populated, while a result being submitted through {@code add_results_for_cases} carries
 * {@link #caseId} instead.
 */
public class Result extends BaseResource {

    @SerializedName("test_id")
    public Integer testId;

    @SerializedName("case_id")
    public Integer caseId;

    @SerializedName("status_id")
    public Integer statusId;

    /** Comma-separated defect references, for example {@code JIRA-1,JIRA-2}. */
    public String defects;

    public String comment;

    /** Set when a person has taken ownership of the result; null for untriaged results. */
    @SerializedName("assignedto_id")
    public Integer assignedToId;

    public Result() {
        // Required by Gson.
    }

    public static Result forCase(int caseId, Status status) {
        Result result = new Result();
        result.caseId = caseId;
        result.statusId = status.code();
        return result;
    }

    public Result withDefects(String defects) {
        this.defects = defects;
        return this;
    }

    public Result withComment(String comment) {
        this.comment = comment;
        return this;
    }

    /** True when a person has claimed this result, so automation should not overwrite it. */
    public boolean isAssigned() {
        return assignedToId != null;
    }
}
