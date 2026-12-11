package com.example.go.logic;

import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import com.amap.api.location.AMapLocation;
import com.amap.api.location.AMapLocationClient;
import com.amap.api.location.AMapLocationClientOption;
import com.amap.api.location.AMapLocationListener;
import com.example.go.BuildConfig;

public class AmapLocator {

    public interface Callback {
        void onResult(Location location, String address, String error);
    }

    private static volatile Location sLastFix;

    public static Location lastFix() {
        Location l = sLastFix;
        if (l == null) return null;
        return android.os.SystemClock.elapsedRealtime() - l.getElapsedRealtimeNanos() / 1000000L < 120000
                ? l : null;
    }

    public static boolean isAvailable() {
        try {
            return !BuildConfig.AMAP_ANDROID_KEY.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static void locateOnce(Context ctx, Callback cb) {
        try {

            AMapLocationClient.updatePrivacyShow(ctx.getApplicationContext(), true, true);
            AMapLocationClient.updatePrivacyAgree(ctx.getApplicationContext(), true);

            AMapLocationClient client = new AMapLocationClient(ctx.getApplicationContext());
            client.setApiKey(BuildConfig.AMAP_ANDROID_KEY);

            AMapLocationClientOption opt = new AMapLocationClientOption();
            opt.setLocationMode(AMapLocationClientOption.AMapLocationMode.Hight_Accuracy);
            opt.setGpsFirst(true);
            opt.setOnceLocation(true);
            opt.setOnceLocationLatest(true);
            opt.setNeedAddress(true);
            opt.setHttpTimeOut(10000);
            client.setLocationOption(opt);

            Handler ui = new Handler(Looper.getMainLooper());
            final boolean[] done = {false};
            AMapLocationListener listener = loc -> {
                if (done[0]) return;
                done[0] = true;
                client.stopLocation();
                client.onDestroy();
                ui.post(() -> {
                    if (loc == null) {
                        cb.onResult(null, null, "定位结果为空");
                    } else if (loc.getErrorCode() != 0) {
                        cb.onResult(null, null,
                                loc.getErrorInfo() + " (code " + loc.getErrorCode() + ")");
                    } else {
                        Location l = new Location("amap");
                        l.setLatitude(loc.getLatitude());
                        l.setLongitude(loc.getLongitude());
                        l.setAccuracy(loc.getAccuracy());
                        l.setTime(System.currentTimeMillis());
                        l.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
                        sLastFix = l;
                        cb.onResult(l, loc.getAddress(), null);
                    }
                });
            };
            client.setLocationListener(listener);
            client.startLocation();
        } catch (Exception e) {
            cb.onResult(null, null, "定位初始化失败：" + e.getMessage());
        }
    }
}
