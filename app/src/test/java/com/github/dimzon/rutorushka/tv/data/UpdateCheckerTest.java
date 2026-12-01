package com.github.dimzon.rutorushka.tv.data;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UpdateCheckerTest {
    @Test
    public void detectsNewerVersions() {
        assertTrue(UpdateChecker.isNewerVersion("0.2.0", "0.1.9"));
        assertTrue(UpdateChecker.isNewerVersion("v1.0.0", "0.9.9"));
        assertTrue(UpdateChecker.isNewerVersion("0.1.10", "0.1.9"));
        assertTrue(UpdateChecker.isNewerVersion("2", "1.9.9"));
    }

    @Test
    public void treatsEqualAndOlderVersionsAsCurrent() {
        assertFalse(UpdateChecker.isNewerVersion("0.1.0", "0.1.0"));
        assertFalse(UpdateChecker.isNewerVersion("v0.1.0", "0.1.0"));
        assertFalse(UpdateChecker.isNewerVersion("0.1.0", "0.2.0"));
        assertFalse(UpdateChecker.isNewerVersion("", "0.1.0"));
        assertFalse(UpdateChecker.isNewerVersion(null, "0.1.0"));
    }

    @Test
    public void ignoresPreReleaseSuffixForComparison() {
        assertFalse(UpdateChecker.isNewerVersion("0.1.0-beta", "0.1.0"));
        assertTrue(UpdateChecker.isNewerVersion("0.2.0-rc1", "0.1.9"));
    }
}
