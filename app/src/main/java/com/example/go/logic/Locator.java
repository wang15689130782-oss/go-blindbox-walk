package com.example.go.logic;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import androidx.core.content.ContextCompat;

public class Locator {

    public static boolean hasPermission(Context ctx) {
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static Location lastKnown(Context ctx) {
        if (!hasPermission(ctx)) return null;
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        Location best = null;

        for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException ignored) {
            } catch (IllegalArgumentException ignored) {
            }
        }
        return best;
    }

    public interface FreshCallback {
        void onLocation(Location location);
    }

    public static void freshLocation(Context ctx, long timeoutMs, FreshCallback cb) {
        Location fallback = lastKnown(ctx);
        android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        if (!hasPermission(ctx)) {
            h.post(() -> cb.onLocation(fallback));
            return;
        }
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        final boolean[] done = {false};
        final Location[] best = {null};
        final android.location.LocationListener[] listeners = new android.location.LocationListener[2];

        Runnable finish = () -> {
            if (done[0]) return;
            done[0] = true;
            for (android.location.LocationListener l : listeners) {
                if (l != null) {
                    try { lm.removeUpdates(l); } catch (SecurityException ignored) {}
                }
            }
            Location result = best[0] != null ? best[0] : fallback;
            cb.onLocation(result);
        };

        String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER};
        for (int i = 0; i < providers.length; i++) {
            final int idx = i;
            try {
                listeners[i] = location -> {
                    if (done[0]) return;
                    if (best[0] == null || location.getAccuracy() < best[0].getAccuracy()) {
                        best[0] = location;
                    }

                    finish.run();
                };
                lm.requestLocationUpdates(providers[idx], 0L, 0f, listeners[i],
                        android.os.Looper.getMainLooper());
            } catch (SecurityException e) {
                listeners[i] = null;
            } catch (IllegalArgumentException e) {
                listeners[i] = null;
            }
        }
        h.postDelayed(finish, timeoutMs);
    }

    public static double distance(double lng1, double lat1, double lng2, double lat2) {
        double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static void setMockLocation(Context ctx, double lat, double lng) {
        if (!hasPermission(ctx)) return;
        LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        try {
            lm.addTestProvider(LocationManager.GPS_PROVIDER, false, false, false, false,
                    true, true, true, android.location.Criteria.ACCURACY_FINE, 0);
            lm.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true);
            Location l = new Location(LocationManager.GPS_PROVIDER);
            l.setLatitude(lat);
            l.setLongitude(lng);
            l.setAccuracy(5f);
            l.setTime(System.currentTimeMillis());
            l.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
            lm.setTestProviderLocation(LocationManager.GPS_PROVIDER, l);
            android.util.Log.e("LocatorMock", "mock set ok " + lat + "," + lng);
        } catch (Exception e) {
            android.util.Log.e("LocatorMock", "mock failed", e);
        }
    }
}
