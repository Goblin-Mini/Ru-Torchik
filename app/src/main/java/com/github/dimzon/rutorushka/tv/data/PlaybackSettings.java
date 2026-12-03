package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Playback preference: whether magnet links should be sent to TorrServe first. */
public final class PlaybackSettings {
    private static final String PREFERENCES_NAME = "playback_settings";
    private static final String KEY_PREFER_TORRSERVE = "prefer_torrserve";

    private PlaybackSettings() {
    }

    public static boolean preferTorrServe(Context context) {
        return preferences(context).getBoolean(KEY_PREFER_TORRSERVE, true);
    }

    public static void setPreferTorrServe(Context context, boolean value) {
        preferences(context).edit().putBoolean(KEY_PREFER_TORRSERVE, value).apply();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(
                PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
