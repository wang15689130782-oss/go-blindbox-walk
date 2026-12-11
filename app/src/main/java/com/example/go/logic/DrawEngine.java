package com.example.go.logic;

import android.content.Context;
import android.location.Location;
import androidx.annotation.NonNull;
import com.example.go.data.AmapApi;
import com.example.go.data.AroundResponse;
import com.example.go.data.Poi;
import com.example.go.db.AppDb;
import com.example.go.db.Journey;
import com.example.go.db.JourneyDao;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import retrofit2.Response;

public class DrawEngine {

    public static class Theme {
        public final String label;
        public final String typecodes;
        public Theme(String label, String typecodes) {
            this.label = label;
            this.typecodes = typecodes;
        }
    }

    public static final Theme[] THEMES = {
            new Theme("随便逛逛", ""),
            new Theme("美食盲盒", "050000|071000"),
            new Theme("公园绿地", "110101|110105"),
            new Theme("文化场馆", "140000"),
            new Theme("购物盲盒", "060000"),
            new Theme("生活服务", "070000"),
    };

    public static class NoResultException extends Exception {
    }

    private static final String[] BROAD_TYPES = {
            "050000",
            "060000",
            "070000",
            "140000",
            "110101",
            "080000",
    };

    private final Context ctx;

    private final Random random = new Random();

    private final List<Poi> pool = new ArrayList<>();
    private String poolKey = "";

    private int lastPages = 0;
    private String lastBand = "";
    private String lastCenter = "";
    private String fallbackNote = "";
    private final List<String> pageLog = new ArrayList<>();

    public DrawEngine(Context ctx) {

        this.ctx = ctx;
    }

    private Context appContext() {
        return ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
    }

    public Poi draw(Location center, int minM, int maxM, Theme theme, boolean excludeArrived)
            throws NoResultException, IOException {
        String key = (center.getLongitude() + "," + center.getLatitude())
                + "|" + minM + "-" + maxM + "|" + theme.label;
        if (pool.isEmpty() || !key.equals(poolKey)) {
            refill(center, minM, maxM, theme);
            poolKey = key;
        }
        if (pool.isEmpty()) throw new NoResultException();

        int idx = random.nextInt(pool.size());
        Poi picked = pool.remove(idx);

        if (excludeArrived) {
            JourneyDao dao = AppDb.get(appContext()).journeyDao();
            int guard = 0;
            while (dao.findArrivedByPoi(picked.id) != null && !pool.isEmpty() && guard++ < 10) {
                idx = random.nextInt(pool.size());
                picked = pool.remove(idx);
            }
        }
        return picked;
    }

    private void refill(Location center, int minM, int maxM, Theme theme) throws IOException {
        pool.clear();
        List<Poi> band = new ArrayList<>();
        List<Poi> fallback = new ArrayList<>();
        pageLog.clear();
        fallbackNote = "";
        lastPages = 0;
        lastBand = minM + "-" + maxM + "m";
        lastCenter = String.format(Locale.US, "%.4f,%.4f",
                center.getLatitude(), center.getLongitude());
        int attempts = 0;

        String cat1, cat2 = null;
        cat1 = theme.typecodes.isEmpty()
                ? BROAD_TYPES[random.nextInt(BROAD_TYPES.length)] : theme.typecodes;
        if (theme.typecodes.isEmpty()) {
            cat2 = BROAD_TYPES[random.nextInt(BROAD_TYPES.length)];
            if (cat2.equals(cat1)) {
                cat2 = BROAD_TYPES[(java.util.Arrays.asList(BROAD_TYPES).indexOf(cat1) + 1
                        + random.nextInt(BROAD_TYPES.length - 1)) % BROAD_TYPES.length];
            }
        }

        String[] cats = cat2 == null ? new String[]{cat1} : new String[]{cat1, cat2};
        for (String typecodes : cats) {
            if (band.size() >= 10 || attempts >= 8) break;

            double[] r1 = fetchPage(center, minM, maxM, typecodes, 1, "distance", band, fallback);
            attempts++;
            if (band.size() >= 10) break;
            if (r1 == null) continue;
            if (r1[1] < minM) {

                int tp = clampPage((int) Math.ceil(minM / Math.max(r1[1], 1.0) * 0.9), 2, 40);
                double[] r2 = fetchPage(center, minM, maxM, typecodes, tp, "distance", band, fallback);
                attempts++;
                double[] rLast = r2;
                int pLast = tp;

                while (band.size() < 10 && attempts < 8 && rLast != null && rLast[1] < minM) {
                    double rate = Math.max((rLast[1] - r1[1]) / Math.max(pLast - 1, 1), 5.0);
                    int np = clampPage(pLast + (int) Math.ceil((minM - rLast[1]) / rate),
                            pLast + 1, 40);
                    double[] r = fetchPage(center, minM, maxM, typecodes, np, "distance", band, fallback);
                    attempts++;
                    rLast = r;
                    pLast = np;
                }

                while (band.size() < 10 && attempts < 8 && rLast != null
                        && rLast[0] > maxM && pLast > 1) {
                    int np = Math.max(1, pLast - Math.max(1, pLast / 2));
                    double[] r = fetchPage(center, minM, maxM, typecodes, np, "distance", band, fallback);
                    attempts++;
                    rLast = r;
                    pLast = np;
                }
            } else {

                int p = 2;
                while (attempts < 8 && band.size() < 10) {
                    double[] r = fetchPage(center, minM, maxM, typecodes, p, "distance", band, fallback);
                    attempts++;
                    if (r == null || r[0] > maxM) break;
                    p++;
                }
            }
        }

        if (attempts < 8 && band.size() < 10) {
            fetchPage(center, minM, maxM, cat1, 1 + random.nextInt(3), null, band, fallback);
        }

        java.util.Set<String> drawn = new java.util.HashSet<>(
                AppDb.get(appContext()).journeyDao().drawnPoiIds());
        java.util.LinkedHashSet<String> ids = new java.util.LinkedHashSet<>();
        List<Poi> freshBand = new ArrayList<>();
        for (Poi p : band) if (p.id != null && !drawn.contains(p.id) && ids.add(p.id)) freshBand.add(p);
        List<Poi> merged = new ArrayList<>();
        if (!freshBand.isEmpty()) {
            merged = freshBand;
        } else if (band.isEmpty() && !fallback.isEmpty()) {
            for (Poi p : fallback) if (p.id != null && !drawn.contains(p.id) && ids.add(p.id)) merged.add(p);
            fallbackNote = "目标区间 " + lastBand + " 内没有任何地点（周围可能是海或未开发区域），已改抽最近的可用地点";
        } else {

            for (Poi p : band) if (p.id != null && ids.add(p.id)) merged.add(p);
            if (merged.isEmpty() && !fallback.isEmpty()) {
                for (Poi p : fallback) if (p.id != null && ids.add(p.id)) merged.add(p);
                fallbackNote = "目标区间 " + lastBand + " 内没有任何地点，已改抽最近的可用地点";
            }
        }
        pool.addAll(merged);
        Collections.shuffle(pool);
        android.util.Log.d("DrawEngine", "补货: " + lastBand + " 页数=" + lastPages
                + " 原始候选=" + band.size() + " 池=" + pool.size());
    }

    private double[] fetchPage(Location center, int minM, int maxM, String typecodes,
                               int page, String sortrule, List<Poi> band, List<Poi> fallback)
            throws IOException {
        String loc = center.getLongitude() + "," + center.getLatitude();
        Response<AroundResponse> resp = AmapApi.get().placeAround(
                AmapApi.key(), loc, maxM, typecodes, 25, page, sortrule).execute();
        if (!(resp.isSuccessful() && resp.body() != null && "1".equals(resp.body().status))) {
            String msg = "P" + page + ": 请求失败 "
                    + (resp.body() == null ? "" : resp.body().info);
            pageLog.add(msg);
            android.util.Log.d("DrawEngine", msg);
            return null;
        }
        lastPages++;
        List<Poi> pois = resp.body().pois;
        if (pois == null || pois.isEmpty()) {
            pageLog.add("P" + page + ": 空页");
            return null;
        }
        double nearest = Double.MAX_VALUE, farthest = 0;
        int added = 0;
        for (Poi p : pois) {
            if (p.name == null || p.name.trim().isEmpty()) continue;
            double d = Locator.distance(center.getLongitude(), center.getLatitude(),
                    p.lng(), p.lat());
            nearest = Math.min(nearest, d);
            farthest = Math.max(farthest, d);
            if (d >= minM && d <= maxM) {
                band.add(p);
                added++;
            } else if (d < minM && fallback.size() < 60) {
                fallback.add(p);
            }
        }
        String sortTag = "distance".equals(sortrule) ? "距" : "综";
        pageLog.add(String.format(Locale.US, "P%d(%s): %d个 %d~%dm 命中%d",
                page, sortTag, pois.size(), (int) nearest, (int) farthest, added));
        return new double[]{nearest == Double.MAX_VALUE ? 0 : nearest, farthest};
    }

    private static int clampPage(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public String refillStats() {
        StringBuilder sb = new StringBuilder();
        sb.append("圆心 ").append(lastCenter).append("  区间 ").append(lastBand).append('\n');
        for (String line : pageLog) sb.append(line).append('\n');
        if (!fallbackNote.isEmpty()) sb.append(fallbackNote).append('\n');
        sb.append("最终候选 ").append(pool.size()).append(" 个");
        return sb.toString();
    }

    public String fallbackNote() {
        return fallbackNote.isEmpty() ? null : fallbackNote;
    }

    public void invalidate() {
        pool.clear();
        poolKey = "";
    }

    public long saveJourney(Poi poi, Location from, int radiusM) {
        Journey j = new Journey();
        j.time = System.currentTimeMillis();
        j.poiId = poi.id;
        j.name = poi.name;
        j.address = poi.address;
        j.type = poi.type;
        j.lng = poi.lng();
        j.lat = poi.lat();
        j.distanceM = (int) Locator.distance(from.getLongitude(), from.getLatitude(), poi.lng(), poi.lat());
        j.arrived = false;
        return AppDb.get(appContext()).journeyDao().insert(j);
    }
}
