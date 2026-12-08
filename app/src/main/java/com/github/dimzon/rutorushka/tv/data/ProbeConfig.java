package com.github.dimzon.rutorushka.tv.data;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Parameters of the automatic mirror probe, loaded from probe_config.json on the
 * classpath. Missing or malformed config falls back to the current behaviour.
 */
public final class ProbeConfig {

    private static final String RESOURCE = "/probe_config.json";

    /**
     * Includes http-only mirrors on purpose. Their names are used as the SNI
     * against sibling mirror addresses, so the TLS request does not carry the
     * hostname the network filters on, while the response still has a rutor
     * certificate. Do not shorten this list to the https:// entries of
     * mirrors.json.
     */
    private static final List<String> DEFAULT_SNI =
            list("6tor.org", "rutor.lib", "rutor.is", "rutor.info");
    private static final List<String> DEFAULT_HTTP_HOSTS =
            list("6tor.org", "rutor.lib");
    private static final List<String> DEFAULT_ORDER =
            list("direct_tls", "kvn_tls", "plain_http");
    private static final List<String> DEFAULT_MARKERS =
            list("rutor", "<title>");
    private static final List<String> DEFAULT_CERT_HOSTS =
            list("rutor.is", "rutor.info", "rutor.lib", "6tor.org");
    private static final List<String> DEFAULT_EXCLUDED_HOSTS =
            list("cloudflare-dns.com", "dns.google");

    private static volatile ProbeConfig instance;

    private final List<String> sni;
    private final List<String> httpHosts;
    private final boolean useJsonIps;
    private final boolean useDnsIps;
    private final boolean useDohIps;
    private final List<String> order;
    private final int connectTimeoutMs;
    private final int probeTimeoutMs;
    private final int parallel;
    private final int totalDeadlineMs;
    private final List<String> markers;
    private final List<String> certSanWhitelist;
    private final boolean trustNonRutor;
    private final List<String> ipExcludeHosts;

    private ProbeConfig(JSONObject root) {
        sni = strings(root, "sni", DEFAULT_SNI);
        httpHosts = strings(root, "http_hosts", DEFAULT_HTTP_HOSTS);
        order = strings(root, "order", DEFAULT_ORDER);
        markers = strings(root, "markers", DEFAULT_MARKERS);

        JSONObject sources = root.optJSONObject("ip_sources");
        useJsonIps = sources == null || sources.optBoolean("json", true);
        useDnsIps = sources == null || sources.optBoolean("dns", true);
        useDohIps = sources == null || sources.optBoolean("doh", true);

        JSONObject limits = root.optJSONObject("limits");
        connectTimeoutMs = limits == null ? 8000
                : positive(limits, "connect_timeout_ms", 8000);
        probeTimeoutMs = limits == null ? 8000
                : positive(limits, "probe_timeout_ms", 8000);
        parallel = limits == null ? 8 : positive(limits, "parallel", 8);
        totalDeadlineMs = limits == null ? 30000
                : positive(limits, "total_deadline_ms", 30000);

        JSONObject trust = root.optJSONObject("trust");
        certSanWhitelist = trust == null ? DEFAULT_CERT_HOSTS
                : strings(trust, "cert_san_whitelist", DEFAULT_CERT_HOSTS);
        trustNonRutor = trust == null
                || "trust_all".equalsIgnoreCase(trust.optString("non_rutor", "trust_all"));
        ipExcludeHosts = strings(root, "ip_exclude_hosts", DEFAULT_EXCLUDED_HOSTS);
    }

    public static ProbeConfig get() {
        ProbeConfig created = instance;
        if (created != null) {
            return created;
        }
        synchronized (ProbeConfig.class) {
            if (instance == null) {
                instance = new ProbeConfig(read());
            }
            return instance;
        }
    }

    private static JSONObject read() {
        try (InputStream stream = ProbeConfig.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                return new JSONObject();
            }
            StringBuilder text = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    text.append(line);
                }
            }
            return new JSONObject(text.toString());
        } catch (Exception ignored) {
            return new JSONObject();
        }
    }

    public List<String> sni() {
        return sni;
    }

    public List<String> httpHosts() {
        return httpHosts;
    }

    public boolean useJsonIps() {
        return useJsonIps;
    }

    public boolean useDnsIps() {
        return useDnsIps;
    }

    public boolean useDohIps() {
        return useDohIps;
    }

    public List<String> order() {
        return order;
    }

    public int connectTimeoutMs() {
        return connectTimeoutMs;
    }

    public int probeTimeoutMs() {
        return probeTimeoutMs;
    }

    public int parallel() {
        return parallel;
    }

    public int totalDeadlineMs() {
        return totalDeadlineMs;
    }

    public List<String> markers() {
        return markers;
    }

    public List<String> certSanWhitelist() {
        return certSanWhitelist;
    }

    public boolean trustNonRutor() {
        return trustNonRutor;
    }

    public List<String> ipExcludeHosts() {
        return ipExcludeHosts;
    }

    private static List<String> strings(JSONObject object, String key,
                                        List<String> fallback) {
        JSONArray array = object.optJSONArray(key);
        if (array == null) {
            return fallback;
        }
        Set<String> unique = new LinkedHashSet<String>();
        for (int index = 0; index < array.length(); index++) {
            String value = array.optString(index, "").trim();
            if (!value.isEmpty()) {
                unique.add(value);
            }
        }
        return unique.isEmpty() ? fallback
                : Collections.unmodifiableList(new ArrayList<String>(unique));
    }

    private static int positive(JSONObject object, String key, int fallback) {
        int value = object.optInt(key, fallback);
        return value > 0 ? value : fallback;
    }

    private static List<String> list(String... values) {
        List<String> result = new ArrayList<String>();
        Collections.addAll(result, values);
        return Collections.unmodifiableList(result);
    }
}
