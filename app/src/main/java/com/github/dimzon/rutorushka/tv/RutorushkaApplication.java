package com.github.dimzon.rutorushka.tv;

import android.app.Application;
import android.os.Build;
import android.os.DeadObjectException;

import com.github.dimzon.rutorushka.tv.data.CrashReporter;
import com.github.dimzon.rutorushka.tv.data.NetworkClient;
import com.github.dimzon.rutorushka.tv.ui.AppearanceState;
import com.github.dimzon.rutorushka.tv.web.WebRemoteServer;

import java.util.concurrent.TimeoutException;

/** Installs process-wide crash capture before activities and TV providers start. */
public final class RutorushkaApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppearanceState.INSTANCE.initialize(this);
        NetworkClient.initialize(this);
        WebRemoteServer.get(this).startIfEnabled();
        setupGlobalExceptionHandler();
        CrashReporter.uploadPendingAsync(this);
    }

    private void setupGlobalExceptionHandler() {
        Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
        if (defaultHandler == null) {
            return;
        }

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            if (isFinalizerWatchdogTimeout(thread, throwable)) {
                return;
            }
            if (!isSystemDead(throwable)) {
                CrashReporter.save(RutorushkaApplication.this, thread, throwable);
            }
            defaultHandler.uncaughtException(thread, throwable);
        });
    }

    private static boolean isFinalizerWatchdogTimeout(Thread thread, Throwable throwable) {
        return "FinalizerWatchdogDaemon".equals(thread.getName())
                && throwable instanceof TimeoutException;
    }

    private static boolean isSystemDead(Throwable throwable) {
        Throwable cause = throwable;
        for (int depth = 0; cause != null && depth < 10; depth++) {
            if (cause instanceof DeadObjectException
                    || "android.os.DeadSystemException".equals(cause.getClass().getName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
