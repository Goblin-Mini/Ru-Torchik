package com.github.dimzon.rutorushka.tv.data;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CrashReporterTest {
    @Test
    public void subjectContainsAppVersionCodeAndSignature() {
        assertEquals("Rutorushka 1.1.3 (33) crash 1a2b3c4d",
                CrashReporter.subject("Rutorushka", "1.1.3", 33, "1a2b3c4d"));
    }

    @Test
    public void signatureIsEightLowercaseHexDigitsAndStable() {
        Throwable error = errorFromFirstMethod();
        String signature = CrashReporter.signature(error);

        assertTrue(signature.matches("[0-9a-f]{8}"));
        assertEquals(signature, CrashReporter.signature(error));
        assertFalse(signature.equals(CrashReporter.signature(errorFromSecondMethod())));
    }

    @Test
    public void wrapperSignatureUsesRootCause() {
        Throwable root = new NullPointerException("root");
        Throwable wrapper = new RuntimeException("Unable to start activity", root);

        assertEquals(CrashReporter.signature(root), CrashReporter.signature(wrapper));
    }

    @Test
    public void signatureIsReadFromReport() {
        assertEquals("1a2b3c4d", CrashReporter.signatureFromReport(
                "Thread: main\nsignature 1a2b3c4d\nException: java.lang.IllegalStateException\n"));
        assertEquals("1a2b3c4d", CrashReporter.signatureFromReport(
                "signature 1a2b3c4d\nsignature cafebabe\n"));
        assertEquals("unknown", CrashReporter.signatureFromReport("no signature here\n"));
        assertEquals("unknown", CrashReporter.signatureFromReport("signature \n"));
        assertEquals("unknown", CrashReporter.signatureFromReport(null));
    }

    private static Throwable errorFromFirstMethod() {
        return new IllegalStateException("first");
    }

    private static Throwable errorFromSecondMethod() {
        return new IllegalArgumentException("second");
    }
}
