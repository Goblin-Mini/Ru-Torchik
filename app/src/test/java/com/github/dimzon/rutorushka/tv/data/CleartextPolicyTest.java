package com.github.dimzon.rutorushka.tv.data;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CleartextPolicyTest {
    @Test
    public void onlyHttpMirrorsGrantCleartext() {
        Set<String> hosts = NetworkClient.cleartextHosts(Arrays.asList(
                "https://rutor.info", "http://rutor.info", "https://rutor.is",
                "http://rutor.lib", "http://6tor.org"));

        assertEquals(new HashSet<String>(Arrays.asList(
                "rutor.info", "rutor.lib", "6tor.org")), hosts);
    }

    @Test
    public void allowedHostsMatchSubdomainsButNotLookalikes() {
        Set<String> hosts = NetworkClient.cleartextHosts(
                Collections.singletonList("http://6tor.org"));

        assertTrue(NetworkClient.isCleartextHostAllowed("6tor.org", hosts));
        assertTrue(NetworkClient.isCleartextHostAllowed("WWW.6tor.org", hosts));
        assertFalse(NetworkClient.isCleartextHostAllowed("evil6tor.org", hosts));
        assertFalse(NetworkClient.isCleartextHostAllowed("other.org", hosts));
    }
}
