package com.example.go.ui;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.example.go.R;
import com.example.go.logic.ThemePrefs;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final String KEY_TAB = "current_tab";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemePrefs.apply(this);
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        android.view.View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(R.layout.activity_main);

        BottomNavigationView nav = findViewById(R.id.bottom_nav);

        if (getIntent().getBooleanExtra("mock", false)
                && getIntent().hasExtra("mock_lat") && getIntent().hasExtra("mock_lng")) {
            try {
                com.example.go.logic.Locator.setMockLocation(this,
                        Double.parseDouble(getIntent().getStringExtra("mock_lat")),
                        Double.parseDouble(getIntent().getStringExtra("mock_lng")));
            } catch (NumberFormatException ignored) {
            }
        }
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) { show(HomeFragment.class, "home"); return true; }
            if (id == R.id.nav_history) { show(HistoryFragment.class, "history"); return true; }
            if (id == R.id.nav_settings) { show(SettingsFragment.class, "settings"); return true; }
            return false;
        });

        if (savedInstanceState != null) {
            int restored = savedInstanceState.getInt(KEY_TAB, R.id.nav_home);
            nav.setSelectedItemId(restored);
        } else {
            nav.setSelectedItemId(R.id.nav_home);
        }
    }

    private String currentTag = null;

    private void show(@SuppressWarnings("ClassEscapesDefinedScope") Class<? extends Fragment> cls, String tag) {
        if (tag.equals(currentTag)) return;

        FragmentManager fm = getSupportFragmentManager();
        androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction();
        Fragment target = fm.findFragmentByTag(tag);
        if (target == null) {
            try {
                target = cls.newInstance();
            } catch (Exception e) {
                return;
            }
            tx.add(R.id.fragment_container, target, tag);
        } else {
            tx.show(target);
        }

        for (Fragment f : fm.getFragments()) {
            if (f != target && f.isAdded() && !f.isHidden()) tx.hide(f);
        }
        tx.commit();
        currentTag = tag;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, findViewById(R.id.bottom_nav) instanceof BottomNavigationView
                ? ((BottomNavigationView) findViewById(R.id.bottom_nav)).getSelectedItemId() : R.id.nav_home);
    }
}
