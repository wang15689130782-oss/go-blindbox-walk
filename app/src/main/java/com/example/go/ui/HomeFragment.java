package com.example.go.ui;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import com.example.go.R;
import com.example.go.data.AmapApi;
import com.example.go.data.Poi;
import com.example.go.data.RegeoResponse;
import com.example.go.logic.AmapLocator;
import com.example.go.logic.DrawEngine;
import com.example.go.logic.Locator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textview.MaterialTextView;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {

    private static final int REQ_LOC = 1;
    private static final long DRAW_ANIM_MS = 2500;

    private static final int[][] PRESET_BANDS = {
            {0, 500}, {500, 1000}, {1000, 2000}, {2000, 3000}, {3000, 5000}
    };

    private MaterialTextView locationText;
    private MaterialButton drawBtn;
    private MaterialButton refreshBtn;
    private com.amap.api.maps.MapView mapView;
    private com.amap.api.maps.AMap amap;
    private View mapContainer;
    private MaterialButton fullmapBtn;
    private ChipGroup radiusGroup;
    private TextInputLayout customRadiusLayout;
    private TextInputEditText customRadiusInput;
    private com.google.android.material.textfield.MaterialAutoCompleteTextView poiTypeInput;
    private View drawOverlay;
    private View boxView;
    private MaterialTextView drawText;

    private DrawEngine engine;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ObjectAnimator boxAnim;

    private int radiusM = 1000;
    private int radiusMinM = 500;
    private int presetIndex = 1;
    private int themeIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        engine = new DrawEngine(requireContext());
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(v, (iv, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, 0);
            return insets;
        });

        locationText = v.findViewById(R.id.location_text);
        drawBtn = v.findViewById(R.id.btn_draw);
        refreshBtn = v.findViewById(R.id.btn_refresh_loc);
        mapContainer = v.findViewById(R.id.map_container);
        fullmapBtn = v.findViewById(R.id.btn_fullmap);
        mapView = v.findViewById(R.id.home_map);
        radiusGroup = v.findViewById(R.id.radius_group);
        customRadiusLayout = v.findViewById(R.id.custom_radius_layout);
        customRadiusInput = v.findViewById(R.id.custom_radius_input);
        poiTypeInput = v.findViewById(R.id.poi_type_input);
        drawOverlay = v.findViewById(R.id.draw_overlay);
        boxView = v.findViewById(R.id.box_view);
        drawText = v.findViewById(R.id.draw_text);

        loadPrefs();
        setupTypeDropdown();
        setupRadiusChips();

        drawBtn.setOnClickListener(x -> startDraw(false));
        refreshBtn.setOnClickListener(x -> doFreshLocation());
        mapContainer.setOnClickListener(x -> openFullMap());
        fullmapBtn.setOnClickListener(x -> openFullMap());

        setupHomeMap(savedInstanceState);

        requestLocationIfNeeded();
        refreshLocation();
    }

    private void setupHomeMap(Bundle savedInstanceState) {
        try {

            com.amap.api.maps.MapsInitializer.updatePrivacyShow(requireContext(), true, true);
            com.amap.api.maps.MapsInitializer.updatePrivacyAgree(requireContext(), true);
        } catch (Exception ignored) {
        }
        mapView.onCreate(savedInstanceState);
        amap = mapView.getMap();
        com.amap.api.maps.UiSettings us = amap.getUiSettings();
        us.setZoomControlsEnabled(false);
        us.setMyLocationButtonEnabled(false);
        us.setScaleControlsEnabled(false);

        us.setAllGesturesEnabled(false);
        if (Locator.hasPermission(requireContext())) enableBlueDot();
    }

    private void enableBlueDot() {
        if (amap == null) return;
        com.amap.api.location.AMapLocationClient.updatePrivacyShow(requireContext(), true, true);
        com.amap.api.location.AMapLocationClient.updatePrivacyAgree(requireContext(), true);
        com.amap.api.maps.model.MyLocationStyle style = new com.amap.api.maps.model.MyLocationStyle();

        style.myLocationType(com.amap.api.maps.model.MyLocationStyle.LOCATION_TYPE_FOLLOW);
        style.interval(2500);
        style.strokeColor(0x334285F4).strokeWidth(2f)
                .radiusFillColor(0x224285F4);
        amap.setMyLocationStyle(style);
        amap.setMyLocationEnabled(true);
    }

    private void openFullMap() {
        Location loc = AmapLocator.lastFix();
        if (loc == null) loc = Locator.lastKnown(requireContext());
        Intent i = new Intent(getActivity(), FullMapActivity.class);
        if (loc != null) {
            i.putExtra(FullMapActivity.EXTRA_LAT, loc.getLatitude());
            i.putExtra(FullMapActivity.EXTRA_LNG, loc.getLongitude());
        }
        i.putExtra(FullMapActivity.EXTRA_RADIUS, radiusM);
        startActivity(i);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        refreshLocation();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mapView != null) mapView.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (boxAnim != null) boxAnim.cancel();
        if (mapView != null) {
            mapView.onDestroy();
            mapView = null;
            amap = null;
        }
    }

    private void loadPrefs() {
        android.content.SharedPreferences p =
                requireContext().getSharedPreferences("explore_prefs", android.content.Context.MODE_PRIVATE);
        int preset = p.getInt("preset_index", 1);
        radiusM = p.getInt("radius_m", 1000);
        radiusMinM = radiusM / 2;
        presetIndex = preset;
        themeIndex = p.getInt("theme_index", 0);
        if (preset < radiusGroup.getChildCount()) radiusGroup.check(radiusGroup.getChildAt(preset).getId());
        customRadiusLayout.setVisibility(preset == radiusGroup.getChildCount() - 1 ? View.VISIBLE : View.GONE);
        if (preset == radiusGroup.getChildCount() - 1 && customRadiusInput.getText() == null)
            customRadiusInput.setText(String.valueOf(radiusM));
    }

    private void savePrefs() {
        int preset = 0;
        for (int i = 0; i < radiusGroup.getChildCount(); i++) {
            if (radiusGroup.getChildAt(i).getId() == radiusGroup.getCheckedChipId()) { preset = i; break; }
        }
        requireContext().getSharedPreferences("explore_prefs", android.content.Context.MODE_PRIVATE)
                .edit()
                .putInt("preset_index", preset)
                .putInt("radius_m", radiusM)
                .putInt("theme_index", themeIndex)
                .apply();
    }

    private void setupRadiusChips() {
        radiusGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int preset = 0;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == group.getCheckedChipId()) { preset = i; break; }
            }
            boolean custom = preset == group.getChildCount() - 1;
            presetIndex = preset;
            customRadiusLayout.setVisibility(custom ? View.VISIBLE : View.GONE);
            if (custom) {
                resolveRadius();
            } else {
                radiusMinM = PRESET_BANDS[preset][0];
                radiusM = PRESET_BANDS[preset][1];
                engine.invalidate();
                savePrefs();
            }
        });
        customRadiusInput.setOnFocusChangeListener((x, has) -> { if (!has) resolveRadius(); });
        customRadiusInput.setOnClickListener(x -> {  });
        customRadiusInput.setOnEditorActionListener((tv, actionId, event) -> {
            resolveRadius();
            return false;
        });
    }

    private void resolveRadius() {
        String text = String.valueOf(customRadiusInput.getText());
        if (text.trim().isEmpty()) {
            radiusMinM = radiusM / 2;
            return;
        }
        try {
            int v = Integer.parseInt(text);
            if (v < 500 || v > 5000) throw new NumberFormatException();
            radiusM = v;
            radiusMinM = v / 2;
            engine.invalidate();
            savePrefs();
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "半径需在 500～5000 米之间", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupTypeDropdown() {
        String[] labels = new String[DrawEngine.THEMES.length];
        for (int i = 0; i < labels.length; i++) labels[i] = DrawEngine.THEMES[i].label;
        poiTypeInput.setSimpleItems(labels);
        poiTypeInput.setText(labels[themeIndex], false);
        poiTypeInput.setOnItemClickListener((parent, view, pos, id) -> {
            themeIndex = pos;
            engine.invalidate();
            savePrefs();
        });
    }

    private String lastRegeoKey = "";

    private void refreshLocation() {
        if (!Locator.hasPermission(requireContext())) {
            locationText.setText("位置获取失败：未授予定位权限");
            return;
        }
        Location loc = Locator.lastKnown(requireContext());
        if (loc == null) {
            locationText.setText("暂时拿不到位置，请点击右上角刷新或到空旷处");
        } else {
            showLocation(loc);
        }
    }

    private void showLocation(Location loc) {
        String coords = String.format("当前位置：%.3f, %.3f", loc.getLatitude(), loc.getLongitude());
        locationText.setText(coords);
        resolveAddress(loc);
    }

    private void doFreshLocation() {
        if (!Locator.hasPermission(requireContext())) {
            refreshLocation();
            return;
        }
        refreshBtn.setEnabled(false);
        locationText.setText("正在定位…");

        if (AmapLocator.isAvailable()) {
            AmapLocator.locateOnce(requireContext(), (loc, address, error) -> {
                if (loc == null) {

                    systemFreshLocation();
                } else {
                    refreshBtn.setEnabled(true);
                    lastRegeoKey = String.format("%.3f,%.3f", loc.getLatitude(), loc.getLongitude());
                    String addr = address == null || address.isEmpty()
                            ? String.format("%.3f, %.3f", loc.getLatitude(), loc.getLongitude())
                            : address;

                    if (loc.getAccuracy() > 150) {
                        addr += String.format("（精度约 %d 米，建议到空旷处刷新）", (int) loc.getAccuracy());
                    }
                    locationText.setText("当前位置：" + addr);
                }
            });
        } else {
            systemFreshLocation();
        }
    }

    private void systemFreshLocation() {
        Locator.freshLocation(requireContext(), 8000, loc -> {
            refreshBtn.setEnabled(true);
            if (loc == null) {
                locationText.setText("暂时拿不到位置，请到空旷处或稍后重试");
            } else {
                showLocation(loc);
            }
        });
    }

    private void resolveAddress(Location loc) {
        String key = String.format("%.3f,%.3f", loc.getLatitude(), loc.getLongitude());
        if (key.equals(lastRegeoKey)) return;
        lastRegeoKey = key;

        AmapApi.get().regeo(AmapApi.key(), loc.getLongitude() + "," + loc.getLatitude())
                .enqueue(new retrofit2.Callback<RegeoResponse>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<RegeoResponse> call,
                                           @NonNull retrofit2.Response<RegeoResponse> resp) {
                        if (!isAdded() || !String.format("%.3f,%.3f",
                                loc.getLatitude(), loc.getLongitude()).equals(lastRegeoKey)) return;
                        RegeoResponse body = resp.body();
                        String addr = body != null && body.regeocode != null
                                ? body.regeocode.formatted_address : null;
                        if (addr != null && !addr.trim().isEmpty()
                                && (body.info == null || !body.info.contains("INVALID"))) {
                            locationText.setText("当前位置：" + addr);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<RegeoResponse> call,
                                          @NonNull Throwable t) {

                    }
                });
    }

    private void startDraw(boolean useTempBiggerRadius) {

        if (customRadiusLayout.getVisibility() == View.VISIBLE) {
            resolveRadius();
            customRadiusInput.clearFocus();
        }

        Location loc = AmapLocator.lastFix();
        if (loc == null) loc = Locator.lastKnown(requireContext());
        if (loc == null) {
            Toast.makeText(getContext(), "还没拿到定位，请稍后重试", Toast.LENGTH_SHORT).show();
            refreshLocation();
            return;
        }
        int minR = radiusMinM, maxR = radiusM;
        if (useTempBiggerRadius) {
            minR = Math.min(minR * 2, 5000);
            maxR = Math.min(maxR * 2, 5000);
        }

        final int minRadius = minR;
        final int maxRadius = maxR;
        final Location center = loc;
        final DrawEngine.Theme theme = DrawEngine.THEMES[themeIndex];

        drawBtn.setEnabled(false);
        showDrawAnimation();

        final long startAt = System.currentTimeMillis();
        exec.execute(() -> {
            Poi result = null;
            IOException error = null;
            boolean noResult = false;
            try {
                result = engine.draw(center, minRadius, maxRadius, theme, true);
            } catch (DrawEngine.NoResultException e) {
                noResult = true;
            } catch (IOException e) {
                error = e;
            }
            final Poi fResult = result;
            final IOException fError = error;
            final boolean fNoResult = noResult;

            ui.postDelayed(() -> {
                hideDrawAnimation();
                drawBtn.setEnabled(true);
                if (fResult != null) {
                    String note = engine.fallbackNote();
                    if (note != null)
                        Toast.makeText(getContext(), note, Toast.LENGTH_LONG).show();
                    openResult(fResult, center);
                }
                else if (fNoResult) onNoResult(maxRadius);
                else if (fError != null)
                    Toast.makeText(getContext(), "网络出错了：" + fError.getMessage(), Toast.LENGTH_SHORT).show();
            }, Math.max(0, DRAW_ANIM_MS - (System.currentTimeMillis() - startAt)));
        });
    }

    private void showDrawAnimation() {
        drawOverlay.setVisibility(View.VISIBLE);
        boxAnim = ObjectAnimator.ofFloat(boxView, "scaleX", 1f, 1.35f, 0.9f, 1.25f, 1f);
        boxAnim.setDuration(DRAW_ANIM_MS);
        boxAnim.setRepeatCount(0);
        ObjectAnimator sy = ObjectAnimator.ofFloat(boxView, "scaleY", 1f, 1.35f, 0.9f, 1.25f, 1f);
        sy.setDuration(DRAW_ANIM_MS);
        boxAnim.start();
        sy.start();
        drawText.setText("正在抽取…");
    }

    private void hideDrawAnimation() {
        if (boxAnim != null) boxAnim.cancel();
        drawOverlay.setVisibility(View.GONE);
    }

    private void openResult(Poi poi, Location from) {
        long journeyId = engine.saveJourney(poi, from, radiusM);
        Intent i = new Intent(getActivity(), ResultActivity.class);
        i.putExtra(ResultActivity.EXTRA_POI, poi);
        i.putExtra(ResultActivity.EXTRA_JOURNEY_ID, journeyId);
        i.putExtra(ResultActivity.EXTRA_FROM_LNG, from.getLongitude());
        i.putExtra(ResultActivity.EXTRA_FROM_LAT, from.getLatitude());
        startActivity(i);
    }

    private void onNoResult(int triedRadius) {
        if (triedRadius >= 5000) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("附近没有符合的地点")
                    .setMessage("10km 内已搜索不到符合条件的地点，换个 POI 类型或换个地方再试试。")
                    .setPositiveButton("知道了", null)
                    .show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("附近没有符合的地点")
                .setMessage("要临时扩大范围重试吗？（不会改变你的探索范围设置）\n\n"
                        + engine.refillStats())
                .setPositiveButton("扩大范围", (d, w) -> startDraw(true))
                .setNegativeButton("算了", null)
                .show();
    }

    private void requestLocationIfNeeded() {
        if (Locator.hasPermission(requireContext())) return;
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOC);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_LOC) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            enableBlueDot();
            refreshLocation();
        } else if (!ActivityCompat.shouldShowRequestPermissionRationale(
                requireActivity(), Manifest.permission.ACCESS_FINE_LOCATION)) {

            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("需要定位权限")
                    .setMessage("没有定位权限就无法确定探索圆心。请前往系统设置开启。")
                    .setPositiveButton("去设置", (d, w) -> {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", requireContext().getPackageName(), null));
                        startActivity(i);
                    })
                    .setNegativeButton("取消", null)
                    .show();
        } else {

            locationText.setText("位置获取失败：未授予定位权限");
            Toast.makeText(getContext(), "仅大致位置也可以用，但 POI 搜索和到达判断可能不准", Toast.LENGTH_LONG).show();
        }
    }
}
