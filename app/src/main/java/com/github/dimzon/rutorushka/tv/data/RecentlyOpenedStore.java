package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

/** Bounded SQLite-backed list of recently opened torrent pages. */
public class RecentlyOpenedStore extends HomeTorrentItemsStore {
    public static final int MAX_ITEMS = 1000;

    public RecentlyOpenedStore(Context context) {
        this(TorrentStoreRepository.getInstance(context));
    }

    RecentlyOpenedStore(TorrentStoreRepository repository) {
        super(repository, TorrentStoreRepository.RECENTLY_OPENED);
    }

    public void add(TorrentItem item) {
        if (item == null) {
            return;
        }
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
            repository.add(TorrentStoreRepository.RECENTLY_OPENED, torrentId, item, MAX_ITEMS);
        } catch (IllegalArgumentException ignored) {
            // Invalid entries are not persisted.
        }
    }
}
