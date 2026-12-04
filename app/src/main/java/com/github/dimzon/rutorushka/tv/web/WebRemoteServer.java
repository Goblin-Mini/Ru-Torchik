package com.github.dimzon.rutorushka.tv.web;

import android.content.Context;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.Locale;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.Response.Status;

/** Local HTTP server that serves the phone remote under a token-prefixed path. */
public final class WebRemoteServer extends NanoHTTPD {
    public static final int PORT = 61616;

    private static volatile WebRemoteServer instance;

    private final Context context;
    private final WebApi api;
    private volatile String lastError;
    private volatile String localAddress;

    private WebRemoteServer(Context context) {
        super("0.0.0.0", PORT);
        this.context = context.getApplicationContext();
        this.api = new WebApi(this.context);
    }

    public static WebRemoteServer get(Context context) {
        WebRemoteServer result = instance;
        if (result == null) {
            synchronized (WebRemoteServer.class) {
                result = instance;
                if (result == null) {
                    result = new WebRemoteServer(context);
                    instance = result;
                }
            }
        }
        return result;
    }

    public void startIfEnabled() {
        if (WebRemoteSettings.isEnabled(context)) {
            start();
        }
    }

    public void setEnabled(boolean enabled) {
        WebRemoteSettings.setEnabled(context, enabled);
        if (enabled) {
            start();
        } else {
            stop();
        }
    }

    @Override
    public void start() {
        if (isAlive()) {
            return;
        }
        localAddress = findLanAddress();
        if (localAddress == null) {
            lastError = "no_network";
            return;
        }
        try {
            start(5000, true);
            lastError = null;
        } catch (IOException exception) {
            lastError = "bind_failed";
        }
    }

    @Override
    public void stop() {
        super.stop();
        lastError = null;
    }

    public boolean isRunning() {
        return isAlive();
    }

    public String getLastError() {
        return lastError;
    }

    public String getLocalAddress() {
        return localAddress == null ? findLanAddress() : localAddress;
    }

    public String getUrl() {
        String address = getLocalAddress();
        if (address == null) {
            return null;
        }
        return "http://" + address + ":" + PORT + "/" + WebRemoteSettings.getToken(context) + "/";
    }

    @Override
    public Response serve(IHTTPSession session) {
        String path = pathWithinToken(session.getUri(), WebRemoteSettings.getToken(context));
        if (path == null) {
            return NanoHTTPD.newFixedLengthResponse(Status.NOT_FOUND,
                    "text/plain; charset=utf-8", "Not found");
        }
        return noStore(api.handle(path, session));
    }

    /** Returns the path after the token root, or null when the token does not match. */
    static String pathWithinToken(String uri, String token) {
        if (uri == null || token == null) {
            return null;
        }
        String root = "/" + token;
        if (root.equals(uri)) {
            return "";
        }
        if (uri.startsWith(root + "/")) {
            return uri.substring(root.length() + 1);
        }
        return null;
    }

    static Response noStore(Response response) {
        response.addHeader("Cache-Control", "no-store");
        response.addHeader("Pragma", "no-cache");
        return response;
    }

    /** Picks a LAN IPv4 address; Wi-Fi and Ethernet interfaces win over VPN-style ones. */
    static String findLanAddress() {
        String siteLocal = null;
        String other = null;
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return null;
            }
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback()
                        || networkInterface.isVirtual()) {
                    continue;
                }
                String name = networkInterface.getName().toLowerCase(Locale.US);
                boolean preferred = name.startsWith("wlan") || name.startsWith("eth")
                        || name.startsWith("en");
                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (!(address instanceof Inet4Address) || address.isLoopbackAddress()) {
                        continue;
                    }
                    String host = address.getHostAddress();
                    if (address.isSiteLocalAddress()) {
                        if (preferred) {
                            return host;
                        }
                        if (siteLocal == null) {
                            siteLocal = host;
                        }
                    } else if (other == null) {
                        other = host;
                    }
                }
            }
        } catch (SocketException ignored) {
            return null;
        }
        return siteLocal != null ? siteLocal : other;
    }
}
