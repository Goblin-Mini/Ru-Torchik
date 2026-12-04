package com.github.dimzon.rutorushka.tv.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Transactional SQLite storage for ordered torrent collections. */
public final class TorrentStoreRepository {
    public static final int FAVORITES = 1;
    public static final int WATCH_HISTORY = 2;
    public static final int RECENTLY_OPENED = 3;
    public static final int MAX_SEARCH_HISTORY_ITEMS = 100;

    /** SQLite bound-variable ceiling guard for the `torrent_id IN (...)` batches. */
    private static final int IN_CLAUSE_CHUNK = 500;

    private static final String TAG = "RutorushkaTorrentStore";
    private static volatile TorrentStoreRepository singleton;

    private final TorrentDatabaseHelper helper;
    private final String publicBaseUrl;

    private TorrentStoreRepository(TorrentDatabaseHelper helper, String publicBaseUrl) {
        this.helper = helper;
        this.publicBaseUrl = publicBaseUrl;
    }

    public static TorrentStoreRepository getInstance(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("context is required");
        }
        TorrentStoreRepository result = singleton;
        if (result == null) {
            synchronized (TorrentStoreRepository.class) {
                result = singleton;
                if (result == null) {
                    result = new TorrentStoreRepository(
                            TorrentDatabaseHelper.getInstance(context), null);
                    singleton = result;
                }
            }
        }
        return result;
    }

    public static TorrentStoreRepository createForTest(Context context, String databaseName,
                                                       String publicBaseUrl) {
        return new TorrentStoreRepository(
                TorrentDatabaseHelper.createForTest(context, databaseName), publicBaseUrl);
    }

    public List<TorrentItem> items(int collection) {
        return items(collection, 0);
    }

    public List<TorrentItem> items(int collection, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        String baseUrl = currentPublicBaseUrl();
        Cursor cursor = db.query("torrent_items",
                new String[]{"torrent_id", "payload_json", "json_schema_version"},
                "collection = ?", new String[]{String.valueOf(collection)},
                null, null, "sort_order DESC, created_at_utc DESC",
                limit > 0 ? String.valueOf(limit) : null);
        List<TorrentItem> result = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                long rowTorrentId = cursor.getLong(0);
                try {
                    result.add(TorrentJsonCodec.decode(cursor.getString(1), cursor.getInt(2),
                            baseUrl, rowTorrentId));
                } catch (RuntimeException exception) {
                    Log.w(TAG, "Skipping torrent row with ID " + rowTorrentId
                            + " because its payload is invalid", exception);
                }
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    public boolean hasAny(int collection) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query("torrent_items", new String[]{"torrent_id"},
                "collection = ?", new String[]{String.valueOf(collection)},
                null, null, null, "1");
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    public void replace(int collection, List<TorrentItem> items, int limit) {
        List<PreparedItem> valid = prepareItems(items, limit);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("torrent_items", "collection = ?",
                    new String[]{String.valueOf(collection)});

            long now = System.currentTimeMillis();
            for (int index = 0; index < valid.size(); index++) {
                PreparedItem item = valid.get(index);
                insert(db, collection, item.torrentId, item.payloadJson,
                        valid.size() - index, now);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public boolean toggle(int collection, long torrentId, TorrentItem item) {
        requireItemAndId(item, torrentId);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            int removed = db.delete("torrent_items", "collection = ? AND torrent_id = ?",
                    new String[]{String.valueOf(collection), String.valueOf(torrentId)});
            if (removed > 0) {
                db.setTransactionSuccessful();
                return false;
            }
            prepend(db, collection, torrentId, item, 0);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public void add(int collection, long torrentId, TorrentItem item, int limit) {
        requireItemAndId(item, torrentId);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("torrent_items", "collection = ? AND torrent_id = ?",
                    new String[]{String.valueOf(collection), String.valueOf(torrentId)});
            prepend(db, collection, torrentId, item, limit);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public boolean remove(int collection, long torrentId) {
        if (torrentId <= 0) {
            throw new IllegalArgumentException("torrentId must be positive");
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete("torrent_items", "collection = ? AND torrent_id = ?",
                new String[]{String.valueOf(collection), String.valueOf(torrentId)}) > 0;
    }

    public boolean clear(int collection) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete("torrent_items", "collection = ?",
                new String[]{String.valueOf(collection)}) > 0;
    }

    public boolean contains(int collection, long torrentId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query("torrent_items", new String[]{"torrent_id"},
                "collection = ? AND torrent_id = ?",
                new String[]{String.valueOf(collection), String.valueOf(torrentId)},
                null, null, null, "1");
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    /** Batch membership check for one collection using SELECT ... WHERE IN chunks. */
    public Set<Long> containsAny(int collection, List<Long> torrentIds) {
        if (torrentIds == null || torrentIds.isEmpty()) {
            return Collections.emptySet();
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        Set<Long> result = new LinkedHashSet<>();
        for (List<Long> chunk : chunkIds(torrentIds, 500)) {
            result.addAll(existingIds(db, collection, chunk));
        }
        return result;
    }

    public boolean updateIfPresent(int collection, long torrentId, TorrentItem item) {
        requireItemAndId(item, torrentId);
        if (!contains(collection, torrentId)) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put("json_schema_version", TorrentJsonCodec.CURRENT_SCHEMA_VERSION);
        values.put("payload_json", TorrentJsonCodec.encode(item, torrentId));
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.update("torrent_items", values, "collection = ? AND torrent_id = ?",
                new String[]{String.valueOf(collection), String.valueOf(torrentId)}) > 0;
    }

    /**
     * Refreshes stored snapshots whose numeric torrent_id matches the given items, in every
     * collection at once. Non-empty incoming fields overwrite the stored payload; empty
     * incoming fields keep the stored value so plain list rows do not erase enriched
     * metadata (magnet, posters). Ordering and creation timestamps are untouched.
     *
     * @return the number of updated rows across all collections
     */
    public int updateIfPresentInAllCollections(List<TorrentItem> items) {
        LinkedHashMap<Long, TorrentItem> incoming = new LinkedHashMap<>();
        for (TorrentItem item : items == null ? new ArrayList<TorrentItem>() : items) {
            if (item == null) {
                continue;
            }
            try {
                long torrentId = requirePositiveId(item.getTorrentId());
                incoming.put(torrentId, item);
            } catch (IllegalArgumentException ignored) {
                // Invalid entries have no persisted identity to update.
            }
        }
        if (incoming.isEmpty()) {
            return 0;
        }

        SQLiteDatabase db = helper.getWritableDatabase();
        int updated = 0;
        db.beginTransaction();
        try {
            String baseUrl = currentPublicBaseUrl();
            for (List<Long> chunk : chunkIds(new ArrayList<>(incoming.keySet()), IN_CLAUSE_CHUNK)) {
                Set<Long> existingIds = existingIds(db, chunk);
                for (Long torrentId : chunk) {
                    if (!existingIds.contains(torrentId)) {
                        continue;
                    }
                    TorrentItem merged = mergedSnapshot(db, torrentId,
                            incoming.get(torrentId), baseUrl);
                    ContentValues values = new ContentValues();
                    values.put("json_schema_version", TorrentJsonCodec.CURRENT_SCHEMA_VERSION);
                    values.put("payload_json", TorrentJsonCodec.encode(merged, torrentId));
                    updated += db.update("torrent_items", values, "torrent_id = ?",
                            new String[]{String.valueOf(torrentId)});
                }
            }
            db.setTransactionSuccessful();
            return updated;
        } finally {
            db.endTransaction();
        }
    }

    public void recordSearch(String query) {
        String normalized = normalizeSearchQuery(query);
        if (normalized.isEmpty()) {
            return;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("query", normalized);
            values.put("created_at_utc", System.currentTimeMillis());
            db.insertWithOnConflict("search_history", null, values,
                    SQLiteDatabase.CONFLICT_REPLACE);
            db.execSQL("DELETE FROM search_history WHERE query NOT IN ("
                    + "SELECT query FROM search_history "
                    + "ORDER BY created_at_utc DESC, rowid DESC LIMIT ?)",
                    new Object[]{MAX_SEARCH_HISTORY_ITEMS});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<String> searchHistory(int limit) {
        if (limit <= 0) {
            return new ArrayList<>();
        }
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = db.query("search_history", new String[]{"query"},
                null, null, null, null, "created_at_utc DESC, rowid DESC",
                String.valueOf(limit));
        List<String> result = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                result.add(cursor.getString(0));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    private static long requirePositiveId(long torrentId) {
        if (torrentId <= 0) {
            throw new IllegalArgumentException("torrentId must be positive");
        }
        return torrentId;
    }

    private static void requireItemAndId(TorrentItem item, long torrentId) {
        if (item == null) {
            throw new IllegalArgumentException("item is required");
        }
        if (torrentId <= 0) {
            throw new IllegalArgumentException("torrentId must be positive");
        }
    }

    private static List<PreparedItem> prepareItems(List<TorrentItem> items, int limit) {
        List<PreparedItem> valid = new ArrayList<>();
        if (items == null) {
            return valid;
        }
        Set<Long> seen = new LinkedHashSet<>();
        for (TorrentItem item : items) {
            if (item == null || (limit > 0 && valid.size() >= limit)) {
                continue;
            }
            try {
                long torrentId = requirePositiveId(item.getTorrentId());
                if (seen.add(torrentId)) {
                    valid.add(new PreparedItem(torrentId, TorrentJsonCodec.encode(item, torrentId)));
                }
            } catch (IllegalArgumentException ignored) {
                // Invalid entries are not persisted.
            }
        }
        return valid;
    }

    private String currentPublicBaseUrl() {
        return publicBaseUrl != null ? publicBaseUrl : RutorParser.getSelectedBaseUrl();
    }

    private static List<List<Long>> chunkIds(List<Long> ids, int chunkSize) {
        List<List<Long>> chunks = new ArrayList<>();
        for (int start = 0; start < ids.size(); start += chunkSize) {
            chunks.add(ids.subList(start, Math.min(start + chunkSize, ids.size())));
        }
        return chunks;
    }

    private static Set<Long> existingIds(SQLiteDatabase db, int collection,
                                         List<Long> torrentIds) {
        StringBuilder placeholders = new StringBuilder();
        String[] args = new String[torrentIds.size() + 1];
        args[0] = String.valueOf(collection);
        for (int index = 0; index < torrentIds.size(); index++) {
            if (index > 0) {
                placeholders.append(',');
            }
            placeholders.append('?');
            args[index + 1] = String.valueOf(torrentIds.get(index));
        }
        Set<Long> result = new LinkedHashSet<>();
        Cursor cursor = db.query(true, "torrent_items", new String[]{"torrent_id"},
                "collection = ? AND torrent_id IN (" + placeholders + ")", args,
                null, null, null, null);
        try {
            while (cursor.moveToNext()) {
                result.add(cursor.getLong(0));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    private static Set<Long> existingIds(SQLiteDatabase db, List<Long> torrentIds) {
        StringBuilder placeholders = new StringBuilder();
        String[] args = new String[torrentIds.size()];
        for (int index = 0; index < torrentIds.size(); index++) {
            if (index > 0) {
                placeholders.append(',');
            }
            placeholders.append('?');
            args[index] = String.valueOf(torrentIds.get(index));
        }
        Set<Long> result = new LinkedHashSet<>();
        Cursor cursor = db.query(true, "torrent_items", new String[]{"torrent_id"},
                "torrent_id IN (" + placeholders + ")", args,
                null, null, null, null);
        try {
            while (cursor.moveToNext()) {
                result.add(cursor.getLong(0));
            }
        } finally {
            cursor.close();
        }
        return result;
    }

    /** Stored payload overlaid with non-empty incoming fields; falls back to the incoming item. */
    private TorrentItem mergedSnapshot(SQLiteDatabase db, long torrentId,
                                       TorrentItem incomingItem, String baseUrl) {
        Cursor cursor = db.query("torrent_items",
                new String[]{"payload_json", "json_schema_version"},
                "torrent_id = ?", new String[]{String.valueOf(torrentId)},
                null, null, null, "1");
        try {
            if (cursor.moveToFirst()) {
                try {
                    TorrentItem stored = TorrentJsonCodec.decode(cursor.getString(0),
                            cursor.getInt(1), baseUrl, torrentId);
                    overlaySnapshot(stored, incomingItem);
                    return stored;
                } catch (RuntimeException exception) {
                    Log.w(TAG, "Merging snapshot for torrent " + torrentId
                            + " failed; payload is replaced with the fresh item", exception);
                }
            }
        } finally {
            cursor.close();
        }
        return incomingItem;
    }

    private static void overlaySnapshot(TorrentItem stored, TorrentItem incoming) {
        if (!incoming.getTitle().isEmpty()) {
            stored.setTitle(incoming.getTitle());
        }
        if (!incoming.getSize().isEmpty()) {
            stored.setSize(incoming.getSize());
        }
        if (!incoming.getSeeds().isEmpty()) {
            stored.setSeeds(incoming.getSeeds());
        }
        if (!incoming.getLeechers().isEmpty()) {
            stored.setLeechers(incoming.getLeechers());
        }
        if (!incoming.getPosterUrl().isEmpty()) {
            stored.setPosterUrl(incoming.getPosterUrl());
        }
        if (!incoming.getOriginalPosterUrl().isEmpty()) {
            stored.setOriginalPosterUrl(incoming.getOriginalPosterUrl());
        }
        if (!incoming.getMagnetUrl().isEmpty()) {
            stored.setMagnetUrl(incoming.getMagnetUrl());
        }
        if (!incoming.getKinopoiskPosterUrl().isEmpty()) {
            stored.setKinopoiskPosterUrl(incoming.getKinopoiskPosterUrl());
        }
        if (!incoming.getKinopoiskBadgeUrl().isEmpty()) {
            stored.setKinopoiskBadgeUrl(incoming.getKinopoiskBadgeUrl());
        }
        if (!incoming.getRutorRating().isEmpty()) {
            stored.setRutorRating(incoming.getRutorRating());
        }
    }

    private static void prepend(SQLiteDatabase db, int collection, long torrentId,
                                 TorrentItem item, int limit) {
        int maxSortOrder = -1;
        Cursor cursor = db.rawQuery("SELECT MAX(sort_order) FROM torrent_items WHERE collection = ?",
                new String[]{String.valueOf(collection)});
        try {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                maxSortOrder = cursor.getInt(0);
            }
        } finally {
            cursor.close();
        }
        insert(db, collection, torrentId, TorrentJsonCodec.encode(item, torrentId),
                maxSortOrder + 1, System.currentTimeMillis());
        if (limit > 0) {
            db.execSQL("DELETE FROM torrent_items WHERE collection = ? AND torrent_id NOT IN ("
                    + "SELECT torrent_id FROM torrent_items WHERE collection = ? "
                    + "ORDER BY sort_order DESC, created_at_utc DESC LIMIT ?)",
                    new Object[]{collection, collection, limit});
        }
    }

    private static void insert(SQLiteDatabase db, int collection, long torrentId,
                               String payloadJson, int sortOrder, long createdAtUtc) {
        ContentValues values = new ContentValues();
        values.put("collection", collection);
        values.put("torrent_id", torrentId);
        values.put("sort_order", sortOrder);
        values.put("created_at_utc", createdAtUtc);
        values.put("json_schema_version", TorrentJsonCodec.CURRENT_SCHEMA_VERSION);
        values.put("payload_json", payloadJson);
        db.insertOrThrow("torrent_items", null, values);
    }

    private static String normalizeSearchQuery(String query) {
        return query == null ? "" : query.trim().replaceAll("\\s+", " ");
    }

    public void closeForTest() {
        helper.close();
    }

    private static final class PreparedItem {
        final long torrentId;
        final String payloadJson;

        PreparedItem(long torrentId, String payloadJson) {
            this.torrentId = torrentId;
            this.payloadJson = payloadJson;
        }
    }
}
