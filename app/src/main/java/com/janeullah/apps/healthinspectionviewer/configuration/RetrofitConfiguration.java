package com.janeullah.apps.healthinspectionviewer.configuration;

import com.janeullah.apps.healthinspectionviewer.constants.HerokuConstants;
import com.janeullah.apps.healthinspectionviewer.services.aws.AwsElasticSearchService;
import com.janeullah.apps.healthinspectionviewer.services.heroku.HerokuElasticSearchService;
import com.janeullah.apps.healthinspectionviewer.services.yelp.YelpService;

import okhttp3.OkHttpClient;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static com.janeullah.apps.healthinspectionviewer.constants.AwsElasticSearchConstants.AWS_ES_HOST_URL;
import static com.janeullah.apps.healthinspectionviewer.constants.YelpConstants.YELP_API_HOST;

/**
 * https://stackoverflow.com/questions/36498131/set-dynamic-base-url-using-retrofit-2-0-and-dagger-2
 * https://github.com/square/okhttp/wiki/Interceptors
 * https://futurestud.io/tutorials/retrofit-2-log-requests-and-responses
 *
 * @author Jane Ullah
 * @date 5/4/2017.
 */
public final class RetrofitConfiguration {
    public static final String TAG = "RetrofitConfig";

    private static OkHttpClient.Builder httpClient;

    public static final YelpService YELP_SERVICE;
    public static final AwsElasticSearchService AWS_ELASTIC_SEARCH_SERVICE;
    public static final HerokuElasticSearchService HEROKU_ELASTIC_SEARCH_SERVICE;

    private RetrofitConfiguration() {}

    static {
        setOkHttpClient();

        YELP_SERVICE = getRetrofitBuilder(YELP_API_HOST).build().create(YelpService.class);
        AWS_ELASTIC_SEARCH_SERVICE =
                getRetrofitBuilder(AWS_ES_HOST_URL).build().create(AwsElasticSearchService.class);
        HEROKU_ELASTIC_SEARCH_SERVICE =
                getRetrofitBuilder(HerokuConstants.ES_HOST_URL)
                        .build()
                        .create(HerokuElasticSearchService.class);
    }

    private static void setOkHttpClient() {
        httpClient = new OkHttpClient.Builder();
    }

    private static Retrofit.Builder getRetrofitBuilder(String apiBaseUrl) {
        if (apiBaseUrl == null || !apiBaseUrl.startsWith("https://")) {
            throw new IllegalArgumentException("Provider endpoints require HTTPS");
        }
        return new Retrofit.Builder()
                .addConverterFactory(GsonConverterFactory.create())
                .client(httpClient.build())
                .baseUrl(apiBaseUrl);
    }

    public static <T> boolean isFromCache(Response<T> response) {
        return response.raw().cacheResponse() != null;
    }

    public static <T> boolean isFromNetwork(Response<T> response) {
        return response.raw().networkResponse() != null;
    }
}
