package io.github.sp1r1n.testrail.models;

import com.google.gson.annotations.SerializedName;

/**
 * Fields every TestRail entity carries.
 *
 * <p>These models are wire DTOs: fields are public and mutable because Gson populates them
 * directly and callers assemble request bodies from them.
 */
public abstract class BaseResource {

    public Integer id;

    @SerializedName("created_by")
    public Integer createdBy;

    /** Unix timestamp in seconds, as returned by TestRail. */
    @SerializedName("created_on")
    public Long createdOn;
}
