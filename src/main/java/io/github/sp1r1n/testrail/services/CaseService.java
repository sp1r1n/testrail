package io.github.sp1r1n.testrail.services;

import io.github.sp1r1n.testrail.models.Case;
import io.github.sp1r1n.testrail.models.Cases;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** TestRail case endpoints. */
public interface CaseService {

    /**
     * @param suiteId   required on multi-suite projects, ignored otherwise
     * @param sectionId optional filter
     * @param limit     page size; TestRail caps and defaults it to 250
     */
    @GET("get_cases/{projectId}")
    Call<Cases> getCases(@Path("projectId") Integer projectId,
                         @Query("suite_id") Integer suiteId,
                         @Query("section_id") Integer sectionId,
                         @Query("limit") Integer limit,
                         @Query("offset") Integer offset);

    @GET("get_case/{caseId}")
    Call<Case> getCase(@Path("caseId") Integer caseId);

    @POST("add_case/{sectionId}")
    Call<Case> addCase(@Path("sectionId") Integer sectionId, @Body Case testCase);

    @POST("update_case/{caseId}")
    Call<Case> updateCase(@Path("caseId") Integer caseId, @Body Case testCase);
}
