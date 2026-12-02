package com.github.dimzon.rutorushka.tv.data;

import com.github.dimzon.rutorushka.tv.utils.Constants;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Versioned JSON payload codec. The full detail URL is never persisted. */
public final class TorrentJsonCodec {
    public static final int CURRENT_SCHEMA_VERSION = 1;
    private static final String FIELD_TORRENT_ID = "torrentId";
    private static final String FIELD_DETAIL_URL = "detailUrl";
    private static final Pattern TORRENT_ID_PATTERN = Pattern.compile("/torrent/(\\d+)");
    private static final Gson GSON = new Gson();
    private static final JsonParser JSON_PARSER = new JsonParser();

    private TorrentJsonCodec() {
    }

    public static long extractTorrentId(String detailUrl) {
        if (detailUrl == null) {
            throw new IllegalArgumentException("detailUrl is required");
        }
        Matcher matcher = TORRENT_ID_PATTERN.matcher(detailUrl);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Invalid torrent detail URL");
        }
        try {
            long id = Long.parseLong(matcher.group(1));
            if (id <= 0) {
                throw new IllegalArgumentException("Torrent ID must be positive");
            }
            return id;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid torrent ID", exception);
        }
    }

    public static String buildDetailUrl(long torrentId, String publicBaseUrl) {
        if (torrentId <= 0) {
            throw new IllegalArgumentException("Torrent ID must be positive");
        }
        String base = publicBaseUrl == null ? Constants.DEFAULT_BASE_URL
                : publicBaseUrl.trim();
        if (base.isEmpty()) {
            base = Constants.DEFAULT_BASE_URL;
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/torrent/" + torrentId;
    }

    public static String encode(TorrentItem item, long torrentId) {
        if (item == null) {
            throw new IllegalArgumentException("item is required");
        }
        if (torrentId <= 0) {
            throw new IllegalArgumentException("Torrent ID must be positive");
        }
        JsonObject payload = GSON.toJsonTree(item).getAsJsonObject();
        payload.remove(FIELD_DETAIL_URL);
        payload.addProperty(FIELD_TORRENT_ID, torrentId);
        return GSON.toJson(payload);
    }

    public static TorrentItem decode(String payloadJson, int schemaVersion, String publicBaseUrl) {
        return decode(payloadJson, schemaVersion, publicBaseUrl, 0);
    }

    public static TorrentItem decode(String payloadJson, int schemaVersion, String publicBaseUrl,
                                     long expectedTorrentId) {
        if (payloadJson == null || payloadJson.trim().isEmpty()) {
            throw new IllegalArgumentException("payload is required");
        }
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported JSON schema version: " + schemaVersion);
        }

        JsonObject payload = JSON_PARSER.parse(payloadJson).getAsJsonObject();
        long torrentId = payload.get(FIELD_TORRENT_ID).getAsLong();
        if (expectedTorrentId > 0 && expectedTorrentId != torrentId) {
            throw new IllegalArgumentException("Row torrent_id " + expectedTorrentId
                    + " does not match payload torrentId " + torrentId);
        }
        payload.remove(FIELD_TORRENT_ID);
        payload.addProperty(FIELD_DETAIL_URL, buildDetailUrl(torrentId, publicBaseUrl));

        TorrentItem item = GSON.fromJson(payload, TorrentItem.class);
        item.normalizeNulls();
        if (extractTorrentId(item.getDetailUrl()) != torrentId) {
            throw new IllegalArgumentException("Torrent ID mismatch");
        }
        return item;
    }
}
