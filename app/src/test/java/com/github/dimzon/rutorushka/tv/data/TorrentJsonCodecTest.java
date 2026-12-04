package com.github.dimzon.rutorushka.tv.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TorrentJsonCodecTest {
    @Test
    public void extractsNumericIdFromFullAndRelativeUrls() {
        assertEquals(472, TorrentJsonCodec.extractTorrentId("http://rutor.lib/torrent/472"));
        assertEquals(910932, TorrentJsonCodec.extractTorrentId(
                "https://rutor.info/torrent/910932/some-title?source=test"));
        assertEquals(12, TorrentJsonCodec.extractTorrentId("/torrent/12"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUrlWithoutNumericTorrentId() {
        TorrentJsonCodec.extractTorrentId("https://rutor.info/browse/0/1/0/2");
    }

    @Test
    public void encodeStoresNumericIdAndNeverFullDetailUrl() {
        TorrentItem item = new TorrentItem("Title", "2 GB", "10", "3", 472,
                "poster", "original", "magnet:?xt=fixture", "kinopoisk-poster",
                "badge", "8.1");

        String json = TorrentJsonCodec.encode(item, 472);
        JsonObject payload = new JsonParser().parse(json).getAsJsonObject();

        assertEquals(472, payload.get("torrentId").getAsLong());
        assertFalse(payload.has("detailUrl"));
        assertEquals("Title", payload.get("title").getAsString());
        assertEquals("magnet:?xt=fixture", payload.get("magnetUrl").getAsString());
        assertEquals("8.1", payload.get("rutorRating").getAsString());
    }

    @Test
    public void decodeAssignsTorrentIdFromRowEvenForLegacyPayload() {
        // Legacy payload had detailUrl instead of torrentId; Gson ignores it,
        // the codec must set the ID from the SQLite row column.
        String json = "{\"title\":\"Title\",\"size\":\"2 GB\",\"seeds\":\"10\","
                + "\"leechers\":\"3\",\"detailUrl\":\"https://old-mirror/torrent/472/title\","
                + "\"posterUrl\":\"poster\"}";

        TorrentItem restored = TorrentJsonCodec.decode(json, 1, "https://rutor.info", 472);

        assertEquals(472, restored.getTorrentId());
        assertEquals("Title", restored.getTitle());
        assertEquals("poster", restored.getPosterUrl());
    }

    @Test
    public void decodeUsesPayloadIdWhenNoExplicitRowIdIsGiven() {
        TorrentItem item = new TorrentItem("Title", "2 GB", "10", "3", 0, "poster");
        String json = TorrentJsonCodec.encode(item, 472);

        TorrentItem restored = TorrentJsonCodec.decode(json, 1, "https://rutor.info");

        assertEquals(472, restored.getTorrentId());
        assertEquals("Title", restored.getTitle());
    }

    @Test
    public void decodeNormalizesMissingStrings() {
        String json = "{\"torrentId\":9,\"title\":null,\"size\":null,\"seeds\":null,"
                + "\"leechers\":null,\"isFreeContent\":false,\"posterUrl\":null}";

        TorrentItem restored = TorrentJsonCodec.decode(json, 1, "https://rutor.info");

        assertEquals(9, restored.getTorrentId());
        assertEquals("", restored.getTitle());
        assertEquals("", restored.getSize());
        assertEquals("", restored.getSeeds());
        assertEquals("", restored.getLeechers());
        assertEquals("", restored.getPosterUrl());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsPayloadWhoseIdDoesNotMatchRow() {
        String json = TorrentJsonCodec.encode(new TorrentItem(
                "Title", "2 GB", "10", "3", 472, "poster"), 472);

        TorrentJsonCodec.decode(json, 1, "https://rutor.info", 473);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnsupportedJsonSchemaVersion() {
        TorrentJsonCodec.decode("{\"torrentId\":1}", 2, "https://rutor.info");
    }

    @Test(expected = RuntimeException.class)
    public void rejectsMalformedPayload() {
        TorrentJsonCodec.decode("not json", 1, "https://rutor.info");
    }
}
