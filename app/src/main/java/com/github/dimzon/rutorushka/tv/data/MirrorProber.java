package com.github.dimzon.rutorushka.tv.data;

import android.util.Log;

import com.github.dimzon.rutorushka.tv.kvn.DohResolver;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Automatic mirror discovery: tries the direct TLS path, then the KVN fallback,
 * then plain HTTP as a last resort. All knobs live in ProbeConfig on the
 * classpath. Nothing here is user-visible; the winning pair is cached.
 */
public final class MirrorProber {

    private static final String TAG = "RutorMirrors";
    private static final String PROBE_PATH = "/browse/0/1/0/2";

    private final NetworkClient client;
    private final ProbeConfig config;
    private final ExecutorService executor;

    public MirrorProber(NetworkClient client) {
        this.client = client;
        this.config = ProbeConfig.get();
        this.executor = Executors.newFixedThreadPool(Math.max(2, config.parallel()));
    }

    /** Result of one successful probe. */
    public static final class Choice {
        public final String baseUrl;
        public final InetAddress address;
        public final String stage;
        public final String host;

        Choice(String baseUrl, InetAddress address, String stage, String host) {
            this.baseUrl = baseUrl;
            this.address = address;
            this.stage = stage;
            this.host = host;
        }

        @Override
        public String toString() {
            return stage + " " + baseUrl + (address == null ? "" : " [" + address + "]");
        }
    }

    /**
     * Returns the first working mirror, or null when all stages failed. The
     * caller must run this off the UI thread.
     */
    public Choice probe() {
        long deadline = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(config.totalDeadlineMs());
        List<InetAddress> ips = buildIpPool();
        if (ips.isEmpty()) {
            return null;
        }
        for (String stage : config.order()) {
            if (System.nanoTime() >= deadline) {
                break;
            }
            Choice choice = runStage(stage, ips, deadline);
            if (choice != null) {
                Log.i(TAG, "Selected " + choice);
                return choice;
            }
        }
        return null;
    }

    private Choice runStage(String stage, List<InetAddress> ips, long deadline) {
        if ("plain_http".equals(stage)) {
            return probeHttp(ips, deadline);
        }
        boolean kvn = "kvn_tls".equals(stage);
        if (!"direct_tls".equals(stage) && !kvn) {
            return null;
        }
        for (String sni : config.sni()) {
            if (System.nanoTime() >= deadline) {
                break;
            }
            Choice choice = probeSni(sni, ips, kvn, deadline);
            if (choice != null) {
                return choice;
            }
        }
        return null;
    }

    private Choice probeSni(String sni, List<InetAddress> ips, boolean kvn,
                            long deadline) {
        ExecutorCompletionService<Choice> completion =
                new ExecutorCompletionService<Choice>(executor);
        int submitted = 0;
        for (InetAddress ip : ips) {
            if (System.nanoTime() >= deadline) {
                break;
            }
            completion.submit(new TlsProbe(sni, ip, kvn));
            submitted++;
        }
        return collect(completion, submitted, deadline);
    }

    private Choice probeHttp(List<InetAddress> ips, long deadline) {
        for (String host : config.httpHosts()) {
            if (System.nanoTime() >= deadline) {
                break;
            }
            ExecutorCompletionService<Choice> completion =
                    new ExecutorCompletionService<Choice>(executor);
            int submitted = 0;
            for (InetAddress ip : ips) {
                if (System.nanoTime() >= deadline) {
                    break;
                }
                completion.submit(new HttpProbe(host, ip));
                submitted++;
            }
            Choice choice = collect(completion, submitted, deadline);
            if (choice != null) {
                return choice;
            }
        }
        return null;
    }

    private Choice collect(ExecutorCompletionService<Choice> completion, int count,
                           long deadline) {
        for (int index = 0; index < count; index++) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                break;
            }
            try {
                Future<Choice> future = completion.poll(remaining, TimeUnit.NANOSECONDS);
                if (future == null) {
                    break;
                }
                Choice choice = future.get();
                if (choice != null) {
                    return choice;
                }
            } catch (Exception exception) {
                Log.w(TAG, "Probe task failed: " + exception);
            }
        }
        return null;
    }

    private List<InetAddress> buildIpPool() {
        Set<InetAddress> unique = new LinkedHashSet<InetAddress>();
        if (config.useJsonIps()) {
            for (InetAddress address : KnownIps.mirrorAddresses()) {
                unique.add(address);
            }
        }
        if (config.useDnsIps()) {
            for (String sni : config.sni()) {
                addResolved(unique, sni);
            }
        }
        if (config.useDohIps()) {
            DohResolver resolver = new DohResolver(client.appContext());
            for (String sni : config.sni()) {
                try {
                    unique.addAll(resolver.resolve(sni));
                } catch (Exception ignored) {
                    // DoH is best-effort; other sources may still supply addresses.
                }
            }
        }
        List<InetAddress> ipv4 = new ArrayList<InetAddress>();
        List<InetAddress> other = new ArrayList<InetAddress>();
        for (InetAddress address : unique) {
            (address instanceof Inet4Address ? ipv4 : other).add(address);
        }
        ipv4.addAll(other);
        return Collections.unmodifiableList(ipv4);
    }

    private void addResolved(Set<InetAddress> pool, String host) {
        try {
            pool.addAll(client.resolveHost(host));
        } catch (UnknownHostException ignored) {
            // The static and DoH lists may still know this host.
        }
    }

    private boolean isCatalog(Response response) throws IOException {
        if (!response.isSuccessful()) {
            return false;
        }
        ResponseBody body = response.body();
        if (body == null) {
            return false;
        }
        Document document = Jsoup.parse(body.byteStream(), null,
                response.request().url().toString());
        if (RutorParser.isRutorCatalogDocument(document)) {
            return true;
        }
        String text = document.text().toLowerCase();
        for (String marker : config.markers()) {
            if (!text.contains(marker.toLowerCase())) {
                return false;
            }
        }
        return true;
    }

    private final class TlsProbe implements Callable<Choice> {
        private final String sni;
        private final InetAddress address;
        private final boolean kvn;

        TlsProbe(String sni, InetAddress address, boolean kvn) {
            this.sni = sni;
            this.address = address;
            this.kvn = kvn;
        }

        @Override
        public Choice call() {
            String url = "https://" + sni + PROBE_PATH;
            try {
                Request request = new Request.Builder().url(url).get().build();
                Call call = kvn
                        ? RutorRequestFactory.kvnOnly().newCall(
                                request, config.probeTimeoutMs(), sni, address)
                        : RutorRequestFactory.get().newCall(
                                request, config.probeTimeoutMs(), sni, address);
                try (Response response = call.execute()) {
                    if (isCatalog(response)) {
                        return new Choice("https://" + sni, address,
                                kvn ? "kvn_tls" : "direct_tls", sni);
                    }
                }
            } catch (Exception exception) {
                Log.d(TAG, "TLS probe failed " + sni + " [" + address + "]: " + exception);
            }
            return null;
        }
    }

    private final class HttpProbe implements Callable<Choice> {
        private final String host;
        private final InetAddress address;

        HttpProbe(String host, InetAddress address) {
            this.host = host;
            this.address = address;
        }

        @Override
        public Choice call() {
            String url = "http://" + host + PROBE_PATH;
            try {
                Request request = new Request.Builder().url(url).get().build();
                Call call = RutorRequestFactory.get().newCall(
                        request, config.probeTimeoutMs(), host, address);
                try (Response response = call.execute()) {
                    if (isCatalog(response)) {
                        return new Choice("http://" + host, address, "plain_http", host);
                    }
                }
            } catch (Exception exception) {
                Log.d(TAG, "HTTP probe failed " + host + " [" + address + "]: " + exception);
            }
            return null;
        }
    }
}
