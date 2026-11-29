package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;
import java.util.Objects;

/** Uncapped storage for a named Android TV home feed. */
public class HomeFeedStore extends HomeTorrentItemsStore {
    public HomeFeedStore(Context context) {
        super(context, "home_feeds");
    }

    public HomeFeedStore(Context context, String name) {
        super(context, "home_feed_" + Objects.requireNonNull(name, "name"));
    }

    HomeFeedStore(SharedPreferences preferences) {
        super(preferences, KEY_ITEMS);
    }

    @Override
    public synchronized List<TorrentItem> items(String rowKey) {
        return super.items(rowKey);
    }

    @Override
    public synchronized void replace(String rowKey, List<TorrentItem> items) {
        super.replace(rowKey, items);
    }

    @Override
    public synchronized void updateIfPresent(String rowKey, TorrentItem item) {
        super.updateIfPresent(rowKey, item);
    }
}
