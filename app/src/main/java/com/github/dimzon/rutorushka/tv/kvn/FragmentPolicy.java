package com.github.dimzon.rutorushka.tv.kvn;

import java.net.InetAddress;

/** Decides whether a given connection needs ClientHello fragmentation. */
public interface FragmentPolicy {
    boolean shouldFragment(InetAddress remoteAddress);
}
