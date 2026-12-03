package com.github.dimzon.rutorushka.tv.kvn;

import java.net.InetAddress;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * IPs that were resolved for explicitly listed hosts. Filled by DohDns and
 * consulted by the socket factory, so only the configured hosts are mangled.
 */
public final class TargetIps implements FragmentPolicy {

    private final Set<String> ips = Collections.synchronizedSet(new HashSet<String>());

    public void add(InetAddress address) {
        if (address != null) {
            ips.add(address.getHostAddress());
        }
    }

    public boolean isEmpty() {
        return ips.isEmpty();
    }

    @Override
    public boolean shouldFragment(InetAddress remoteAddress) {
        return remoteAddress != null && ips.contains(remoteAddress.getHostAddress());
    }
}
