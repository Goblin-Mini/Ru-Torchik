package com.github.dimzon.rutorushka.tv.utils;

/** Shared application and direct-source constants. */
public final class Constants {
    /** Used when the mirror list cannot be read; the real list lives in mirrors.json on the classpath. */
    public static final String DEFAULT_BASE_URL = "https://rutor.info";

    public static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; Android TV) AppleWebKit/537.36 Chrome/120 Safari/537.36";
    public static final String POSTER_USER_AGENT = USER_AGENT;
    public static final int DIRECT_TIMEOUT_MS = 15000;
    public static final int PROBE_TIMEOUT_MS = 8000;

    public static final String TORRSERVE_PACKAGE = "ru.yourok.torrserve";

    private Constants() {
    }
}
