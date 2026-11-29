package com.github.dimzon.rutorushka.tv.ui;

import androidx.annotation.Nullable;

import com.github.dimzon.rutorushka.tv.R;

public enum RutorSection {
    SEARCH(R.string.category_search, null, true, false, false, false),
    FAVORITES(R.string.category_favorites, null, false, true, false, false),
    KINO(R.string.category_kino, 1, false, false, false, false),
    NASHE_KINO(R.string.category_nashe_kino, 5, false, false, false, true),
    SERIALI(R.string.category_seriali, 4, false, false, false, false),
    NASHI_SERIALI(R.string.category_nashi_seriali, 16, false, false, false, false),
    TV(R.string.category_tv, 6, false, false, false, true),
    SPORT(R.string.category_sport, 13, false, false, false, true),
    CARTOONS(R.string.category_cartoons, 7, false, false, false, true),
    HISTORY(R.string.category_watch_history, null, false, false, true, false),
    SETTINGS(R.string.settings_button, null, false, false, false, false);

    private final int labelRes;
    private final Integer categoryId;
    private final boolean search;
    private final boolean favorites;
    private final boolean history;
    private final boolean freePlayback;

    RutorSection(int labelRes, Integer categoryId, boolean search,
                 boolean favorites, boolean history, boolean freePlayback) {
        this.labelRes = labelRes;
        this.categoryId = categoryId;
        this.search = search;
        this.favorites = favorites;
        this.history = history;
        this.freePlayback = freePlayback;
    }

    public int getLabelRes() {
        return labelRes;
    }

    @Nullable
    public Integer getCategoryId() {
        return categoryId;
    }

    public boolean isSearch() {
        return search;
    }

    public boolean isFavorites() {
        return favorites;
    }

    public boolean isHistory() {
        return history;
    }

    public boolean getFreePlayback() {
        return freePlayback;
    }

    public boolean isFreeContent() {
        return freePlayback;
    }

    public static RutorSection fromString(@Nullable String value) {
        if (value != null) {
            for (RutorSection section : values()) {
                if (section.name().equals(value)) {
                    return section;
                }
            }
        }
        return KINO;
    }
}
