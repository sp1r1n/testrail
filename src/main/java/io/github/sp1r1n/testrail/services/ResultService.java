package io.github.sp1r1n.testrail.services;

import io.github.sp1r1n.testrail.models.Result;
import io.github.sp1r1n.testrail.models.ResultBody;
import io.github.sp1r1n.testrail.models.Results;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** TestRail result endpoints. */
public interface ResultService {

    @GET("get_results/{testId}")
    Call<Results> getResults(@Path("testId") Integer testId,
                             @Query("status_id") String statusIds,
                             @Query("limit") Integer limit);

    /** Results for one case within a run, newest first. */
    @GET("get_results_for_case/{runId}/{caseId}")
    Call<Results> getResultsForCase(@Path("runId") Integer runId, @Path("caseId") Integer caseId);

    /** @param statusIds comma-separated status ids, or null for all */
    @GET("get_results_for_run/{runId}")
    Call<Results> getResultsForRun(@Path("runId") Integer runId,
                                   @Query("status_id") String statusIds,
                                   @Query("limit") Integer limit);

    @POST("add_result/{testId}")
    Call<Result> addResult(@Path("testId") Integer testId, @Body Result result);

    @POST("add_result_for_case/{runId}/{caseId}")
    Call<Result> addResultForCase(@Path("runId") Integer runId,
                                  @Path("caseId") Integer caseId,
                                  @Body Result result);

    /** Bulk submit keyed by test id. */
    @POST("add_results/{runId}")
    Call<Results> addResults(@Path("runId") Integer runId, @Body ResultBody body);

    /**
     * Bulk submit keyed by case id — one request for a whole run, which is what
     * {@code TestRailListener} uses. Each result must carry {@code case_id}.
     */
    @POST("add_results_for_cases/{runId}")
    Call<Results> addResultsForCases(@Path("runId") Integer runId, @Body ResultBody body);
}
