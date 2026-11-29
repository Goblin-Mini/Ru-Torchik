package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Bounded watch history, ordered from most recently opened to oldest. */
public class WatchHistoryStore extends HomeTorrentItemsStore {
    public static final int MAX_ITEMS = 50;
    private static final String PREFS_NAME = "watch_history";

    public WatchHistoryStore(Context context) {
        super(context, PREFS_NAME);
    }

    WatchHistoryStore(SharedPreferences preferences) {
        super(preferences, KEY_ITEMS);
    }

    public synchronized void add(TorrentItem item) {
        Objects.requireNonNull(item, "item");
        if (!hasUrl(item)) {
            return;
        }
        List<TorrentItem> current = new ArrayList<TorrentItem>();
        for (TorrentItem existing : items()) {
            if (!existing.getDetailUrl().equals(item.getDetailUrl())) {
                current.add(existing);
            }
        }
        current.add(0, item);
        save(capped(current, MAX_ITEMS));
    }

    public synchronized boolean remove(String detailUrl) {
        Objects.requireNonNull(detailUrl, "detailUrl");
        List<TorrentItem> current = items();
        List<TorrentItem> remaining = new ArrayList<TorrentItem>();
        for (TorrentItem item : current) {
            if (!item.getDetailUrl().equals(detailUrl)) {
                remaining.add(item);
            }
        }
        if (remaining.size() == current.size()) {
            return false;
        }
        save(remaining);
        return true;
    }

    public synchronized boolean clear() {
        if (items().isEmpty()) {
            return false;
        }
        preferences.edit().remove(KEY_ITEMS).apply();
        return true;
    }

    @Override
    public synchronized void replace(List<TorrentItem> items) {
        Objects.requireNonNull(items, "items");
        save(capped(items, MAX_ITEMS));
    }
}
