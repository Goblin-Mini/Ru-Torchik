package com.github.dimzon.rutorushka.tv.data;

import android.util.Log;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Request;
import okhttp3.Response;
import okio.Timeout;

/**
 * Executes requests through the active strategy and silently promotes to the
 * fallback one after the first direct failure. Every later request uses the
 * promoted strategy, so the switch is invisible to the UI and to callers.
 */
public final class RutorRequestExecutor {

    private static final String TAG = "RutorRequests";

    private final RequestStrategy primary;
    private final RequestStrategy fallback;
    private volatile RequestStrategy current;

    RutorRequestExecutor(RequestStrategy primary, RequestStrategy fallback) {
        this.primary = primary;
        this.fallback = fallback;
        this.current = primary;
    }

    public Call newCall(Request request, int timeoutMs) {
        return newCall(request, timeoutMs, null, null);
    }

    public Call newCall(Request request, int timeoutMs, String pinnedHost, InetAddress address) {
        return new SwitchingCall(request, timeoutMs, pinnedHost, address);
    }

    public String currentStrategy() {
        return current.name();
    }

    /** Explicitly promotes the shared executor after a KVN-only probe succeeds. */
    public void promoteToFallback() {
        promoteFallback();
    }

    private static boolean isUnreachable(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < 6; depth++) {
            String detail = String.valueOf(current.getMessage());
            if (detail.contains("ENETUNREACH") || detail.contains("Network is unreachable")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private synchronized void promoteFallback() {
        if (current == primary) {
            current = fallback;
            Log.i(TAG, "Request strategy switched to " + fallback.name());
        }
    }

    private final class SwitchingCall implements Call {
        private final Request request;
        private final int timeoutMs;
        private final String pinnedHost;
        private final InetAddress address;
        private volatile RequestStrategy strategy;
        private volatile Call delegate;

        SwitchingCall(Request request, int timeoutMs, String pinnedHost, InetAddress address) {
            this.request = request;
            this.timeoutMs = timeoutMs;
            this.pinnedHost = pinnedHost;
            this.address = address;
            this.strategy = current;
            this.delegate = strategy.newCall(request, timeoutMs, pinnedHost, address);
        }

        @Override
        public Response execute() throws IOException {
            Call call = delegate;
            try {
                return call.execute();
            } catch (IOException exception) {
                RequestStrategy used = strategy;
                if (used != primary) {
                    throw exception;
                }
                if (exception instanceof ConnectException && isUnreachable(exception)) {
                    // A mirror without IPv6 is not a reason to abandon the direct path.
                    throw exception;
                }
                promoteFallback();
                RequestStrategy next = current;
                if (next == used) {
                    throw exception;
                }
                strategy = next;
                call = next.newCall(request, timeoutMs, pinnedHost, address);
                delegate = call;
                return call.execute();
            }
        }

        @Override
        public void enqueue(Callback responseCallback) {
            delegate.enqueue(responseCallback);
        }

        @Override
        public void cancel() {
            Call call = delegate;
            if (call != null) {
                call.cancel();
            }
        }

        @Override
        public boolean isExecuted() {
            return delegate.isExecuted();
        }

        @Override
        public boolean isCanceled() {
            return delegate.isCanceled();
        }

        @Override
        public Timeout timeout() {
            return delegate.timeout();
        }

        @Override
        public Request request() {
            return request;
        }

        @Override
        public Call clone() {
            return new SwitchingCall(request, timeoutMs, pinnedHost, address);
        }
    }
}
