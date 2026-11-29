package com.github.dimzon.rutorushka.tv.data;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Minimal in-memory SharedPreferences implementation for local JVM tests. */
final class InMemorySharedPreferences implements SharedPreferences {
    private final Map<String, Object> values = new HashMap<String, Object>();

    @Override
    public Map<String, ?> getAll() {
        return Collections.unmodifiableMap(new HashMap<String, Object>(values));
    }

    @Override
    public String getString(String key, String defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : (String) value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<String> getStringSet(String key, Set<String> defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : new HashSet<String>((Set<String>) value);
    }

    @Override
    public int getInt(String key, int defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : (Integer) value;
    }

    @Override
    public long getLong(String key, long defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : (Long) value;
    }

    @Override
    public float getFloat(String key, float defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : (Float) value;
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        Object value = values.get(key);
        return value == null ? defaultValue : (Boolean) value;
    }

    @Override
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    @Override
    public Editor edit() {
        return new MemoryEditor();
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(
            OnSharedPreferenceChangeListener listener) {
        // Not needed by store unit tests.
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(
            OnSharedPreferenceChangeListener listener) {
        // Not needed by store unit tests.
    }

    private final class MemoryEditor implements Editor {
        private final Map<String, Object> pending = new HashMap<String, Object>();
        private final Set<String> removals = new HashSet<String>();
        private boolean clearRequested;

        @Override
        public Editor putString(String key, String value) {
            return put(key, value);
        }

        @Override
        public Editor putStringSet(String key, Set<String> value) {
            return put(key, value == null ? null : new HashSet<String>(value));
        }

        @Override
        public Editor putInt(String key, int value) {
            return put(key, value);
        }

        @Override
        public Editor putLong(String key, long value) {
            return put(key, value);
        }

        @Override
        public Editor putFloat(String key, float value) {
            return put(key, value);
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            return put(key, value);
        }

        @Override
        public Editor remove(String key) {
            removals.add(key);
            pending.remove(key);
            return this;
        }

        @Override
        public Editor clear() {
            clearRequested = true;
            pending.clear();
            removals.clear();
            return this;
        }

        @Override
        public boolean commit() {
            apply();
            return true;
        }

        @Override
        public void apply() {
            if (clearRequested) {
                values.clear();
            }
            for (String key : removals) {
                values.remove(key);
            }
            for (Map.Entry<String, Object> entry : pending.entrySet()) {
                if (entry.getValue() == null) {
                    values.remove(entry.getKey());
                } else {
                    values.put(entry.getKey(), entry.getValue());
                }
            }
        }

        private Editor put(String key, Object value) {
            removals.remove(key);
            pending.put(key, value);
            return this;
        }
    }
}
