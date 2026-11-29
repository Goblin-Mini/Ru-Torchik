package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** SharedPreferences-backed JSON storage for torrent items. */
public class HomeTorrentItemsStore {
    public static final String KEY_ITEMS = "items";

    protected final SharedPreferences preferences;
    private final String key;
    private final Gson gson = new Gson();

    public HomeTorrentItemsStore(Context context, String preferencesName) {
        this(context, preferencesName, KEY_ITEMS);
    }

    public HomeTorrentItemsStore(Context context, String preferencesName, String key) {
        this(requirePreferences(context, preferencesName), key);
    }

    HomeTorrentItemsStore(SharedPreferences preferences, String key) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.key = Objects.requireNonNull(key, "key");
    }

    public synchronized List<TorrentItem> items() {
        return items(key);
    }

    public synchronized List<TorrentItem> items(String rowKey) {
        Objects.requireNonNull(rowKey, "rowKey");
        String json = preferences.getString(rowKey, null);
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<TorrentItem>();
        }
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonArray()) {
                return new ArrayList<TorrentItem>();
            }
            List<TorrentItem> items = new ArrayList<TorrentItem>();
            for (JsonElement element : root.getAsJsonArray()) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject object = element.getAsJsonObject();
                try {
                    TorrentItem item = gson.fromJson(object, TorrentItem.class);
                    if (item != null) {
                        item.normalizeNulls();
                    }
                    if (item != null && hasUrl(item)) {
                        item.setDetailUrl(item.getDetailUrl().trim());
                        items.add(item);
                    }
                } catch (RuntimeException ignored) {
                    // A malformed entry must not hide the remaining valid entries.
                }
            }
            return items;
        } catch (RuntimeException exception) {
            return new ArrayList<TorrentItem>();
        }
    }

    public synchronized void replace(List<TorrentItem> items) {
        save(items);
    }

    public synchronized void replace(String rowKey, List<TorrentItem> items) {
        save(rowKey, items);
    }

    public synchronized void updateIfPresent(TorrentItem item) {
        updateIfPresent(key, item);
    }

    public synchronized void updateIfPresent(String rowKey, TorrentItem item) {
        Objects.requireNonNull(rowKey, "rowKey");
        Objects.requireNonNull(item, "item");
        if (!hasUrl(item)) {
            return;
        }
        List<TorrentItem> current = items(rowKey);
        boolean changed = false;
        for (int index = 0; index < current.size(); index++) {
            if (current.get(index).getDetailUrl().equals(item.getDetailUrl())) {
                current.set(index, item);
                changed = true;
            }
        }
        if (changed) {
            save(rowKey, current);
        }
    }

    protected synchronized void save(List<TorrentItem> items) {
        save(key, items);
    }

    protected synchronized void save(String rowKey, List<TorrentItem> items) {
        Objects.requireNonNull(rowKey, "rowKey");
        Objects.requireNonNull(items, "items");
        List<TorrentItem> validItems = new ArrayList<TorrentItem>();
        for (TorrentItem item : items) {
            if (item != null && hasUrl(item)) {
                validItems.add(item);
            }
        }
        preferences.edit().putString(rowKey, gson.toJson(validItems)).apply();
    }

    protected static <T> List<T> capped(List<T> items, int maxItems) {
        return new ArrayList<T>(items.subList(0, Math.min(items.size(), maxItems)));
    }

    protected static boolean hasUrl(TorrentItem item) {
        return item != null && item.getDetailUrl() != null
                && !item.getDetailUrl().trim().isEmpty();
    }

    private static SharedPreferences requirePreferences(Context context,
                                                         String preferencesName) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(preferencesName, "preferencesName");
        return context.getApplicationContext().getSharedPreferences(preferencesName, 0);
    }
}
