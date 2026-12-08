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
 *
 * <p>Two things here are intentional and must not be "simplified":</p>
 * <ul>
 *   <li>The address pool is shared by every SNI and every HTTP host. An
 *   http-only mirror such as 6tor.org is still probed over TLS against a
 *   sibling mirror's address. The network sees the http-only name in the SNI
 *   while the shared server answers with a rutor certificate, which
 *   MirrorTrustManager accepts. This is what gets through networks that filter
 *   TLS by SNI.</li>
 *   <li>The stages run in parallel and the winner is picked by stage order,
 *   so the HTTP fallback is always in flight even when every TLS handshake
 *   hangs until its timeout.</li>
 * </ul>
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
        this.executor = Executors.newFixedThreadPool(Math.max(2, config.parallel()),
                runnable -> {
                    Thread thread = new Thread(runnable, "rutor-mirror-probe");
                    thread.setDaemon(true);
                    return thread;
                });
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
     *
     * All stages are probed in parallel over the same address pool. The winner
     * is chosen by stage order: a direct TLS success wins over KVN, and KVN
     * wins over plain HTTP. A higher-priority stage is only considered
     * exhausted once every one of its probes has completed without success,
     * so the HTTP fallback is always in flight from the start.
     */
    public Choice probe() {
        long deadline = System.nanoTime()
                + TimeUnit.MILLISECONDS.toNanos(config.totalDeadlineMs());
        List<InetAddress> ips = buildIpPool();
        if (ips.isEmpty()) {
            return null;
        }
        List<Stage> stages = new ArrayList<Stage>();
        for (String name : config.order()) {
            List<Callable<Choice>> stageProbes = probesFor(name, ips);
            if (!stageProbes.isEmpty()) {
                stages.add(new Stage(stageProbes));
            }
        }
        if (stages.isEmpty()) {
            return null;
        }
        try {
            ExecutorCompletionService<StageChoice> completion =
                    new ExecutorCompletionService<StageChoice>(executor);
            int submitted = 0;
            int longest = 0;
            for (Stage stage : stages) {
                submitted += stage.probes.size();
                longest = Math.max(longest, stage.probes.size());
            }
            // Interleave the stages so every stage is in flight from the start.
            for (int index = 0; index < longest; index++) {
                for (Stage stage : stages) {
                    if (index < stage.probes.size()) {
                        completion.submit(new StageProbe(stage, stage.probes.get(index)));
                    }
                }
            }
            int completed = 0;
            while (completed < submitted) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    break;
                }
                try {
                    Future<StageChoice> future =
                            completion.poll(remaining, TimeUnit.NANOSECONDS);
                    if (future == null) {
                        break;
                    }
                    completed++;
                    StageChoice result = future.get();
                    if (result != null) {
                        result.stage.pending--;
                        if (result.choice != null && result.stage.choice == null) {
                            result.stage.choice = result.choice;
                        }
                    }
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception exception) {
                    Log.w(TAG, "Probe task failed: " + exception);
                }
                Choice selected = selectByPriority(stages);
                if (selected != null) {
                    Log.i(TAG, "Selected " + selected);
                    return selected;
                }
            }
        } finally {
            executor.shutdownNow();
        }
        Choice fallback = firstCompletedChoice(stages);
        if (fallback != null) {
            Log.i(TAG, "Selected " + fallback);
        }
        return fallback;
    }

    /** Builds the probes of one stage over the whole shared address pool. */
    private List<Callable<Choice>> probesFor(String stage, List<InetAddress> ips) {
        List<Callable<Choice>> result = new ArrayList<Callable<Choice>>();
        if ("plain_http".equals(stage)) {
            for (String host : config.httpHosts()) {
                for (InetAddress ip : ips) {
                    result.add(new HttpProbe(host, ip));
                }
            }
        } else if ("direct_tls".equals(stage) || "kvn_tls".equals(stage)) {
            boolean kvn = "kvn_tls".equals(stage);
            // Keep http-only mirrors in this list and keep using the shared
            // pool: https://6tor.org sent to a rutor.info address changes the
            // SNI while the response still carries a rutor certificate. That
            // mismatch is the whole point; do not probe each SNI only against
            // its own resolved addresses.
            for (String sni : config.sni()) {
                for (InetAddress ip : ips) {
                    result.add(new TlsProbe(sni, ip, kvn));
                }
            }
        }
        return result;
    }

    /** Highest-priority success, or null while a higher-priority stage may still win. */
    private static Choice selectByPriority(List<Stage> stages) {
        for (Stage stage : stages) {
            if (stage.choice != null) {
                return stage.choice;
            }
            if (stage.pending > 0) {
                return null;
            }
        }
        return null;
    }

    /** Deadline fallback: the best already-known success, pending probes are cut off. */
    private static Choice firstCompletedChoice(List<Stage> stages) {
        for (Stage stage : stages) {
            if (stage.choice != null) {
                return stage.choice;
            }
        }
        return null;
    }

    /** One stage and its outstanding probes. */
    private static final class Stage {
        private final List<Callable<Choice>> probes;
        private int pending;
        private Choice choice;

        Stage(List<Callable<Choice>> probes) {
            this.probes = probes;
            this.pending = probes.size();
        }
    }

    private static final class StageChoice {
        private final Stage stage;
        private final Choice choice;

        StageChoice(Stage stage, Choice choice) {
            this.stage = stage;
            this.choice = choice;
        }
    }

    private static final class StageProbe implements Callable<StageChoice> {
        private final Stage stage;
        private final Callable<Choice> delegate;

        StageProbe(Stage stage, Callable<Choice> delegate) {
            this.stage = stage;
            this.delegate = delegate;
        }

        @Override
        public StageChoice call() {
            try {
                return new StageChoice(stage, delegate.call());
            } catch (Exception exception) {
                Log.w(TAG, "Probe task failed: " + exception);
                return new StageChoice(stage, null);
            }
        }
    }

    /**
     * One shared pool on purpose: every SNI and every HTTP host is tried
     * against every address, including addresses resolved for sibling mirrors.
     * A per-host split looks cleaner but silently disables the cross-name TLS
     * probe described in the class comment.
     */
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
        // Markers are configured as markup (for example "<title>"), which never
        // appears in document.text(); check the serialized document instead.
        String content = document.outerHtml().toLowerCase();
        for (String marker : config.markers()) {
            if (!content.contains(marker.toLowerCase())) {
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
