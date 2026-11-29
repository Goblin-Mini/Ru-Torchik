package com.github.dimzon.rutorushka.tv.data;

import java.util.Locale;

/** Sort values used in Rutor browse and search routes. */
public enum TorrentSort {
    NEWEST(0),
    SEEDERS(2),
    LEECHERS(4),
    SIZE(-1);

    private final int routeValue;

    TorrentSort(int routeValue) {
        this.routeValue = routeValue;
    }

    public int getRouteValue() {
        return routeValue;
    }

    /** Returns the matching sort, or NEWEST for a null or unknown value. */
    public static TorrentSort fromString(String value) {
        if (value != null) {
            String normalized = value.trim();
            for (TorrentSort sort : values()) {
                if (sort.name().equalsIgnoreCase(normalized)
                        || String.valueOf(sort.routeValue).equals(normalized)) {
                    return sort;
                }
            }
        }
        return NEWEST;
    }

    public static TorrentSort fromRouteValue(int routeValue) {
        for (TorrentSort sort : values()) {
            if (sort.routeValue == routeValue) {
                return sort;
            }
        }
        return NEWEST;
    }

    @Override
    public String toString() {
        return name().toLowerCase(Locale.US);
    }
}
