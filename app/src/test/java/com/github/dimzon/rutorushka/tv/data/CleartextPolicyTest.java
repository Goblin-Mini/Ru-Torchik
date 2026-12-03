package com.github.dimzon.rutorushka.tv.data;

import okhttp3.Dns;

import org.junit.Test;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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

    @Test
    public void pinnedDnsAddressComesFirstAndKeepsDelegateFallback() throws Exception {
        final List<InetAddress> delegateAddresses = Arrays.asList(
                InetAddress.getByName("192.0.2.1"), InetAddress.getByName("192.0.2.2"));
        Dns delegate = hostname -> delegateAddresses;
        InetAddress pinned = InetAddress.getByName("198.51.100.7");
        Map<String, List<InetAddress>> pins = new HashMap<String, List<InetAddress>>();
        pins.put("rutor.info", Collections.singletonList(pinned));
        Dns dns = NetworkClient.withPins(delegate, pins);

        List<InetAddress> resolved = dns.lookup("RUTOR.INFO");

        assertEquals(pinned, resolved.get(0));
        assertEquals(delegateAddresses, resolved.subList(1, resolved.size()));
        assertEquals(delegateAddresses, dns.lookup("other.org"));
    }
}
