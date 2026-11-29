package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** App-private SQLite database for torrent collections. */
public final class TorrentDatabaseHelper extends SQLiteOpenHelper {
    public static final int DATABASE_VERSION = 2;
    private static final String DEFAULT_DATABASE_NAME = "torrents.db";
    private static volatile TorrentDatabaseHelper singleton;

    private TorrentDatabaseHelper(Context context, String name) {
        super(context.getApplicationContext(), name, null, DATABASE_VERSION);
    }

    public static TorrentDatabaseHelper getInstance(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("context is required");
        }
        TorrentDatabaseHelper result = singleton;
        if (result == null) {
            synchronized (TorrentDatabaseHelper.class) {
                result = singleton;
                if (result == null) {
                    result = new TorrentDatabaseHelper(context, DEFAULT_DATABASE_NAME);
                    singleton = result;
                }
            }
        }
        return result;
    }

    static TorrentDatabaseHelper createForTest(Context context, String databaseName) {
        return new TorrentDatabaseHelper(context, databaseName);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createTorrentItems(db);
        createSearchHistory(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createSearchHistory(db);
        }
        if (newVersion != DATABASE_VERSION) {
            throw new IllegalStateException("Unsupported torrent database upgrade: "
                    + oldVersion + " -> " + newVersion);
        }
    }

    private static void createTorrentItems(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE torrent_items ("
                + "collection INTEGER NOT NULL,"
                + "torrent_id INTEGER NOT NULL,"
                + "sort_order INTEGER NOT NULL,"
                + "created_at_utc INTEGER NOT NULL,"
                + "json_schema_version INTEGER NOT NULL,"
                + "payload_json TEXT NOT NULL,"
                + "PRIMARY KEY (collection, torrent_id)"
                + ")");
        db.execSQL("CREATE INDEX idx_torrent_items_collection_order "
                + "ON torrent_items (collection, sort_order DESC, created_at_utc DESC)");
    }

    private static void createSearchHistory(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS search_history ("
                + "query TEXT NOT NULL PRIMARY KEY,"
                + "created_at_utc INTEGER NOT NULL"
                + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_search_history_created_at_utc "
                + "ON search_history (created_at_utc DESC)");
    }
}
