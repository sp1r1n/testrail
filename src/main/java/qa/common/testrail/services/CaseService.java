package qa.common.testrail.services;

import qa.common.testrail.models.Case;
import qa.common.testrail.models.Cases;
import retrofit2.Call;
import retrofit2.http.*;

public interface CaseService {

    @GET("get_cases/{projectId}")
    Call<Cases> getCases(@Path("projectId") Integer projectId, @Query("suite_id") Integer suiteId, @Query("section_id") Integer sectionId,
                         @Query("limit") Integer limit, @Query("offset") Integer offset);

    @GET("get_case/{caseId}")
    Call<Case> getCase(@Path("caseId") Integer caseId);

    @POST("add_case/{sectionId}")
    Call<Case> addCase(@Path("sectionId") Integer sectionId, @Body Case caseModel);

    @POST("update_case/{caseId}")
    Call<Case> updateCase(@Path("caseId") Integer caseId, @Body Case caseModel);

}
