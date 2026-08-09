package io.github.sp1r1n.testrail.models;

import com.google.gson.annotations.SerializedName;

/** A TestRail suite. */
public class Suite extends BaseResource {

    public String name;
    public String description;
    public String url;

    @SerializedName("project_id")
    public Integer projectId;

    @SerializedName("is_baseline")
    public Boolean isBaseline;

    @SerializedName("is_completed")
    public Boolean isCompleted;

    @SerializedName("is_master")
    public Boolean isMaster;
}
