package io.github.sp1r1n.testrail.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** A TestRail test run. */
public class Run extends BaseResource {

    @SerializedName("suite_id")
    public Integer suiteId;

    @SerializedName("project_id")
    public Integer projectId;

    public String name;

    public String description;

    /**
     * When true, TestRail includes every case of the suite in the run. When false, the run is
     * limited to {@link #caseIds}.
     */
    @SerializedName("include_all")
    public Boolean includeAll;

    @SerializedName("is_completed")
    public Boolean isCompleted;

    @SerializedName("passed_count")
    public Integer passedCount;

    @SerializedName("blocked_count")
    public Integer blockedCount;

    @SerializedName("untested_count")
    public Integer untestedCount;

    @SerializedName("retest_count")
    public Integer retestCount;

    @SerializedName("failed_count")
    public Integer failedCount;

    @SerializedName("config_ids")
    public List<Integer> configIds;

    @SerializedName("case_ids")
    public List<Integer> caseIds;

    public String url;

    public Run() {
        // Required by Gson.
    }

    /** A run covering the whole suite. */
    public static Run of(int suiteId, String name) {
        Run run = new Run();
        run.suiteId = suiteId;
        run.name = name;
        run.includeAll = true;
        return run;
    }
}
