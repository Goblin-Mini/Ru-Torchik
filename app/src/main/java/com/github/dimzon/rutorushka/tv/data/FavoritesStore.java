package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import java.util.List;
import java.util.Set;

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
            long torrentId = item.getTorrentId();
            return repository.toggle(TorrentStoreRepository.FAVORITES, torrentId, item);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public boolean contains(long torrentId) {
        return repository.contains(TorrentStoreRepository.FAVORITES, torrentId);
    }

    public Set<Long> containsAny(List<Long> torrentIds) {
        return repository.containsAny(TorrentStoreRepository.FAVORITES, torrentIds);
    }

    public boolean contains(TorrentItem item) {
        if (item == null) {
            return false;
        }
        try {
            return contains(item.getTorrentId());
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
