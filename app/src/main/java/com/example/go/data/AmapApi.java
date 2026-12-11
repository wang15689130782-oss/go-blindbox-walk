package com.example.go.data;

import com.example.go.BuildConfig;
import java.util.concurrent.TimeUnit;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class AmapApi {

    public interface Service {

        @GET("v3/place/around")
        Call<AroundResponse> placeAround(
                @Query("key") String key,
                @Query("location") String location,
                @Query("radius") int radiusMeters,
                @Query("types") String types,
                @Query("offset") int offset,
                @Query("page") int page,
                @Query("sortrule") String sortrule
        );

        @GET("v3/geocode/regeo")
        Call<RegeoResponse> regeo(
                @Query("key") String key,
                @Query("location") String location
        );
    }

    private static Service sService;

    public static synchronized Service get() {
        if (sService == null) {
            sService = new Retrofit.Builder()
                    .baseUrl("https://restapi.amap.com/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(new okhttp3.OkHttpClient.Builder()
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(10, TimeUnit.SECONDS)
                            .build())
                    .build()
                    .create(Service.class);
        }
        return sService;
    }

    public static String key() {
        return BuildConfig.AMAP_KEY;
    }

    public static String staticMapUrl(double lng, double lat, double userLng, double userLat, int widthPx) {

        return "https://restapi.amap.com/v3/staticmap"
                + "?key=" + key()
                + "&location=" + lng + "," + lat
                + "&markers=mid,0xFF5533,B:" + lng + "," + lat
                + "|mid,0x2277CC,A:" + userLng + "," + userLat
                + "&paths=10,0x2277CC,1,,:" + userLng + "," + userLat + ";" + lng + "," + lat
                + "&zoom=14&size=" + widthPx + "*160";
    }
}
