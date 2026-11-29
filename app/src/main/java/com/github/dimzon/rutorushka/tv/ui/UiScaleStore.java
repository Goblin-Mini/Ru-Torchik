package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.SharedPreferences;

public final class UiScaleStore {
    public static final UiScaleStore INSTANCE = new UiScaleStore();

    private static final String PREFS_UI = "main_ui";
    private static final String PREF_UI_SCALE = "ui_scale";

    private UiScaleStore() {
    }

    public UiScale load(Context context) {
        String stored = context.getApplicationContext()
                .getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
                .getString(PREF_UI_SCALE, null);
        if (stored != null) {
            for (UiScale scale : UiScale.values()) {
                if (scale.name().equals(stored)) {
                    return scale;
                }
            }
        }
        return UiScale.LEVEL_1;
    }

    public void save(Context context, UiScale scale) {
        context.getApplicationContext()
                .getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_UI_SCALE, scale.name())
                .apply();
    }
}
