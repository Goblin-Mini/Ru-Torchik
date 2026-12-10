package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.github.dimzon.rutorushka.tv.R;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Process-wide observable appearance preferences, initialized before the first UI is created. */
public final class AppearanceState {
    public static final AppearanceState INSTANCE = new AppearanceState();

    private static final String PREFS_UI = "main_ui";
    private static final String PREF_UI_SCALE = "ui_scale";
    private static final String PREF_FONT_TYPE = "font_type";
    private static final String PREF_COLOR_SCHEME = "color_scheme";

    public enum FontType {
        SYSTEM(0),
        PLAY(1),
        PT_SANS_NARROW(2);

        private final int storedValue;

        FontType(int storedValue) {
            this.storedValue = storedValue;
        }

        public int getStoredValue() {
            return storedValue;
        }

        public static FontType fromStoredValue(int value) {
            for (FontType type : values()) {
                if (type.storedValue == value) {
                    return type;
                }
            }
            return SYSTEM;
        }
    }

    public enum ColorScheme {
        PEARL(R.string.color_scheme_pearl, R.style.ThemeOverlay_Rutorushka_Pearl, false),
        GOLD(R.string.color_scheme_gold, R.style.ThemeOverlay_Rutorushka_Gold, false),
        GOLD_OLED(R.string.color_scheme_gold_oled, R.style.ThemeOverlay_Rutorushka_Gold, true),
        RED(R.string.color_scheme_red, R.style.ThemeOverlay_Rutorushka_Red, false),
        RED_OLED(R.string.color_scheme_red_oled, R.style.ThemeOverlay_Rutorushka_Red, true),
        VIOLET(R.string.color_scheme_violet, R.style.ThemeOverlay_Rutorushka_Violet, false),
        VIOLET_OLED(R.string.color_scheme_violet_oled, R.style.ThemeOverlay_Rutorushka_Violet, true),
        GREEN(R.string.color_scheme_green, 0, false),
        GREEN_OLED(R.string.color_scheme_green_oled, 0, true),
        BLUE(R.string.color_scheme_blue, R.style.ThemeOverlay_Rutorushka_Blue, false),
        BLUE_OLED(R.string.color_scheme_blue_oled, R.style.ThemeOverlay_Rutorushka_Blue, true),
        AMBER(R.string.color_scheme_amber, R.style.ThemeOverlay_Rutorushka_Amber, false),
        AMBER_OLED(R.string.color_scheme_amber_oled, R.style.ThemeOverlay_Rutorushka_Amber, true);

        private final int labelRes;
        private final int accentOverlayRes;
        private final boolean oled;

        ColorScheme(int labelRes, int accentOverlayRes, boolean oled) {
            this.labelRes = labelRes;
            this.accentOverlayRes = accentOverlayRes;
            this.oled = oled;
        }

        public int getLabelRes() {
            return labelRes;
        }

        public int getAccentOverlayRes() {
            return accentOverlayRes;
        }

        public boolean isOled() {
            return oled;
        }

        public static ColorScheme fromStoredValue(String value) {
            if (value != null) {
                for (ColorScheme scheme : values()) {
                    if (scheme.name().equals(value)) {
                        return scheme;
                    }
                }
            }
            return PEARL;
        }
    }

    public interface Listener {
        void onAppearanceChanged(@NonNull UiScale scale, @NonNull FontType fontType);
    }

    private final Object lock = new Object();
    private final List<WeakReference<Listener>> listeners = new CopyOnWriteArrayList<>();

    private SharedPreferences preferences;
    private Handler mainHandler;
    private volatile UiScale scale = UiScale.DEFAULT;
    private volatile FontType fontType = FontType.SYSTEM;
    private volatile ColorScheme colorScheme = ColorScheme.PEARL;
    private volatile boolean initialized;

    private AppearanceState() {
    }

    public synchronized void initialize(@NonNull Context context) {
        if (initialized) {
            return;
        }
        Context appContext = context.getApplicationContext();
        preferences = appContext.getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE);
        mainHandler = new Handler(Looper.getMainLooper());
        scale = readScale(preferences);
        fontType = FontType.fromStoredValue(readFontType(preferences));
        colorScheme = ColorScheme.fromStoredValue(
                preferences.getString(PREF_COLOR_SCHEME, null));
        initialized = true;
    }

    @NonNull
    public UiScale getScale() {
        checkInitialized();
        return scale;
    }

    public int getScalePercent() {
        return getScale().getPercent();
    }

    @NonNull
    public FontType getFontType() {
        checkInitialized();
        return fontType;
    }

    public void setScale(int percent) {
        setScale(UiScale.fromPercent(percent));
    }

    public void setScale(@NonNull UiScale value) {
        UiScale normalized = UiScale.fromPercent(value.getPercent());
        boolean changed;
        synchronized (lock) {
            checkInitialized();
            if (scale.equals(normalized)) {
                return;
            }
            scale = normalized;
            preferences.edit().putInt(PREF_UI_SCALE, normalized.getPercent()).apply();
            changed = true;
        }
        if (changed) {
            notifyListeners();
        }
    }

    @NonNull
    public ColorScheme getColorScheme() {
        checkInitialized();
        return colorScheme;
    }

    public void setColorScheme(@NonNull ColorScheme value) {
        synchronized (lock) {
            checkInitialized();
            if (colorScheme == value) {
                return;
            }
            colorScheme = value;
            preferences.edit().putString(PREF_COLOR_SCHEME, value.name()).apply();
        }
    }

    public void setFont(@NonNull FontType value) {
        boolean changed;
        synchronized (lock) {
            checkInitialized();
            if (fontType == value) {
                return;
            }
            fontType = value;
            preferences.edit().putInt(PREF_FONT_TYPE, value.getStoredValue()).apply();
            changed = true;
        }
        if (changed) {
            notifyListeners();
        }
    }

    public void setFont(int storedValue) {
        setFont(FontType.fromStoredValue(storedValue));
    }

    public void addListener(@NonNull Listener listener) {
        synchronized (lock) {
            checkInitialized();
            for (WeakReference<Listener> reference : listeners) {
                if (reference.get() == listener) {
                    return;
                }
            }
            listeners.add(new WeakReference<>(listener));
        }
    }

    public void removeListener(@NonNull Listener listener) {
        synchronized (lock) {
            for (int index = listeners.size() - 1; index >= 0; index--) {
                Listener registered = listeners.get(index).get();
                if (registered == null || registered == listener) {
                    listeners.remove(index);
                }
            }
        }
    }

    private void notifyListeners() {
        UiScale currentScale = scale;
        FontType currentFont = fontType;
        Runnable notification = () -> {
            for (int index = listeners.size() - 1; index >= 0; index--) {
                WeakReference<Listener> reference = listeners.get(index);
                Listener listener = reference.get();
                if (listener == null) {
                    listeners.remove(index);
                } else {
                    listener.onAppearanceChanged(currentScale, currentFont);
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            notification.run();
        } else {
            mainHandler.post(notification);
        }
    }

    private void checkInitialized() {
        if (!initialized) {
            throw new IllegalStateException("AppearanceState must be initialized before UI access");
        }
    }

    private static UiScale readScale(SharedPreferences preferences) {
        int percent = -1;
        try {
            percent = preferences.getInt(PREF_UI_SCALE, -1);
        } catch (ClassCastException exception) {
            // Legacy versions stored LEVEL_1..LEVEL_4 under the same key.
        }
        if (percent >= UiScale.MIN_PERCENT && percent <= UiScale.MAX_PERCENT) {
            return UiScale.fromPercent(percent);
        }

        String legacy = null;
        try {
            legacy = preferences.getString(PREF_UI_SCALE, null);
        } catch (ClassCastException ignored) {
            // An invalid integer falls back to the default below.
        }
        if ("LEVEL_1".equals(legacy)) {
            percent = 100;
        } else if ("LEVEL_2".equals(legacy)) {
            percent = 88;
        } else if ("LEVEL_3".equals(legacy)) {
            percent = 75;
        } else if ("LEVEL_4".equals(legacy)) {
            percent = 63;
        }
        UiScale result = UiScale.fromPercent(percent < 0 ? UiScale.DEFAULT_PERCENT : percent);
        if (legacy != null) {
            preferences.edit().putInt(PREF_UI_SCALE, result.getPercent()).apply();
        }
        return result;
    }

    private static int readFontType(SharedPreferences preferences) {
        try {
            return preferences.getInt(PREF_FONT_TYPE, FontType.SYSTEM.getStoredValue());
        } catch (ClassCastException exception) {
            return FontType.SYSTEM.getStoredValue();
        }
    }
}
