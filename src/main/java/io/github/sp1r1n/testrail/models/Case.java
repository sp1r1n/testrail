package io.github.sp1r1n.testrail.models;

import com.google.gson.annotations.SerializedName;

/** A TestRail test case. */
public class Case extends BaseResource {

    public String title;

    @SerializedName("suite_id")
    public Integer suiteId;

    @SerializedName("section_id")
    public Integer sectionId;

    @SerializedName("template_id")
    public Integer templateId;

    @SerializedName("type_id")
    public Integer typeId;

    @SerializedName("priority_id")
    public Integer priorityId;

    @SerializedName("milestone_id")
    public Integer milestoneId;

    /** Free-form references, typically requirement or ticket ids. */
    public String refs;

    public String estimate;

    @SerializedName("estimate_forecast")
    public String estimateForecast;

    @SerializedName("display_order")
    public Integer displayOrder;

    @SerializedName("updated_by")
    public Integer updatedBy;

    /** Unix timestamp in seconds. */
    @SerializedName("updated_on")
    public Long updatedOn;

    /**
     * Custom field present on most TestRail instances that track automation coverage. Instances
     * without it simply leave this null.
     */
    @SerializedName("custom_automation_type")
    public Integer customAutomationType;
}
