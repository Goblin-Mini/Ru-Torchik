package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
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

    /** Outcome of {@link #checkAndRepair()}; detail is empty when the check passed. */
    public static final class CheckResult {
        public final boolean ok;
        public final boolean repaired;
        public final String detail;

        CheckResult(boolean ok, boolean repaired, String detail) {
            this.ok = ok;
            this.repaired = repaired;
            this.detail = detail == null ? "" : detail;
        }
    }

    /** Runs SQLite's integrity check and tries to rebuild indexes/the file when it fails. */
    public CheckResult checkAndRepair() {
        SQLiteDatabase db = getWritableDatabase();
        String before = integrityStatus(db);
        if ("ok".equalsIgnoreCase(before)) {
            return new CheckResult(true, false, "");
        }
        try {
            db.execSQL("REINDEX");
            db.execSQL("VACUUM");
        } catch (SQLException exception) {
            return new CheckResult(false, false, exception.getMessage());
        }
        String after = integrityStatus(db);
        boolean ok = "ok".equalsIgnoreCase(after);
        return new CheckResult(ok, true, ok ? "" : after);
    }

    private static String integrityStatus(SQLiteDatabase db) {
        StringBuilder detail = new StringBuilder();
        try (Cursor cursor = db.rawQuery("PRAGMA integrity_check", null)) {
            while (cursor.moveToNext()) {
                String line = cursor.getString(0);
                if (line == null) {
                    continue;
                }
                if (detail.length() > 0) {
                    detail.append('\n');
                }
                detail.append(line);
                if (detail.length() > 200) {
                    break;
                }
            }
        } catch (SQLException exception) {
            return exception.getMessage() == null
                    ? "unknown error" : exception.getMessage();
        }
        return detail.length() == 0 ? "unknown error" : detail.toString();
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
