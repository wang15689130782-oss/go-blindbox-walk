package com.example.go.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.amap.api.maps.AMap;
import com.amap.api.maps.CameraUpdateFactory;
import com.amap.api.maps.MapView;
import com.amap.api.maps.UiSettings;
import com.amap.api.maps.model.CameraPosition;
import com.amap.api.maps.model.LatLng;
import com.amap.api.maps.model.MyLocationStyle;
import com.example.go.R;
import com.example.go.logic.AmapLocator;
import com.example.go.logic.Locator;
import com.google.android.material.button.MaterialButton;

public class FullMapActivity extends AppCompatActivity {

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_RADIUS = "radius";

    private static final int REQ_LOC = 2;

    private MapView mapView;
    private AMap amap;
    private MaterialButton btnBack, btnLocate;
    private boolean centered = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            com.amap.api.maps.MapsInitializer.updatePrivacyShow(this, true, true);
            com.amap.api.maps.MapsInitializer.updatePrivacyAgree(this, true);
            com.amap.api.location.AMapLocationClient.updatePrivacyShow(this, true, true);
            com.amap.api.location.AMapLocationClient.updatePrivacyAgree(this, true);
        } catch (Exception ignored) {
        }

        setContentView(R.layout.activity_full_map);

        findViewById(R.id.top_controls).setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), bars.top + 12, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        mapView = findViewById(R.id.full_map);
        btnBack = findViewById(R.id.btn_back);
        btnLocate = findViewById(R.id.btn_locate);

        mapView.onCreate(savedInstanceState);
        amap = mapView.getMap();
        UiSettings us = amap.getUiSettings();
        us.setZoomControlsEnabled(false);
        us.setMyLocationButtonEnabled(false);
        us.setScaleControlsEnabled(false);

        btnBack.setOnClickListener(v -> finish());
        btnLocate.setOnClickListener(v -> {
            if (!Locator.hasPermission(this)) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOC);
                return;
            }
            centerOnMe();
        });

        MyLocationStyle style = new MyLocationStyle();

        style.myLocationType(MyLocationStyle.LOCATION_TYPE_LOCATION_ROTATE);
        style.interval(2500);
        style.strokeColor(0x4D4285F4).strokeWidth(3f).radiusFillColor(0x224285F4);
        amap.setMyLocationStyle(style);
        amap.setMyLocationEnabled(Locator.hasPermission(this));

        double lat = getIntent().getDoubleExtra(EXTRA_LAT, 0);
        double lng = getIntent().getDoubleExtra(EXTRA_LNG, 0);
        int radius = getIntent().getIntExtra(EXTRA_RADIUS, 1000);
        if (lat != 0 || lng != 0) {
            amap.moveCamera(CameraUpdateFactory.newCameraPosition(
                    new CameraPosition(new LatLng(lat, lng), zoomForRadius(radius), 0f, 0f)));
            centered = true;
        } else if (Locator.hasPermission(this)) {

            Location fix = AmapLocator.lastFix();
            if (fix == null) fix = Locator.lastKnown(this);
            if (fix != null) {
                amap.moveCamera(CameraUpdateFactory.newCameraPosition(
                        new CameraPosition(new LatLng(fix.getLatitude(), fix.getLongitude()),
                                zoomForRadius(radius), 0f, 0f)));
                centered = true;
            }
        }
    }

    private static float zoomForRadius(int radiusM) {
        if (radiusM <= 500) return 16f;
        if (radiusM <= 1000) return 15.5f;
        if (radiusM <= 2000) return 14.5f;
        if (radiusM <= 3000) return 14f;
        if (radiusM <= 5000) return 13f;
        return 12.5f;
    }

    private void centerOnMe() {
        if (amap == null) return;
        Location loc = null;
        if (amap != null && amap.getMyLocation() != null) loc = amap.getMyLocation();
        if (loc == null) loc = AmapLocator.lastFix();
        if (loc == null) loc = Locator.lastKnown(this);
        if (loc == null) {
            com.google.android.material.snackbar.Snackbar.make(
                    findViewById(R.id.full_map), "暂时拿不到位置，请到空旷处再试",
                    com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
            return;
        }
        amap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                new LatLng(loc.getLatitude(), loc.getLongitude()), amap.getCameraPosition().zoom));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            amap.setMyLocationEnabled(true);
            centerOnMe();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        mapView.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        mapView.onDestroy();
        super.onDestroy();
    }
}
