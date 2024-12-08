package qa.common.testrail.services;

import qa.common.testrail.models.Run;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

import java.util.List;

public interface RunService {

    @GET("get_run/{runId}")
    Call<Run> getRun(@Path("runId") Integer runId);

    @GET("get_runs/{projectId}")
    Call<List<Run>> getRuns(@Path("projectId") Integer projectId);

    @POST("add_run/{projectId}")
    Call<Run> addRun(@Path("projectId") Integer projectId, @Body Run run);

    @POST("update_run/{runId}")
    Call<Run> updateRun(@Path("runId") Integer runId, @Body Run run);

    @POST("close_run/{runId}")
    Call<Run> closeRun(@Path("runId") Integer runId);


}
