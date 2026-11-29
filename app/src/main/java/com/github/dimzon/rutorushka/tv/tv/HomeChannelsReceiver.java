package com.github.dimzon.rutorushka.tv.tv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.tvprovider.media.tv.TvContractCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;

/** Refreshes TV home rows after boot and Android TV provider requests. */
public final class HomeChannelsReceiver extends BroadcastReceiver {
    public static final String ACTION_BOOT_COMPLETED = Intent.ACTION_BOOT_COMPLETED;
    public static final String ACTION_INITIALIZE_PROGRAMS =
            TvContractCompat.ACTION_INITIALIZE_PROGRAMS;
    public static final String ACTION_PREVIEW_PROGRAM_BROWSABLE_DISABLED =
            TvContractCompat.ACTION_PREVIEW_PROGRAM_BROWSABLE_DISABLED;
    public static final String ACTION_WATCH_NEXT_PROGRAM_BROWSABLE_DISABLED =
            TvContractCompat.ACTION_WATCH_NEXT_PROGRAM_BROWSABLE_DISABLED;

    private static final String TAG = "RutorushkaHomeChannels";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(
            new ThreadFactory() {
                @Override
                public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "RutorushkaHomeChannelsReceiver");
                    thread.setDaemon(true);
                    return thread;
                }
            });

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !isSupportedAction(intent.getAction())) {
            return;
        }

        final Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        final BroadcastReceiver.PendingResult pendingResult = goAsync();
        try {
            EXECUTOR.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        new HomeChannelsManager(appContext).syncLocalChannels();
                    } catch (RuntimeException exception) {
                        Log.w(TAG, "Unable to refresh Android TV home rows", exception);
                    } finally {
                        if (pendingResult != null) {
                            pendingResult.finish();
                        }
                    }
                }
            });
        } catch (RejectedExecutionException exception) {
            Log.w(TAG, "Android TV home refresh was rejected", exception);
            if (pendingResult != null) {
                pendingResult.finish();
            }
        }
    }

    private static boolean isSupportedAction(String action) {
        return ACTION_BOOT_COMPLETED.equals(action)
                || ACTION_INITIALIZE_PROGRAMS.equals(action)
                || ACTION_PREVIEW_PROGRAM_BROWSABLE_DISABLED.equals(action)
                || ACTION_WATCH_NEXT_PROGRAM_BROWSABLE_DISABLED.equals(action);
    }
}
