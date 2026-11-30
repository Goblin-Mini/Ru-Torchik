package com.github.dimzon.rutorushka.tv.data;

import com.github.dimzon.rutorushka.tv.utils.Constants;
import com.google.gson.Gson;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class TorrentModelsTest {
    @Test
    public void defaultsAreEmptyAndDetailsRelatedListIsIndependent() {
        TorrentItem item = new TorrentItem();
        assertEquals("", item.getTitle());
        assertEquals("", item.getSize());
        assertEquals("", item.getSeeds());
        assertEquals("", item.getLeechers());
        assertEquals("", item.getDetailUrl());
        assertEquals("", item.getPosterUrl());
        assertEquals("", item.getOriginalPosterUrl());
        assertEquals("", item.getMagnetUrl());
        assertEquals("", item.getKinopoiskPosterUrl());
        assertEquals("", item.getKinopoiskBadgeUrl());
        assertEquals("", item.getRutorRating());
        assertFalse(item.isFreeContent());

        TorrentDetails details = new TorrentDetails();
        assertTrue(details.getRelatedTorrents().isEmpty());
        assertEquals("", details.getSize());
        assertEquals("", details.getSeeds());
        assertEquals("", details.getLeechers());
        details.setRelatedTorrents(Arrays.asList(item));
        TorrentDetails other = new TorrentDetails();
        assertTrue(other.getRelatedTorrents().isEmpty());
        assertNotSame(details.getRelatedTorrents(), other.getRelatedTorrents());
    }

    @Test
    public void gsonRoundTripPreservesEveryField() {
        TorrentItem item = new TorrentItem("Title", "2 GB", "10", "3", "/torrent/77",
                true, "poster", "original", "magnet:?xt=fixture", "kinopoisk-poster",
                "kinopoisk-badge", "7.8, 12 голосов");
        TorrentItem restored = new Gson().fromJson(new Gson().toJson(item), TorrentItem.class);
        assertEquals(item, restored);
        assertEquals(item.hashCode(), restored.hashCode());
    }

    @Test
    public void torrentModelsAreJavaSerializable() throws Exception {
        TorrentItem item = new TorrentItem("Title", "1 GB", "1", "0", "/torrent/78",
                false, "poster");
        TorrentItem restoredItem = roundTrip(item, TorrentItem.class);
        assertEquals(item, restoredItem);

        TorrentDetails details = new TorrentDetails();
        details.setTitle("Detail title");
        details.setRelatedTorrents(Arrays.asList(item));
        TorrentDetails restoredDetails = roundTrip(details, TorrentDetails.class);
        assertEquals(details, restoredDetails);
    }

    @Test
    public void fromDetailsCopiesEnrichedMetadata() {
        TorrentDetails details = new TorrentDetails("Title", "Description", "poster",
                "magnet:?xt=fixture", Arrays.asList(new TorrentItem()), "8.1",
                "badge", "kinopoisk");
        TorrentItem item = TorrentItem.fromDetails(details, "/torrent/79");
        assertEquals("Title", item.getTitle());
        assertEquals("poster", item.getPosterUrl());
        assertEquals("poster", item.getOriginalPosterUrl());
        assertEquals("magnet:?xt=fixture", item.getMagnetUrl());
        assertEquals("badge", item.getKinopoiskBadgeUrl());
        assertEquals("kinopoisk", item.getKinopoiskPosterUrl());
        assertEquals("8.1", item.getRutorRating());
        assertEquals("/torrent/79", item.getDetailUrl());
    }

    @Test
    public void sortParsesNamesAndRouteValuesWithNewestFallback() {
        assertEquals(0, TorrentSort.NEWEST_DESC.getRouteValue());
        assertEquals(1, TorrentSort.NEWEST_ASC.getRouteValue());
        assertEquals(2, TorrentSort.SEEDERS.getRouteValue());
        assertEquals(4, TorrentSort.LEECHERS.getRouteValue());
        assertEquals(8, TorrentSort.SIZE_DESC.getRouteValue());
        assertEquals(9, TorrentSort.SIZE_ASC.getRouteValue());
        assertEquals(TorrentSort.SEEDERS, TorrentSort.fromString(" seeders "));
        assertEquals(TorrentSort.LEECHERS, TorrentSort.fromString("4"));
        assertEquals(TorrentSort.NEWEST_DESC, TorrentSort.fromString("NEWEST"));
        assertEquals(TorrentSort.SIZE_DESC, TorrentSort.fromString("SIZE"));
        assertEquals(TorrentSort.SIZE_DESC, TorrentSort.fromString("-1"));
        assertEquals(TorrentSort.SIZE_DESC, TorrentSort.fromRouteValue(-1));
        assertEquals(TorrentSort.NEWEST_DESC, TorrentSort.fromString(null));
        assertEquals(TorrentSort.NEWEST_DESC, TorrentSort.fromString("unknown"));
        assertEquals(TorrentSort.NEWEST_DESC, TorrentSort.fromRouteValue(99));
    }

    @Test
    public void constantsUseConfirmedDirectSourcesAndIdentity() {
        assertEquals(Arrays.asList("https://rutor.info", "http://rutor.info",
                "https://rutor.is", "http://rutor.is", "http://rutor.lib"),
                Constants.DIRECT_BASES);
        assertEquals("Mozilla/5.0 (Linux; Android 10; Android TV) AppleWebKit/537.36 "
                + "Chrome/120 Safari/537.36", Constants.USER_AGENT);
        assertEquals(Constants.USER_AGENT, Constants.POSTER_USER_AGENT);
        assertEquals(15000, Constants.DIRECT_TIMEOUT_MS);
        assertEquals(8000, Constants.PROBE_TIMEOUT_MS);
        assertEquals("ru.yourok.torrserve", Constants.TORRSERVE_PACKAGE);
    }

    @SuppressWarnings("unchecked")
    private static <T> T roundTrip(T value, Class<T> type) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream output = new ObjectOutputStream(bytes);
        output.writeObject(value);
        output.close();
        ObjectInputStream input = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()));
        T restored = (T) input.readObject();
        input.close();
        return restored;
    }
}
