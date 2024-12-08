package qa.common.testrail;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.reflect.TypeToken;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import qa.common.testrail.models.Result;
import qa.common.testrail.services.CaseService;
import qa.common.testrail.services.ResultService;
import qa.common.testrail.services.RunService;
import qa.common.testrail.services.SuiteService;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class TestRailClient {

    public static final String BASE_URL = "testrailurl";
    private static Logger logger = LoggerFactory.getLogger(TestRailClient.class);
    public CaseService testCase;
    public ResultService testResult;
    public RunService testRun;
    public SuiteService suite;
    private Retrofit retrofit;

    public TestRailClient() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .addInterceptor(new TestRailUrlInterceptor())
                .addInterceptor(new TestrailAuthInterceptor())
                .addInterceptor(new HTTPLogInterceptor())
                .build();

        final Gson gson = new GsonBuilder()
                .registerTypeAdapter(new TypeToken<List<Result>>() {
                }.getType(), new ResponseDeserialization())
                .registerTypeAdapter(Date.class, (JsonDeserializer<Date>) (jsonElement, type, context) -> new Date(jsonElement.getAsJsonPrimitive().getAsLong()))
                .create();

        retrofit = new Retrofit.Builder()
                .client(client)
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        initServices();
    }

    private void initServices() {
        testCase = retrofit.create(CaseService.class);
        testResult = retrofit.create(ResultService.class);
        testRun = retrofit.create(RunService.class);
        suite = retrofit.create(SuiteService.class);
    }
}
