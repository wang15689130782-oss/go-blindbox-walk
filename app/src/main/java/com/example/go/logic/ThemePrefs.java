package com.example.go.logic;

import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public class ThemePrefs {

    public static final int FOLLOW_SYSTEM = 0;
    public static final int LIGHT = 1;
    public static final int DARK = 2;

    private static final String PREF = "theme_prefs";
    private static final String KEY_MODE = "mode";

    public static int mode(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_MODE, FOLLOW_SYSTEM);
    }

    public static void set(Context ctx, int mode) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(KEY_MODE, mode).apply();
        applyMode(mode);
    }

    public static void apply(Context ctx) {
        applyMode(mode(ctx));
    }

    private static void applyMode(int mode) {
        AppCompatDelegate.setDefaultNightMode(
                mode == LIGHT ? AppCompatDelegate.MODE_NIGHT_NO
                        : mode == DARK ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
