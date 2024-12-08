package qa.common.testrail;

import okhttp3.*;

import java.io.IOException;

/**
 * Created by lolik on 03.02.17.
 */
public class TestrailAuthInterceptor implements Interceptor {
    private static final String USER_NAME = "pdf_autotestchannels@support.pdffiller.com";
    private static final String PASSWORD = "QWE1rty2";

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        HttpUrl originalHttpUrl = original.url();

        HttpUrl url = originalHttpUrl.newBuilder()
                .build();

        String token = Credentials.basic(USER_NAME, PASSWORD);
        // Request customization: add request headers
        Request.Builder requestBuilder = original.newBuilder()
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", token)
                .url(url);

        Request request = requestBuilder.build();
        return chain.proceed(request);
    }


}
