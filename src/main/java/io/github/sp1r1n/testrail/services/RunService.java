package io.github.sp1r1n.testrail.services;

import io.github.sp1r1n.testrail.models.Run;
import io.github.sp1r1n.testrail.models.Runs;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** TestRail run endpoints. */
public interface RunService {

    @GET("get_run/{runId}")
    Call<Run> getRun(@Path("runId") Integer runId);

    /** @param suiteId optional filter, relevant on multi-suite projects */
    @GET("get_runs/{projectId}")
    Call<Runs> getRuns(@Path("projectId") Integer projectId,
                       @Query("suite_id") Integer suiteId,
                       @Query("limit") Integer limit,
                       @Query("offset") Integer offset);

    @POST("add_run/{projectId}")
    Call<Run> addRun(@Path("projectId") Integer projectId, @Body Run run);

    @POST("update_run/{runId}")
    Call<Run> updateRun(@Path("runId") Integer runId, @Body Run run);

    /** Archives the run. TestRail does not allow adding results afterwards. */
    @POST("close_run/{runId}")
    Call<Run> closeRun(@Path("runId") Integer runId);
}
