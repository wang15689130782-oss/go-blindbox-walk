package com.example.go.ui;

import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.bumptech.glide.Glide;
import com.example.go.R;
import com.example.go.data.AmapApi;
import com.example.go.data.Poi;
import com.example.go.db.AppDb;
import com.example.go.logic.Locator;
import com.example.go.logic.NavLauncher;
import com.example.go.logic.ThemePrefs;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textview.MaterialTextView;
import java.util.List;

public class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_POI = "poi";
    public static final String EXTRA_JOURNEY_ID = "journey_id";
    public static final String EXTRA_FROM_LNG = "from_lng";
    public static final String EXTRA_FROM_LAT = "from_lat";

    private static final String PREF_NAV = "nav_prefs";
    private static final String KEY_DEFAULT_PKG = "default_nav_pkg";

    private static final float ARRIVE_RADIUS_M = 50f;
    private static final int ARRIVE_FIXES = 3;

    private Poi poi;
    private long journeyId;
    private double fromLng, fromLat;

    private ShapeableImageView mapImage, bgImage;
    private MaterialTextView nameText, addrText, metaText, distText;
    private MaterialButton btnGo, btnArrived;

    private int nearFixes = 0;
    private boolean marked = false;
    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location l) {
            if (marked || journeyId <= 0) return;
            double d = Locator.distance(l.getLongitude(), l.getLatitude(), poi.lng(), poi.lat());
            if (d < ARRIVE_RADIUS_M) {
                nearFixes++;
                if (nearFixes >= ARRIVE_FIXES) autoMarkArrived();
            } else {
                nearFixes = 0;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemePrefs.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        poi = getIntent().getSerializableExtra(EXTRA_POI) instanceof Poi
                ? (Poi) getIntent().getSerializableExtra(EXTRA_POI) : null;
        journeyId = getIntent().getLongExtra(EXTRA_JOURNEY_ID, -1);
        fromLng = getIntent().getDoubleExtra(EXTRA_FROM_LNG, 0);
        fromLat = getIntent().getDoubleExtra(EXTRA_FROM_LAT, 0);

        if (poi == null) { finish(); return; }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("你的盲盒目的地");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        mapImage = findViewById(R.id.map_image);
        bgImage = findViewById(R.id.bg_image);
        nameText = findViewById(R.id.poi_name);
        addrText = findViewById(R.id.poi_addr);
        metaText = findViewById(R.id.poi_meta);
        distText = findViewById(R.id.poi_distance);
        btnGo = findViewById(R.id.btn_go);
        btnArrived = findViewById(R.id.btn_arrived);

        nameText.setText(poi.name);
        addrText.setText(poi.address == null ? "" : (poi.province + poi.city + poi.district + " " + poi.address));
        metaText.setText(buildMeta());
        distText.setText(poi.distance == null ? "" : "距你 " + poi.distance + " 米");

        String photoUrl = poi.photos == null ? null : poi.photos.firstUrl();
        Glide.with(this)
                .load(photoUrl != null ? photoUrl
                        : AmapApi.staticMapUrl(poi.lng(), poi.lat(), fromLng, fromLat, 720))
                .centerCrop()
                .into(bgImage);

        Glide.with(this)
                .load(AmapApi.staticMapUrl(poi.lng(), poi.lat(), fromLng, fromLat, 720))
                .centerCrop()
                .into(mapImage);

        btnGo.setOnClickListener(v -> startNavigation());
        btnArrived.setOnClickListener(v -> confirmArrived());
    }

    private String buildMeta() {
        StringBuilder sb = new StringBuilder();
        if (poi.type != null && !poi.type.isEmpty()) sb.append(poi.type.split(";")[poi.type.split(";").length - 1]);
        if (poi.bizExt != null) {
            if (poi.bizExt.rating instanceof Number) sb.append("  ·  评分 ").append(poi.bizExt.rating);
            if (poi.bizExt.openTime instanceof String && !poi.bizExt.openTime.toString().isEmpty())
                sb.append("  ·  ").append(poi.bizExt.openTime);
        }
        return sb.toString();
    }

    private void startNavigation() {
        String defPkg = defaultPkg();
        if (defPkg != null) {
            List<NavLauncher.NavApp> apps = NavLauncher.detect(this);
            for (NavLauncher.NavApp app : apps) {
                if (app.packageName.equals(defPkg)) {
                    launch(app);
                    return;
                }
            }
        }
        showNavPicker();
    }

    private void showNavPicker() {
        List<NavLauncher.NavApp> apps = NavLauncher.detect(this);

        if (apps.isEmpty()) {
            boolean ok = NavLauncher.fallback(this, poi.lng(), poi.lat(), poi.name);
            if (!ok) Toast.makeText(this, "手机上没找到任何地图应用", Toast.LENGTH_LONG).show();
            return;
        }

        android.content.SharedPreferences pref = getSharedPreferences(PREF_NAV, Context.MODE_PRIVATE);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_nav_picker, null);
        LinearLayout list = view.findViewById(R.id.nav_list);
        for (NavLauncher.NavApp app : apps) {
            View item = LayoutInflater.from(this).inflate(R.layout.item_nav_app, list, false);
            android.widget.ImageView icon = item.findViewById(R.id.nav_icon);
            MaterialTextView label = item.findViewById(R.id.nav_label);
            MaterialButton def = item.findViewById(R.id.btn_default);
            icon.setImageDrawable(app.icon);
            label.setText(app.label);
            def.setOnClickListener(v -> {
                pref.edit().putString(KEY_DEFAULT_PKG, app.packageName).apply();
                Toast.makeText(this, "已设为默认导航", Toast.LENGTH_SHORT).show();
            });
            item.setOnClickListener(v -> launch(app));
            list.addView(item);
        }
        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        dialog.setContentView(view);
        dialog.show();
    }

    private String defaultPkg() {
        return getSharedPreferences(PREF_NAV, Context.MODE_PRIVATE).getString(KEY_DEFAULT_PKG, null);
    }

    private void launch(NavLauncher.NavApp app) {
        boolean ok = NavLauncher.navigate(this, app, poi.lng(), poi.lat(), poi.name);
        if (!ok) Toast.makeText(this, "跳转失败，试试其他地图", Toast.LENGTH_SHORT).show();
    }

    private void confirmArrived() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("标记到达")
                .setMessage("已经走到 " + poi.name + " 了吗？")
                .setPositiveButton("到啦", (d, w) -> markArrived())
                .setNegativeButton("还没", null)
                .show();
    }

    private void autoMarkArrived() {
        markArrived();
        Toast.makeText(this, "检测到你已到达，足迹 +1", Toast.LENGTH_SHORT).show();
    }

    private void markArrived() {
        if (marked) return;
        marked = true;
        AppDb.get(this).journeyDao().markArrived(journeyId);
        btnArrived.setEnabled(false);
        btnArrived.setText("已到达 ✓");
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (journeyId > 0 && Locator.hasPermission(this)) {
            try {
                LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                long minTimeMs = 3000;
                float minDistM = 5f;
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTimeMs, minDistM, listener);
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, minTimeMs, minDistM, listener);
                }
            } catch (SecurityException ignored) {
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        lm.removeUpdates(listener);
    }
}
