package com.github.dimzon.rutorushka.tv.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class TorrentStoreRepositoryTest {
    private Context context;
    private String databaseName;
    private TorrentStoreRepository repository;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        databaseName = "torrent-store-test-" + System.nanoTime() + ".db";
        repository = TorrentStoreRepository.createForTest(context, databaseName,
                "https://rutor.info");
    }

    @After
    public void tearDown() {
        if (repository != null) {
            repository.closeForTest();
        }
        context.deleteDatabase(databaseName);
    }

    @Test
    public void replacePreservesOrderDeduplicatesAndPersistsAllFields() {
        TorrentItem first = item(1, "First");
        TorrentItem second = item(2, "Second");
        TorrentItem duplicate = item(1, "Duplicate");

        repository.replace(TorrentStoreRepository.FAVORITES,
                Arrays.asList(first, second, duplicate), 0);

        List<TorrentItem> items = repository.items(TorrentStoreRepository.FAVORITES);
        assertEquals(Arrays.asList(first, second), items);
        assertEquals("https://rutor.info/torrent/1", items.get(0).getDetailUrl());
        assertEquals("magnet:?xt=fixture", items.get(0).getMagnetUrl());
    }

    @Test
    public void addMovesExistingIdToFrontAndToggleRemovesIt() {
        repository.add(TorrentStoreRepository.WATCH_HISTORY, 1, item(1, "One"), 1000);
        repository.add(TorrentStoreRepository.WATCH_HISTORY, 2, item(2, "Two"), 1000);
        repository.add(TorrentStoreRepository.WATCH_HISTORY, 1, item(1, "One updated"), 1000);

        assertEquals(Arrays.asList(item(1, "One updated"), item(2, "Two")),
                repository.items(TorrentStoreRepository.WATCH_HISTORY));
        assertFalse(repository.toggle(TorrentStoreRepository.WATCH_HISTORY, 1,
                item(1, "Ignored")));
        assertEquals(1, repository.items(TorrentStoreRepository.WATCH_HISTORY).size());
        assertTrue(repository.toggle(TorrentStoreRepository.WATCH_HISTORY, 1,
                item(1, "One again")));
        assertEquals("One again", repository.items(TorrentStoreRepository.WATCH_HISTORY).get(0).getTitle());
    }

    @Test
    public void historyAndRecentAreLimitedTo1000ButFavoritesAndFeedsAreNot() {
        List<TorrentItem> many = new ArrayList<>();
        for (int id = 1; id <= 1005; id++) {
            many.add(item(id, "Item " + id));
        }

        repository.replace(TorrentStoreRepository.WATCH_HISTORY, many, 1000);
        repository.replace(TorrentStoreRepository.RECENTLY_OPENED, many, 1000);
        repository.replace(TorrentStoreRepository.FAVORITES, many, 0);
        repository.replace(TorrentStoreRepository.HOME_MOVIES, many, 0);

        assertEquals(1000, repository.items(TorrentStoreRepository.WATCH_HISTORY).size());
        assertEquals(1000, repository.items(TorrentStoreRepository.RECENTLY_OPENED).size());
        assertEquals(1005, repository.items(TorrentStoreRepository.FAVORITES).size());
        assertEquals(1005, repository.items(TorrentStoreRepository.HOME_MOVIES).size());
        assertEquals("Item 1", repository.items(TorrentStoreRepository.WATCH_HISTORY).get(0).getTitle());
        assertEquals("Item 1000", repository.items(TorrentStoreRepository.WATCH_HISTORY).get(999).getTitle());
    }

    @Test
    public void updatePreservesOrderAndCreationTime() throws Exception {
        repository.add(TorrentStoreRepository.FAVORITES, 1, item(1, "One"), 0);
        repository.add(TorrentStoreRepository.FAVORITES, 2, item(2, "Two"), 0);
        long before = createdAt(1);

        assertTrue(repository.updateIfPresent(TorrentStoreRepository.FAVORITES, 1,
                item(1, "Updated")));

        List<TorrentItem> items = repository.items(TorrentStoreRepository.FAVORITES);
        assertEquals("Two", items.get(0).getTitle());
        assertEquals("Updated", items.get(1).getTitle());
        assertEquals(before, createdAt(1));
    }

    @Test
    public void updateInAllCollectionsRefreshesEveryStoredCopy() {
        int[] collections = {
                TorrentStoreRepository.FAVORITES,
                TorrentStoreRepository.WATCH_HISTORY,
                TorrentStoreRepository.RECENTLY_OPENED,
                TorrentStoreRepository.HOME_MOVIES,
                TorrentStoreRepository.HOME_SERIES,
        };
        for (int collection : collections) {
            repository.add(collection, 5, item(5, "Old title"), 0);
        }
        TorrentItem fresh = item(5, "Fresh title");
        fresh.setSize("2.5 GB");
        fresh.setSeeds("42");
        fresh.setLeechers("7");

        assertEquals(5, repository.updateIfPresentInAllCollections(Arrays.asList(fresh)));
        for (int collection : collections) {
            TorrentItem stored = repository.items(collection).get(0);
            assertEquals("Fresh title", stored.getTitle());
            assertEquals("2.5 GB", stored.getSize());
            assertEquals("42", stored.getSeeds());
            assertEquals("7", stored.getLeechers());
        }
    }

    @Test
    public void updateInAllCollectionsPreservesOrderAndCreationTime() {
        repository.add(TorrentStoreRepository.FAVORITES, 1, item(1, "One"), 0);
        repository.add(TorrentStoreRepository.FAVORITES, 2, item(2, "Two"), 0);
        long before = createdAt(1);

        assertEquals(1, repository.updateIfPresentInAllCollections(
                Arrays.asList(item(1, "Updated"))));

        List<TorrentItem> items = repository.items(TorrentStoreRepository.FAVORITES);
        assertEquals("Two", items.get(0).getTitle());
        assertEquals("Updated", items.get(1).getTitle());
        assertEquals(before, createdAt(1));
    }

    @Test
    public void updateInAllCollectionsKeepsStoredMetadataMissingFromFreshRows() {
        repository.add(TorrentStoreRepository.FAVORITES, 3, item(3, "Old title"), 0);
        TorrentItem plainListRow = new TorrentItem("New title", "3 GB", "10", "2",
                "https://rutor.info/torrent/3", false, "");

        assertEquals(1, repository.updateIfPresentInAllCollections(
                Arrays.asList(plainListRow)));

        TorrentItem stored = repository.items(TorrentStoreRepository.FAVORITES).get(0);
        assertEquals("New title", stored.getTitle());
        assertEquals("3 GB", stored.getSize());
        assertEquals("10", stored.getSeeds());
        assertEquals("2", stored.getLeechers());
        assertEquals("poster", stored.getPosterUrl());
        assertEquals("original", stored.getOriginalPosterUrl());
        assertEquals("magnet:?xt=fixture", stored.getMagnetUrl());
        assertEquals("kinopoisk-poster", stored.getKinopoiskPosterUrl());
        assertEquals("badge", stored.getKinopoiskBadgeUrl());
        assertEquals("8.0", stored.getRutorRating());
    }

    @Test
    public void updateInAllCollectionsIgnoresUnknownIdsAndInvalidItems() {
        repository.add(TorrentStoreRepository.FAVORITES, 7, item(7, "Known"), 0);
        TorrentItem invalid = new TorrentItem("Invalid", "1 GB", "1", "0",
                "not-a-torrent-url", false, "");
        TorrentItem unknown = item(999, "Unknown");

        assertEquals(0, repository.updateIfPresentInAllCollections(Arrays.asList(unknown, invalid, null)));
        assertEquals("Known", repository.items(TorrentStoreRepository.FAVORITES).get(0).getTitle());
        assertFalse(repository.hasAny(TorrentStoreRepository.WATCH_HISTORY));
        assertFalse(repository.hasAny(TorrentStoreRepository.RECENTLY_OPENED));

        assertEquals(1, repository.updateIfPresentInAllCollections(
                Arrays.asList(item(999, "Absent"), item(7, "Batch updated"))));
        assertEquals("Batch updated",
                repository.items(TorrentStoreRepository.FAVORITES).get(0).getTitle());
    }

    @Test
    public void explicitIdWritesDoNotRequireItemDetailUrl() {
        TorrentItem withoutUrl = new TorrentItem("No URL", "1 GB", "1", "0",
                "", false, "poster");

        repository.add(TorrentStoreRepository.FAVORITES, 41, withoutUrl, 0);
        assertTrue(repository.updateIfPresent(TorrentStoreRepository.FAVORITES, 41, withoutUrl));
        assertEquals("https://rutor.info/torrent/41",
                repository.items(TorrentStoreRepository.FAVORITES).get(0).getDetailUrl());
        assertFalse(repository.toggle(TorrentStoreRepository.FAVORITES, 41, withoutUrl));
        assertTrue(repository.toggle(TorrentStoreRepository.FAVORITES, 41, withoutUrl));
        assertFalse(repository.toggle(TorrentStoreRepository.FAVORITES, 41, withoutUrl));
        assertFalse(repository.hasAny(TorrentStoreRepository.FAVORITES));
    }

    @Test
    public void collectionsAreIsolatedAndRemoveClearReturnValues() {
        repository.add(TorrentStoreRepository.FAVORITES, 1, item(1, "Favorite"), 0);
        repository.add(TorrentStoreRepository.HOME_SERIES, 2, item(2, "Series"), 0);

        assertEquals(1, repository.items(TorrentStoreRepository.FAVORITES).size());
        assertEquals(1, repository.items(TorrentStoreRepository.HOME_SERIES).size());
        assertTrue(repository.remove(TorrentStoreRepository.FAVORITES, 1));
        assertFalse(repository.remove(TorrentStoreRepository.FAVORITES, 1));
        assertTrue(repository.clear(TorrentStoreRepository.HOME_SERIES));
        assertFalse(repository.clear(TorrentStoreRepository.HOME_SERIES));
    }

    @Test
    public void limitedItemsAndHasAnyAvoidLoadingWholeCollections() {
        assertFalse(repository.hasAny(TorrentStoreRepository.FAVORITES));
        repository.add(TorrentStoreRepository.FAVORITES, 1, item(1, "One"), 0);
        repository.add(TorrentStoreRepository.FAVORITES, 2, item(2, "Two"), 0);
        repository.add(TorrentStoreRepository.FAVORITES, 3, item(3, "Three"), 0);

        assertTrue(repository.hasAny(TorrentStoreRepository.FAVORITES));
        assertFalse(repository.hasAny(TorrentStoreRepository.HOME_MOVIES));
        assertEquals(Arrays.asList(item(3, "Three"), item(2, "Two")),
                repository.items(TorrentStoreRepository.FAVORITES, 2));
        assertEquals(3, repository.items(TorrentStoreRepository.FAVORITES, 0).size());
    }

    @Test
    public void readSkipsRowWhosePayloadTorrentIdDoesNotMatchIndexedId() {
        // Ensure the schema exists before inserting a deliberately inconsistent row.
        repository.items(TorrentStoreRepository.FAVORITES);
        insertRawRow(TorrentStoreRepository.FAVORITES, 2, item(1, "Mismatched"));
        insertRawRow(TorrentStoreRepository.FAVORITES, 3, item(3, "Valid"));

        assertEquals(Arrays.asList(item(3, "Valid")),
                repository.items(TorrentStoreRepository.FAVORITES));
        assertTrue(repository.contains(TorrentStoreRepository.FAVORITES, 2));
        assertFalse(repository.contains(TorrentStoreRepository.FAVORITES, 1));
    }

    @Test
    public void dataSurvivesDatabaseReopen() {
        repository.add(TorrentStoreRepository.FAVORITES, 7, item(7, "Persisted"), 0);
        repository.closeForTest();

        repository = TorrentStoreRepository.createForTest(context, databaseName,
                "http://rutor.is");

        TorrentItem restored = repository.items(TorrentStoreRepository.FAVORITES).get(0);
        assertEquals("Persisted", restored.getTitle());
        assertEquals("http://rutor.is/torrent/7", restored.getDetailUrl());
    }

    @Test
    public void searchHistoryNormalizesDeduplicatesAndOrders() {
        repository.recordSearch("  Matrix   ");
        repository.recordSearch("Resident Evil");
        repository.recordSearch("Matrix");

        assertEquals(Arrays.asList("Matrix", "Resident Evil"),
                repository.searchHistory(TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS));
        assertEquals(Arrays.asList("Matrix"),
                repository.searchHistory(1));
        assertTrue(repository.searchHistory(0).isEmpty());
    }

    @Test
    public void searchHistorySurvivesDatabaseReopen() {
        repository.recordSearch("Persisted query");
        long before = searchCreatedAt("Persisted query");
        assertNotEquals(0, before);
        repository.closeForTest();

        repository = TorrentStoreRepository.createForTest(context, databaseName,
                "https://rutor.info");

        assertEquals(Arrays.asList("Persisted query"),
                repository.searchHistory(TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS));
        assertEquals(before, searchCreatedAt("Persisted query"));
    }

    @Test
    public void searchHistoryIsPrunedTo100NewestRows() {
        for (int index = 1; index <= 105; index++) {
            repository.recordSearch("Query " + index);
        }

        List<String> history = repository.searchHistory(
                TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS);
        assertEquals(100, history.size());
        assertEquals("Query 105", history.get(0));
        assertEquals("Query 6", history.get(99));
        assertEquals(history, new SearchHistoryStore(repository).items());
        assertEquals(100, searchRowCount());
        assertFalse(history.contains("Query 5"));
    }

    @Test
    public void searchHistoryInsertAndPruneRollBackTogether() {
        for (int index = 1; index <= 100; index++) {
            repository.recordSearch("Query " + index);
        }
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            db.execSQL("CREATE TRIGGER reject_search_insert BEFORE INSERT ON search_history "
                    + "WHEN NEW.query = 'rejected' BEGIN "
                    + "SELECT RAISE(ABORT, 'rejected'); END");
        } finally {
            db.close();
        }

        try {
            repository.recordSearch("rejected");
            fail("Expected the trigger to reject the insert");
        } catch (SQLiteConstraintException expected) {
            // The failed insert must also leave the pruning step rolled back.
        }

        assertEquals(100, searchRowCount());
        List<String> history = repository.searchHistory(
                TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS);
        assertEquals("Query 100", history.get(0));
        assertEquals("Query 1", history.get(99));
    }

    @Test
    public void versionOneDatabaseUpgradesWithSearchHistoryTable() {
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            db.execSQL("CREATE TABLE torrent_items ("
                    + "collection INTEGER NOT NULL,"
                    + "torrent_id INTEGER NOT NULL,"
                    + "sort_order INTEGER NOT NULL,"
                    + "created_at_utc INTEGER NOT NULL,"
                    + "json_schema_version INTEGER NOT NULL,"
                    + "payload_json TEXT NOT NULL,"
                    + "PRIMARY KEY (collection, torrent_id))");
            db.setVersion(1);
        } finally {
            db.close();
        }

        repository.items(TorrentStoreRepository.FAVORITES);
        repository.recordSearch("After upgrade");

        assertEquals(Arrays.asList("After upgrade"),
                repository.searchHistory(TorrentStoreRepository.MAX_SEARCH_HISTORY_ITEMS));
        SQLiteDatabase upgraded = context.openOrCreateDatabase(databaseName,
                Context.MODE_PRIVATE, null);
        try {
            assertEquals(2, upgraded.getVersion());
            Cursor columns = upgraded.rawQuery("PRAGMA table_info(search_history)", null);
            boolean hasQuery = false;
            boolean hasCreatedAt = false;
            while (columns.moveToNext()) {
                String name = columns.getString(columns.getColumnIndexOrThrow("name"));
                hasQuery |= "query".equals(name);
                hasCreatedAt |= "created_at_utc".equals(name);
            }
            columns.close();
            assertTrue(hasQuery);
            assertTrue(hasCreatedAt);
        } finally {
            upgraded.close();
        }
    }

    @Test
    public void schemaUsesCompositeNaturalKeyAndNoDetailUrlColumn() {
        // Ensure SQLiteOpenHelper.onCreate() has run before opening the raw database.
        repository.items(TorrentStoreRepository.FAVORITES);
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            Cursor columns = db.rawQuery("PRAGMA table_info(torrent_items)", null);
            boolean hasId = false;
            boolean hasDetailUrl = false;
            boolean hasTorrentId = false;
            boolean hasCollection = false;
            while (columns.moveToNext()) {
                String name = columns.getString(columns.getColumnIndexOrThrow("name"));
                hasId |= "id".equals(name);
                hasDetailUrl |= "detail_url".equals(name);
                hasTorrentId |= "torrent_id".equals(name);
                hasCollection |= "collection".equals(name);
            }
            columns.close();

            assertFalse(hasId);
            assertFalse(hasDetailUrl);
            assertTrue(hasTorrentId);
            assertTrue(hasCollection);

            Cursor integrity = db.rawQuery("PRAGMA integrity_check", null);
            assertTrue(integrity.moveToFirst());
            assertEquals("ok", integrity.getString(0));
            integrity.close();
        } finally {
            db.close();
        }
    }

    @Test
    public void concurrentWritesThroughSeparateRepositoriesDoNotLoseRows() throws Exception {
        TorrentStoreRepository other = TorrentStoreRepository.createForTest(context,
                databaseName, "https://rutor.info");
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        List<Thread> threads = new ArrayList<>();

        for (int worker = 0; worker < 4; worker++) {
            final int offset = worker * 25;
            final TorrentStoreRepository targetRepository =
                    worker % 2 == 0 ? repository : other;
            Thread thread = new Thread(() -> {
                try {
                    start.await();
                    for (int id = 1; id <= 25; id++) {
                        long torrentId = offset + id;
                        targetRepository.add(TorrentStoreRepository.FAVORITES, torrentId,
                                item(torrentId, "Concurrent"), 0);
                    }
                } catch (Throwable throwable) {
                    error.set(throwable);
                }
            });
            threads.add(thread);
            thread.start();
        }

        start.countDown();
        for (Thread thread : threads) {
            thread.join(10_000);
            assertFalse(thread.isAlive());
        }
        other.closeForTest();

        assertNull(error.get());
        assertEquals(100, repository.items(TorrentStoreRepository.FAVORITES).size());
    }

    private void insertRawRow(int collection, long rowTorrentId, TorrentItem payloadItem) {
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            ContentValues values = new ContentValues();
            values.put("collection", collection);
            values.put("torrent_id", rowTorrentId);
            values.put("sort_order", 1);
            values.put("created_at_utc", System.currentTimeMillis());
            values.put("json_schema_version", TorrentJsonCodec.CURRENT_SCHEMA_VERSION);
            long payloadTorrentId = TorrentJsonCodec.extractTorrentId(
                    payloadItem.getDetailUrl());
            values.put("payload_json", TorrentJsonCodec.encode(payloadItem, payloadTorrentId));
            db.insertOrThrow("torrent_items", null, values);
        } finally {
            db.close();
        }
    }

    private int searchRowCount() {
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM search_history", null);
            try {
                assertTrue(cursor.moveToFirst());
                return cursor.getInt(0);
            } finally {
                cursor.close();
            }
        } finally {
            db.close();
        }
    }

    private long createdAt(long torrentId) {
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            Cursor cursor = db.rawQuery("SELECT created_at_utc FROM torrent_items "
                    + "WHERE collection = ? AND torrent_id = ?", new String[]{
                    String.valueOf(TorrentStoreRepository.FAVORITES), String.valueOf(torrentId)});
            assertTrue(cursor.moveToFirst());
            long value = cursor.getLong(0);
            cursor.close();
            assertNotEquals(0, value);
            return value;
        } finally {
            db.close();
        }
    }

    private long searchCreatedAt(String query) {
        SQLiteDatabase db = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null);
        try {
            Cursor cursor = db.rawQuery("SELECT created_at_utc FROM search_history WHERE query = ?",
                    new String[]{query});
            assertTrue(cursor.moveToFirst());
            long value = cursor.getLong(0);
            cursor.close();
            return value;
        } finally {
            db.close();
        }
    }

    private static TorrentItem item(long id, String title) {
        return new TorrentItem(title, "1 GB", "1", "0", "https://rutor.info/torrent/" + id,
                false, "poster", "original", "magnet:?xt=fixture",
                "kinopoisk-poster", "badge", "8.0");
    }
}
