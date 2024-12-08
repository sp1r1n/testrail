package qa.common.testrail.models;

import com.google.gson.annotations.SerializedName;

public class Result extends BaseResource {

    public Integer test_id;
    public Integer status_id;
    public String defects;
    @SerializedName("assignedto_id")
    public Integer assignedToId;
}
