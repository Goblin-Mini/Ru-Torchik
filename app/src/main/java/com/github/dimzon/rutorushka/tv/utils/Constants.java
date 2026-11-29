package com.github.dimzon.rutorushka.tv.utils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Shared application and direct-source constants. */
public final class Constants {
    public static final List<String> DIRECT_BASES = Collections.unmodifiableList(
            Arrays.asList("https://rutor.info", "http://rutor.info",
                    "https://rutor.is", "http://rutor.is", "http://rutor.lib"));

    public static final String USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; Android TV) AppleWebKit/537.36 Chrome/120 Safari/537.36";
    public static final String POSTER_USER_AGENT = USER_AGENT;
    public static final int DIRECT_TIMEOUT_MS = 15000;
    public static final int PROBE_TIMEOUT_MS = 8000;

    public static final String TORRSERVE_PACKAGE = "ru.yourok.torrserve";
    public static final String APP_TITLE_PREFIX = "Ру-Торчик";

    private Constants() {
    }
}
