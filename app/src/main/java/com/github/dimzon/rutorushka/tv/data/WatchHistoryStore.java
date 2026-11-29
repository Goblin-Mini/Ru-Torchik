package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

/** Bounded SQLite-backed watch history, most recent first. */
public class WatchHistoryStore extends HomeTorrentItemsStore {
    public static final int MAX_ITEMS = 1000;

    public WatchHistoryStore(Context context) {
        this(TorrentStoreRepository.getInstance(context));
    }

    WatchHistoryStore(TorrentStoreRepository repository) {
        super(repository, TorrentStoreRepository.WATCH_HISTORY);
    }

    public void add(TorrentItem item) {
        if (item == null) {
            return;
        }
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
            repository.add(TorrentStoreRepository.WATCH_HISTORY, torrentId, item, MAX_ITEMS);
        } catch (IllegalArgumentException ignored) {
            // Invalid entries are not persisted.
        }
    }

    public boolean remove(String detailUrl) {
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(detailUrl);
            return repository.remove(TorrentStoreRepository.WATCH_HISTORY, torrentId);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean clear() {
        return repository.clear(TorrentStoreRepository.WATCH_HISTORY);
    }
}
