package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import java.util.List;

/** SQLite-backed Android TV home feeds, explicitly addressed by collection. */
public class HomeFeedStore {
    public static final int MOVIES = TorrentStoreRepository.HOME_MOVIES;
    public static final int SERIES = TorrentStoreRepository.HOME_SERIES;

    private final TorrentStoreRepository repository;

    public HomeFeedStore(Context context) {
        this(TorrentStoreRepository.getInstance(context));
    }

    HomeFeedStore(TorrentStoreRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.repository = repository;
    }

    public List<TorrentItem> items(int collection) {
        return repository.items(collection);
    }

    public List<TorrentItem> items(int collection, int limit) {
        return repository.items(collection, limit);
    }

    public void replace(int collection, List<TorrentItem> items) {
        repository.replace(collection, items, 0);
    }

    public void updateIfPresent(int collection, TorrentItem item) {
        if (item == null) {
            return;
        }
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
            repository.updateIfPresent(collection, torrentId, item);
        } catch (IllegalArgumentException ignored) {
            // Invalid UI entries have no persisted identity to update.
        }
    }
}
