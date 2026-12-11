package com.example.go.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.go.R;
import com.example.go.logic.NavLauncher;
import com.example.go.logic.ThemePrefs;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textview.MaterialTextView;
import java.util.List;

public class SettingsFragment extends Fragment {

    private static final String PREF_NAV = "nav_prefs";
    private static final String KEY_DEFAULT_PKG = "default_nav_pkg";

    private MaterialTextView navAppValue;
    private List<NavLauncher.NavApp> navApps;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(v, (iv, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, 0);
            return insets;
        });

        RadioGroup group = v.findViewById(R.id.theme_group);
        RadioButton sys = v.findViewById(R.id.theme_system);
        RadioButton light = v.findViewById(R.id.theme_light);
        RadioButton dark = v.findViewById(R.id.theme_dark);
        int mode = ThemePrefs.mode(requireContext());
        (mode == ThemePrefs.LIGHT ? light : mode == ThemePrefs.DARK ? dark : sys).setChecked(true);
        group.setOnCheckedChangeListener((g, checkedId) -> {
            int m = checkedId == R.id.theme_light ? ThemePrefs.LIGHT
                    : checkedId == R.id.theme_dark ? ThemePrefs.DARK
                    : ThemePrefs.FOLLOW_SYSTEM;
            ThemePrefs.set(requireContext(), m);

        });

        navAppValue = v.findViewById(R.id.nav_app_value);
        v.findViewById(R.id.nav_app_row).setOnClickListener(x -> showNavPicker());
        refreshNavValue();
    }

    private void refreshNavValue() {
        String def = defaultPkg();
        navApps = NavLauncher.detect(requireContext());
        if (def == null) {
            navAppValue.setText(navApps.isEmpty() ? "未检测到地图应用" : "未设置");
        } else {
            String label = def;
            for (NavLauncher.NavApp app : navApps) {
                if (app.packageName.equals(def)) { label = app.label; break; }
            }
            navAppValue.setText(label);
        }
    }

    private void showNavPicker() {
        if (navApps == null || navApps.isEmpty()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("没有可用地图")
                    .setMessage("手机上没检测到支持导航的地图应用。")
                    .setPositiveButton("知道了", null)
                    .show();
            return;
        }
        String[] labels = new String[navApps.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = navApps.get(i).label;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("选择默认导航应用")
                .setItems(labels, (d, which) -> {
                    requireContext().getSharedPreferences(PREF_NAV, Context.MODE_PRIVATE)
                            .edit().putString(KEY_DEFAULT_PKG, navApps.get(which).packageName).apply();
                    refreshNavValue();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String defaultPkg() {
        return requireContext().getSharedPreferences(PREF_NAV, Context.MODE_PRIVATE)
                .getString(KEY_DEFAULT_PKG, null);
    }
}
