package qa.common.testrail.services;

import qa.common.testrail.models.Suite;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

import java.util.List;

public interface SuiteService {

    @GET("get_suite/{suiteId}")
    Call<Suite> getSuite(@Path("suiteId") Integer suiteId);

    @GET("get_suites/{projectId}")
    Call<List<Suite>> getSuites(@Path("projectId") Integer projectId);

    @POST("add_suite/{projectId}")
    Call<Suite> addSuite(@Path("projectId") Integer projectId);

    @POST("update_suite/{suiteId}")
    Call<Suite> updateSuite(@Path("suiteId") Integer suiteId);

    @POST("delete_suite/{suiteId}")
    Call<Suite> deleteSuite(@Path("suiteId") Integer suiteId);

}
