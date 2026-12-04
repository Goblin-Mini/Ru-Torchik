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
            long torrentId = item.getTorrentId();
            repository.add(TorrentStoreRepository.WATCH_HISTORY, torrentId, item, MAX_ITEMS);
        } catch (IllegalArgumentException ignored) {
            // Invalid entries are not persisted.
        }
    }

    public boolean remove(long torrentId) {
        if (torrentId <= 0) {
            return false;
        }
        return repository.remove(TorrentStoreRepository.WATCH_HISTORY, torrentId);
    }

    public boolean clear() {
        return repository.clear(TorrentStoreRepository.WATCH_HISTORY);
    }
}
