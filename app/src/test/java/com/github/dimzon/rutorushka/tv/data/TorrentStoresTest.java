package com.github.dimzon.rutorushka.tv.data;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TorrentStoresTest {
    private InMemorySharedPreferences preferences;

    @Before
    public void setUp() {
        preferences = new InMemorySharedPreferences();
    }

    @Test
    public void favoritesTogglePrependsRemovesAndTracksUrls() {
        FavoritesStore store = new FavoritesStore(preferences);
        TorrentItem first = item(1, "First");
        TorrentItem second = item(2, "Second");

        assertTrue(store.toggle(first));
        assertTrue(store.toggle(second));
        assertEquals(Arrays.asList(second, first), store.items());
        assertEquals(Arrays.asList("/torrent/2", "/torrent/1"),
                new ArrayList<String>(store.urls()));

        assertFalse(store.toggle(item(2, "Updated second")));
        assertEquals(Arrays.asList(first), store.items());
        assertEquals(Arrays.asList("/torrent/1"), new ArrayList<String>(store.urls()));
    }

    @Test
    public void jsonRoundTripPreservesExtendedFields() {
        FavoritesStore store = new FavoritesStore(preferences);
        TorrentItem item = new TorrentItem("Title", "2 GB", "10", "3", "/torrent/7",
                true, "poster", "original", "magnet:?xt=fixture", "kinopoisk-poster",
                "badge", "8.0");
        store.replace(Arrays.asList(item));
        assertEquals(item, store.items().get(0));
    }

    @Test
    public void readerSkipsNonObjectsMalformedEntriesAndBlankUrls() {
        preferences.edit().putString("items", "["
                + "42,null,\"text\",{},"
                + "{\"detailUrl\":\"   \"},"
                + "{\"detailUrl\":\"/torrent/2\",\"seeds\":{\"invalid\":true}},"
                + "{\"detailUrl\":\"  /torrent/3  \",\"title\":null,\"posterUrl\":null}"
                + "]").apply();
        HomeTorrentItemsStore store = new HomeTorrentItemsStore(preferences, "items");

        assertEquals(1, store.items().size());
        TorrentItem restored = store.items().get(0);
        assertEquals("/torrent/3", restored.getDetailUrl());
        assertEquals("", restored.getTitle());
        assertEquals("", restored.getSize());
        assertEquals("", restored.getSeeds());
        assertEquals("", restored.getLeechers());
        assertEquals("", restored.getPosterUrl());
        assertFalse(restored.isFreeContent());
    }

    @Test
    public void readerReturnsEmptyListForMalformedOrNonArrayJson() {
        HomeTorrentItemsStore store = new HomeTorrentItemsStore(preferences, "items");
        preferences.edit().putString("items", "not json").apply();
        assertTrue(store.items().isEmpty());
        preferences.edit().putString("items", "{\"detailUrl\":\"/torrent/1\"}").apply();
        assertTrue(store.items().isEmpty());
        preferences.edit().remove("items").apply();
        assertTrue(store.items().isEmpty());
    }

    @Test
    public void updateIfPresentReplacesAllMatchesWithoutAppending() {
        HomeFeedStore store = new HomeFeedStore(preferences);
        TorrentItem first = item(1, "First");
        TorrentItem duplicate = item(1, "Duplicate");
        TorrentItem other = item(2, "Other");
        store.replace(Arrays.asList(first, other, duplicate));

        TorrentItem updated = item(1, "Updated");
        store.updateIfPresent(updated);
        assertEquals(Arrays.asList(updated, other, updated), store.items());

        store.updateIfPresent(item(99, "Missing"));
        assertEquals(3, store.items().size());
    }

    @Test
    public void watchHistoryMovesDuplicatesToFrontCapsAndClears() {
        WatchHistoryStore store = new WatchHistoryStore(preferences);
        store.add(item(1, "One"));
        store.add(item(2, "Two"));
        store.add(item(1, "One updated"));
        assertEquals(Arrays.asList(item(1, "One updated"), item(2, "Two")), store.items());

        List<TorrentItem> many = new ArrayList<TorrentItem>();
        for (int index = 0; index < 60; index++) {
            many.add(item(index, "Item " + index));
        }
        store.replace(many);
        assertEquals(50, store.items().size());
        assertEquals("/torrent/0", store.items().get(0).getDetailUrl());
        assertEquals("/torrent/49", store.items().get(49).getDetailUrl());
        assertTrue(store.remove("/torrent/49"));
        assertFalse(store.remove("/torrent/49"));
        assertTrue(store.clear());
        assertFalse(store.clear());
        assertTrue(store.items().isEmpty());
    }

    @Test
    public void recentlyOpenedMovesDuplicatesToFrontAndCapsReplace() {
        RecentlyOpenedStore store = new RecentlyOpenedStore(preferences);
        store.add(item(1, "One"));
        store.add(item(2, "Two"));
        store.add(item(1, "One updated"));
        assertEquals(Arrays.asList(item(1, "One updated"), item(2, "Two")), store.items());

        List<TorrentItem> many = new ArrayList<TorrentItem>();
        for (int index = 0; index < 55; index++) {
            many.add(item(index, "Item " + index));
        }
        store.replace(many);
        assertEquals(50, store.items().size());
    }

    @Test
    public void homeFeedSupportsIndependentRowKeys() {
        HomeFeedStore store = new HomeFeedStore(preferences);
        TorrentItem movie = item(1, "Movie");
        TorrentItem series = item(2, "Series");
        store.replace("popular_movies", Arrays.asList(movie));
        store.replace("popular_series", Arrays.asList(series));
        assertEquals(Arrays.asList(movie), store.items("popular_movies"));
        assertEquals(Arrays.asList(series), store.items("popular_series"));

        store.updateIfPresent("popular_movies", item(1, "Updated movie"));
        assertEquals("Updated movie", store.items("popular_movies").get(0).getTitle());
        assertEquals("Series", store.items("popular_series").get(0).getTitle());
    }

    @Test
    public void homeFeedIsUncapped() {
        HomeFeedStore store = new HomeFeedStore(preferences);
        List<TorrentItem> many = new ArrayList<TorrentItem>();
        for (int index = 0; index < 75; index++) {
            many.add(item(index, "Item " + index));
        }
        store.replace(many);
        assertEquals(75, store.items().size());
    }

    @Test
    public void saveDropsNullAndBlankUrlEntries() {
        HomeTorrentItemsStore store = new HomeTorrentItemsStore(preferences, "custom_key");
        store.replace(Arrays.asList(null, new TorrentItem(), item(1, "One")));
        assertEquals(1, store.items().size());
        assertTrue(preferences.contains("custom_key"));
        assertFalse(preferences.contains("items"));
    }

    private static TorrentItem item(int id, String title) {
        return new TorrentItem(title, "1 GB", "1", "0", "/torrent/" + id,
                false, "");
    }
}
