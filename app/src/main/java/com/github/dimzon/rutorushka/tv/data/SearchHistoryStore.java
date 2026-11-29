package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import java.util.List;

/** SQLite-backed search query history. */
public final class SearchHistoryStore {
    public static final int MAX_ITEMS = TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS;

    private final TorrentStoreRepository repository;

    public SearchHistoryStore(Context context) {
        this(TorrentStoreRepository.getInstance(context));
    }

    SearchHistoryStore(TorrentStoreRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException("repository is required");
        }
        this.repository = repository;
    }

    public List<String> items() {
        return repository.searchHistory(MAX_ITEMS);
    }

    public void add(String query) {
        repository.recordSearch(query);
    }
}
