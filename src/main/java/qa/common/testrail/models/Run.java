package qa.common.testrail.models;

import java.util.List;

public class Run extends BaseResource {
    public Integer suite_id;
    public String name;
    public Boolean include_all;
    public Boolean is_completed;
    public Integer passed_count;
    public Integer blocked_count;
    public Integer untested_count;
    public Integer retest_count;
    public Integer failed_count;
    public Integer project_id;
    public List<Integer> config_ids;
    public List<Integer> case_ids;

}
