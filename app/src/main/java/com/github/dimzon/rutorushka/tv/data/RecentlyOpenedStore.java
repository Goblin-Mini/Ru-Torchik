package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Bounded list of recently opened torrent detail pages. */
public class RecentlyOpenedStore extends HomeTorrentItemsStore {
    public static final int MAX_ITEMS = 50;
    private static final String PREFS_NAME = "recently_opened";

    public RecentlyOpenedStore(Context context) {
        super(context, PREFS_NAME);
    }

    RecentlyOpenedStore(SharedPreferences preferences) {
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

    @Override
    public synchronized void replace(List<TorrentItem> items) {
        Objects.requireNonNull(items, "items");
        save(capped(items, MAX_ITEMS));
    }
}
