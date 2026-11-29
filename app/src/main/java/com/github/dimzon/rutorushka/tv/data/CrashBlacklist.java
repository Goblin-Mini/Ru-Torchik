package com.github.dimzon.rutorushka.tv.data;

import androidx.annotation.Keep;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.annotations.SerializedName;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Exact crash signatures that should not be uploaded. Missing data suppresses nothing. */
public final class CrashBlacklist {
    private static final String RESOURCE = "crash_blacklist.json";
    private static final String SIGNATURE_LINE = "signature ";

    private CrashBlacklist() {
    }

    @Keep
    static final class Entry {
        @SerializedName("signature")
        String signature;
        @SerializedName("reason")
        String reason;

        Entry(String signature, String reason) {
            this.signature = signature;
            this.reason = reason;
        }
    }

    public static String reasonFor(String report) {
        return reasonFor(report, load());
    }

    static String reasonFor(String report, List<Entry> entries) {
        if (report == null || entries == null) {
            return null;
        }

        String signature = null;
        for (String line : report.split("\\r?\\n")) {
            if (line.startsWith(SIGNATURE_LINE)) {
                signature = line.substring(SIGNATURE_LINE.length()).trim();
                break;
            }
        }
        if (signature == null || signature.isEmpty()) {
            return null;
        }

        for (Entry entry : entries) {
            if (entry.signature.equals(signature)) {
                return entry.reason;
            }
        }
        return null;
    }

    static List<Entry> parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            JsonArray array = new JsonParser().parse(json).getAsJsonArray();
            List<Entry> entries = new ArrayList<>();
            for (JsonElement element : array) {
                if (!element.isJsonObject()) {
                    continue;
                }
                Entry entry = new Gson().fromJson(element, Entry.class);
                if (entry == null || entry.signature == null || entry.reason == null) {
                    continue;
                }
                String signature = entry.signature.trim();
                String reason = entry.reason.trim();
                if (!signature.isEmpty() && !reason.isEmpty()) {
                    entries.add(new Entry(signature, reason));
                }
            }
            return entries;
        } catch (Throwable exception) {
            return Collections.emptyList();
        }
    }

    private static List<Entry> load() {
        try (InputStream stream = CrashBlacklist.class.getResourceAsStream("/" + RESOURCE)) {
            if (stream == null) {
                return Collections.emptyList();
            }
            StringBuilder text = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    text.append(line).append('\n');
                }
            }
            return parse(text.toString());
        } catch (Throwable exception) {
            return Collections.emptyList();
        }
    }
}
