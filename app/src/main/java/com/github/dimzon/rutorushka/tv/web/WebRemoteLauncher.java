package com.github.dimzon.rutorushka.tv.web;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import com.github.dimzon.rutorushka.tv.data.TorrentItem;
import com.github.dimzon.rutorushka.tv.ui.DetailsActivity;

/** Starts TV-side playback through the same details flow as the watch button. */
public final class WebRemoteLauncher {
    private static final String TAG = "RutorushkaWebRemote";

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public WebRemoteLauncher(Context context) {
        this.context = context.getApplicationContext();
    }

    public void launch(TorrentItem item) {
        if (item == null || item.getTorrentId() <= 0) {
            return;
        }
        handler.post(() -> {
            Intent intent = DetailsActivity.createIntent(context, item, false);
            intent.putExtra(DetailsActivity.EXTRA_AUTOPLAY, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            try {
                context.startActivity(intent);
            } catch (Exception exception) {
                Log.e(TAG, "Playback launch failed", exception);
            }
        });
    }
}
