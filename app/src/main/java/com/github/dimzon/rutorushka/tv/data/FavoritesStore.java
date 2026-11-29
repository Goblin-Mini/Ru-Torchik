package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

/** SQLite-backed favorites, ordered from most recently added to oldest. */
public class FavoritesStore extends HomeTorrentItemsStore {
    public FavoritesStore(Context context) {
        this(TorrentStoreRepository.getInstance(context));
    }

    FavoritesStore(TorrentStoreRepository repository) {
        super(repository, TorrentStoreRepository.FAVORITES);
    }

    public boolean toggle(TorrentItem item) {
        if (item == null) {
            return false;
        }
        try {
            long torrentId = TorrentJsonCodec.extractTorrentId(item.getDetailUrl());
            return repository.toggle(TorrentStoreRepository.FAVORITES, torrentId, item);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean contains(long torrentId) {
        return repository.contains(TorrentStoreRepository.FAVORITES, torrentId);
    }

    public boolean contains(TorrentItem item) {
        if (item == null) {
            return false;
        }
        try {
            return contains(TorrentJsonCodec.extractTorrentId(item.getDetailUrl()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
