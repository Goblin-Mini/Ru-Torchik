package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Enriches an already-loaded torrent list with the favorite flag in one batched query. */
public final class FavoriteEnricher {
    private final FavoritesStore favorites;

    public FavoriteEnricher(Context context) {
        this(new FavoritesStore(context));
    }

    FavoriteEnricher(FavoritesStore favorites) {
        this.favorites = favorites;
    }

    public List<TorrentItem> enrich(List<TorrentItem> items, boolean allFavorite) {
        if (items == null || items.isEmpty()) {
            return items == null ? Collections.<TorrentItem>emptyList() : items;
        }
        if (allFavorite) {
            for (TorrentItem item : items) {
                if (item != null) {
                    item.setFavorite(true);
                }
            }
            return items;
        }
        List<Long> ids = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (TorrentItem item : items) {
            if (item != null && item.getTorrentId() > 0 && seen.add(item.getTorrentId())) {
                ids.add(item.getTorrentId());
            }
        }
        Set<Long> favoriteIds = ids.isEmpty()
                ? Collections.<Long>emptySet() : favorites.containsAny(ids);
        for (TorrentItem item : items) {
            if (item != null) {
                item.setFavorite(favoriteIds.contains(item.getTorrentId()));
            }
        }
        return items;
    }
}
