package qa.common.testrail;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

public class TestRailUrlInterceptor implements Interceptor {
    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        //queries should start with '&' in testRail requests
        Request modifiedQueriesRequest = original.newBuilder().url(original.url().toString().replaceAll("\\?", "&")).build();
        //add ? to url because retrofit doesn't accept special chars in baseUrl
        Request finalRequest = modifiedQueriesRequest.newBuilder()
                .url(modifiedQueriesRequest.url().toString().replace("index.php/api/v2/", "index.php?/api/v2/")).build();
        return chain.proceed(finalRequest);
    }
}
