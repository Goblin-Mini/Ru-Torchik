package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Favorites are stored in display order, with newly added items first. */
public class FavoritesStore extends HomeTorrentItemsStore {
    private static final String PREFS_NAME = "favorites";

    public FavoritesStore(Context context) {
        super(context, PREFS_NAME);
    }

    FavoritesStore(SharedPreferences preferences) {
        super(preferences, KEY_ITEMS);
    }

    public synchronized boolean toggle(TorrentItem item) {
        Objects.requireNonNull(item, "item");
        if (!hasUrl(item)) {
            return false;
        }
        List<TorrentItem> current = new ArrayList<TorrentItem>(items());
        boolean removed = false;
        for (int index = current.size() - 1; index >= 0; index--) {
            if (current.get(index).getDetailUrl().equals(item.getDetailUrl())) {
                current.remove(index);
                removed = true;
            }
        }
        if (!removed) {
            current.add(0, item);
        }
        save(current);
        return !removed;
    }

    public synchronized Set<String> urls() {
        Set<String> urls = new LinkedHashSet<String>();
        for (TorrentItem item : items()) {
            urls.add(item.getDetailUrl());
        }
        return urls;
    }
}
