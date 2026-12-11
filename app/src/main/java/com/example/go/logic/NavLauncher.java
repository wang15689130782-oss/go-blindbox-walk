package com.example.go.logic;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import java.util.ArrayList;
import java.util.List;

public class NavLauncher {

    public static class NavApp {
        public final String label;
        public final String packageName;
        public final android.graphics.drawable.Drawable icon;
        NavApp(String label, String packageName, android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    private static final String[] NAV_PACKAGES = {
            "com.autonavi.minimap",
            "com.baidu.BaiduMap",
            "com.tencent.map",
    };

    public static boolean isNavCapable(String pkg) {
        for (String p : NAV_PACKAGES) if (p.equals(pkg)) return true;
        return false;
    }

    public static List<NavApp> detect(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<NavApp> apps = new ArrayList<>();

        for (String pkg : NAV_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                apps.add(new NavApp(appLabel(pm, pkg), pkg, appIcon(pm, pkg)));
            } catch (PackageManager.NameNotFoundException ignored) {

            }
        }

        Intent geo = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"));
        List<ResolveInfo> resolves = pm.queryIntentActivities(geo, 0);
        for (ResolveInfo r : resolves) {
            String pkg = r.activityInfo.packageName;
            if (isNavCapable(pkg)) continue;
            apps.add(new NavApp(String.valueOf(r.loadLabel(pm)), pkg, r.loadIcon(pm)));
        }
        return apps;
    }

    private static String appLabel(PackageManager pm, String pkg) {
        try {
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static android.graphics.drawable.Drawable appIcon(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationIcon(pkg);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    public static boolean navigate(Context ctx, NavApp app, double lng, double lat, String name) {
        Intent intent = buildIntent(app.packageName, lng, lat, name);
        if (intent == null) return false;
        try {
            intent.setPackage(app.packageName);
            ctx.startActivity(intent);
            return true;
        } catch (Exception e) {

            return fallback(ctx, lng, lat, name);
        }
    }

    public static boolean fallback(Context ctx, double lng, double lat, String name) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + Uri.encode(name) + ")"));
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Intent buildIntent(String pkg, double lng, double lat, String name) {
        switch (pkg) {
            case "com.autonavi.minimap":
                return new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "amapuri://route/plan/?sourceApplication=go"
                                + "&sname=" + Uri.encode("我的位置")
                                + "&dname=" + Uri.encode(name)
                                + "&dlat=" + lat + "&dlon=" + lng
                                + "&dev=0&m=0&t=2&coordinate=gaode&callertype=android"));
            case "com.baidu.BaiduMap":
                return new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "baidumap://map/direction?destination=" + lat + "," + lng
                                + "&coord_type=gcj02&mode=walking&src=go"
                                + "&destination_name=" + Uri.encode(name)));
            case "com.tencent.map":
                return new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "qqmap://map/routeplan?type=walk&from=" + Uri.encode("我的位置")
                                + "&fromcoord=current&to=" + Uri.encode(name)
                                + "&tocoord=" + lat + "," + lng + "&referer=go"));
            default:
                return null;
        }
    }
}
