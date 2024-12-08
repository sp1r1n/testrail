package qa.common.testrail.services;

import qa.common.testrail.models.Result;
import qa.common.testrail.models.ResultBody;
import retrofit2.Call;
import retrofit2.http.*;

import java.util.List;

public interface ResultService {

    @GET("get_results/{testId}")
    Call<List<Result>> getResults(@Path("testId") Integer testId, @Query("status_id") Integer[] statusId, @Query("limit") Integer limit);

    @GET("get_results_for_case/{runId}/{caseId}")
    Call<List<Result>> getResultsForCase(@Path("runId") Integer runId, @Path("caseId") Integer caseId);

    @GET("get_results_for_run/{runId}")
    Call<List<Result>> getResultsForRun(@Path("runId") Integer runId, @Query("status_id") String statusId, @Query("limit") Integer limit);

    @POST("add_result/{testId}")
    Call<Result> addResult(@Path("testId") Integer testId, @Body Result result);

    @POST("add_result_for_case/{runId}/{caseId}")
    Call<Result> addResultsForCase(@Path("runId") Integer runId, @Path("caseId") Integer caseId, @Body Result result);

    @POST("add_results/{runId}")
    Call<List<Result>> addResults(@Path("runId") Integer runId, @Body ResultBody resultBody);


}
