package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import java.util.List;

/** SQLite-backed ordered torrent collection. */
public class HomeTorrentItemsStore {
    protected final TorrentStoreRepository repository;
    private final int collection;

    public HomeTorrentItemsStore(Context context, int collection) {
        this(TorrentStoreRepository.getInstance(context), collection);
    }

    HomeTorrentItemsStore(TorrentStoreRepository repository, int collection) {
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.repository = repository;
        this.collection = collection;
    }

    public List<TorrentItem> items() {
        return repository.items(collection);
    }

    public List<TorrentItem> items(int limit) {
        return repository.items(collection, limit);
    }

    public boolean hasAny() {
        return repository.hasAny(collection);
    }

    public void replace(List<TorrentItem> items) {
        repository.replace(collection, items, 0);
    }

    public void updateIfPresent(TorrentItem item) {
        if (item == null) {
            return;
        }
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
            repository.updateIfPresent(collection, torrentId, item);
        } catch (IllegalArgumentException exception) {
            // Invalid UI entries have no persisted identity to update.
        }
    }
}
