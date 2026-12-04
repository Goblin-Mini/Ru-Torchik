package com.github.dimzon.rutorushka.tv.web;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;

/** Persistent toggle and access token for the local web remote. */
public final class WebRemoteSettings {
    private static final String PREFS_NAME = "web_remote";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TOKEN = "token";
    private static final SecureRandom RANDOM = new SecureRandom();

    private WebRemoteSettings() {
    }

    public static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public static String getToken(Context context) {
        SharedPreferences preferences = preferences(context);
        String token = preferences.getString(KEY_TOKEN, "");
        if (token.isEmpty()) {
            token = generateToken();
            preferences.edit().putString(KEY_TOKEN, token).apply();
        }
        return token;
    }

    public static String regenerateToken(Context context) {
        String token = generateToken();
        preferences(context).edit().putString(KEY_TOKEN, token).apply();
        return token;
    }

    static String generateToken() {
        final char[] alphabet =
                "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
                        .toCharArray();
        byte[] bytes = new byte[16];
        RANDOM.nextBytes(bytes);
        StringBuilder token = new StringBuilder(22);
        for (int offset = 0; offset < bytes.length; offset += 3) {
            int value = (bytes[offset] & 0xFF) << 16;
            if (offset + 1 < bytes.length) {
                value |= (bytes[offset + 1] & 0xFF) << 8;
            }
            if (offset + 2 < bytes.length) {
                value |= bytes[offset + 2] & 0xFF;
            }
            token.append(alphabet[(value >>> 18) & 63]);
            token.append(alphabet[(value >>> 12) & 63]);
            if (offset + 1 < bytes.length) {
                token.append(alphabet[(value >>> 6) & 63]);
            }
            if (offset + 2 < bytes.length) {
                token.append(alphabet[value & 63]);
            }
        }
        return token.toString();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME,
                Context.MODE_PRIVATE);
    }
}
