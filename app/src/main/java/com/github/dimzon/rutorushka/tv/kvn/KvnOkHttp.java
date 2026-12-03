package com.github.dimzon.rutorushka.tv.kvn;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import okhttp3.Dns;
import okhttp3.OkHttpClient;

/**
 * Entry point for embedding the KVN technique into OkHttp.
 *
 * Usage:
 *   OkHttpClient.Builder builder = new OkHttpClient.Builder();
 *   KvnOkHttp.install(builder, Arrays.asList("rutor.is"));
 *   OkHttpClient client = builder.build();
 *
 * With no host list, every TLS connection made by this client is fragmented.
 */
public final class KvnOkHttp {

    private KvnOkHttp() {
    }

    public static void install(OkHttpClient.Builder builder) {
        install(builder, null);
    }

    public static void install(OkHttpClient.Builder builder, Collection<String> hosts) {
        install(builder, null, hosts);
    }

    /**
     * Installs DoH resolution and ClientHello fragmentation. Non-target hosts are
     * delegated to {@code fallback}, which lets an application keep its own DNS
     * provider (pins, custom resolvers, and so on).
     */
    public static void install(OkHttpClient.Builder builder, Dns fallback,
                               Collection<String> hosts) {
        Set<String> hostSet = null;
        if (hosts != null && !hosts.isEmpty()) {
            hostSet = new HashSet<String>();
            hostSet.addAll(hosts);
        }

        TargetIps targets = new TargetIps();
        builder.dns(new DohDns(targets, hostSet, fallback));

        FragmentPolicy policy = hostSet == null ? null : targets;
        builder.socketFactory(new FragmentingSocketFactory(policy));
    }
}
