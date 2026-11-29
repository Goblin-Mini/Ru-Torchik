package com.github.dimzon.rutorushka.tv.data;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CrashBlacklistTest {
    private static final String REPORT =
            "Rutorushka crash report\nThread: main\nsignature deadbeef\njava.lang.IllegalStateException\n";

    @Test
    public void shippedBlacklistSuppressesNothingByDefault() {
        assertNull(CrashBlacklist.reasonFor("signature deadbeef\n"));
        assertNull(CrashBlacklist.reasonFor(REPORT));
    }

    @Test
    public void parseReadsSignatureAndReason() {
        List<CrashBlacklist.Entry> entries = CrashBlacklist.parse(
                "[{\"signature\":\"deadbeef\",\"reason\":\"Already diagnosed\"}]");

        assertEquals(1, entries.size());
        assertEquals("deadbeef", entries.get(0).signature);
        assertEquals("Already diagnosed", entries.get(0).reason);
    }

    @Test
    public void exactSignatureIsSuppressed() {
        List<CrashBlacklist.Entry> entries = CrashBlacklist.parse(
                "[{\"signature\":\"deadbeef\",\"reason\":\"Already diagnosed\"}]");

        assertEquals("Already diagnosed", CrashBlacklist.reasonFor(REPORT, entries));
        assertNull(CrashBlacklist.reasonFor("signature cafebabe\n", entries));
        assertNull(CrashBlacklist.reasonFor("no signature here\n", entries));
    }

    @Test
    public void matchingIsCaseSensitive() {
        List<CrashBlacklist.Entry> entries = CrashBlacklist.parse(
                "[{\"signature\":\"DEADBEEF\",\"reason\":\"uppercase\"}]");

        assertNull(CrashBlacklist.reasonFor(REPORT, entries));
        assertEquals("uppercase", CrashBlacklist.reasonFor("signature DEADBEEF\n", entries));
    }

    @Test
    public void firstSignatureLineWins() {
        List<CrashBlacklist.Entry> entries = CrashBlacklist.parse(
                "[{\"signature\":\"deadbeef\",\"reason\":\"first\"},"
                        + "{\"signature\":\"cafebabe\",\"reason\":\"second\"}]");

        assertEquals("first", CrashBlacklist.reasonFor(
                "signature deadbeef\nsignature cafebabe\n", entries));
    }

    @Test
    public void incompleteAndMalformedEntriesAreIgnored() {
        String json = "[null, 42, {\"signature\":\"\",\"reason\":\"empty sig\"},"
                + "{\"signature\":\"deadbeef\"},"
                + "{\"signature\":\"cafebabe\",\"reason\":\"valid\"}]";

        List<CrashBlacklist.Entry> entries = CrashBlacklist.parse(json);

        assertEquals(1, entries.size());
        assertEquals("cafebabe", entries.get(0).signature);
        assertTrue(CrashBlacklist.parse("not json").isEmpty());
        assertTrue(CrashBlacklist.parse("").isEmpty());
        assertTrue(CrashBlacklist.parse(null).isEmpty());
    }

    @Test
    public void nullInputsAreNotSuppressed() {
        List<CrashBlacklist.Entry> entries = Arrays.asList(
                new CrashBlacklist.Entry("deadbeef", "ignored"));

        assertNull(CrashBlacklist.reasonFor(null, entries));
        assertNull(CrashBlacklist.reasonFor(REPORT, Collections.<CrashBlacklist.Entry>emptyList()));
        assertNull(CrashBlacklist.reasonFor("signature \n", entries));
    }
}
