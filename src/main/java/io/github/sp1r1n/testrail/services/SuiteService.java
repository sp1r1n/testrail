package io.github.sp1r1n.testrail.services;

import io.github.sp1r1n.testrail.models.Suite;
import io.github.sp1r1n.testrail.models.Suites;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** TestRail suite endpoints. */
public interface SuiteService {

    @GET("get_suite/{suiteId}")
    Call<Suite> getSuite(@Path("suiteId") Integer suiteId);

    @GET("get_suites/{projectId}")
    Call<Suites> getSuites(@Path("projectId") Integer projectId);

    @POST("add_suite/{projectId}")
    Call<Suite> addSuite(@Path("projectId") Integer projectId, @Body Suite suite);

    @POST("update_suite/{suiteId}")
    Call<Suite> updateSuite(@Path("suiteId") Integer suiteId, @Body Suite suite);

    @POST("delete_suite/{suiteId}")
    Call<Void> deleteSuite(@Path("suiteId") Integer suiteId);
}
