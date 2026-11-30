package com.github.dimzon.rutorushka.tv.data;

import java.util.Locale;

/** Sort values used in Rutor browse and search routes. */
public enum TorrentSort {
    NEWEST_DESC(0),
    NEWEST_ASC(1),
    SEEDERS(2),
    LEECHERS(4),
    SIZE_DESC(8),
    SIZE_ASC(9);

    private final int routeValue;

    TorrentSort(int routeValue) {
        this.routeValue = routeValue;
    }

    public int getRouteValue() {
        return routeValue;
    }

    /** Returns the matching sort, or NEWEST_DESC for a null or unknown value. */
    public static TorrentSort fromString(String value) {
        if (value != null) {
            String normalized = value.trim();
            if ("SIZE".equalsIgnoreCase(normalized) || "-1".equals(normalized)) {
                return SIZE_DESC;
            }
            if ("NEWEST".equalsIgnoreCase(normalized)) {
                return NEWEST_DESC;
            }
            for (TorrentSort sort : values()) {
                if (sort.name().equalsIgnoreCase(normalized)
                        || String.valueOf(sort.routeValue).equals(normalized)) {
                    return sort;
                }
            }
        }
        return NEWEST_DESC;
    }

    public static TorrentSort fromRouteValue(int routeValue) {
        if (routeValue == -1) {
            return SIZE_DESC;
        }
        for (TorrentSort sort : values()) {
            if (sort.routeValue == routeValue) {
                return sort;
            }
        }
        return NEWEST_DESC;
    }

    @Override
    public String toString() {
        return name().toLowerCase(Locale.US);
    }
}
