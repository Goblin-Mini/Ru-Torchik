package com.github.dimzon.rutorushka.tv.kvn;

import android.content.Context;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Set;
import okhttp3.Dns;

/** OkHttp Dns adapter that resolves through DoH and remembers target IPs. */
public class DohDns implements Dns {

    private final DohResolver resolver;
    private final TargetIps targets;
    private final Set<String> hosts;
    private final Dns fallback;

    public DohDns(TargetIps targets, Set<String> hosts) {
        this(targets, hosts, null, null);
    }

    public DohDns(TargetIps targets, Set<String> hosts, Dns fallback) {
        this(targets, hosts, fallback, null);
    }

    public DohDns(TargetIps targets, Set<String> hosts, Dns fallback, Context context) {
        this.targets = targets;
        this.hosts = hosts;
        this.fallback = fallback;
        this.resolver = new DohResolver(context);
    }

    @Override
    public List<InetAddress> lookup(String hostname) throws UnknownHostException {
        boolean target = targets != null && hosts != null && contains(hosts, hostname);
        if (!target && fallback != null) {
            return fallback.lookup(hostname);
        }
        List<InetAddress> addresses = resolver.resolve(hostname);
        if (addresses.isEmpty() && fallback != null) {
            addresses = fallback.lookup(hostname);
        }
        if (addresses.isEmpty()) {
            throw new UnknownHostException(hostname);
        }
        if (target) {
            for (int i = 0; i < addresses.size(); i++) {
                targets.add(addresses.get(i));
            }
        }
        return addresses;
    }

    private static boolean contains(Set<String> hosts, String hostname) {
        for (String host : hosts) {
            if (host.equalsIgnoreCase(hostname)) {
                return true;
            }
        }
        return false;
    }
}
