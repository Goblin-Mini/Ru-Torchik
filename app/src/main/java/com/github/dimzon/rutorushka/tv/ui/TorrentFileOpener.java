package com.github.dimzon.rutorushka.tv.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.github.dimzon.rutorushka.tv.data.RutorRequestFactory;
import com.github.dimzon.rutorushka.tv.utils.Constants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.Request;
import okhttp3.Response;

/** Downloads a real .torrent file and shares it with a compatible installed app. */
final class TorrentFileOpener {
    private static final long MAX_TORRENT_BYTES = 10L * 1024 * 1024;

    private TorrentFileOpener() {}

    static Uri download(Context context, long torrentId, String referrer) throws IOException {
        if (torrentId <= 0) throw new IOException("Invalid torrent id");
        String url = "https://d.rutor.info/download/" + torrentId;
        Request request = new Request.Builder().url(url)
                .header("User-Agent", Constants.USER_AGENT)
                .header("Referer", referrer).build();
        File directory = new File(context.getCacheDir(), "torrents");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Cannot create torrent cache");
        }
        File target = new File(directory, torrentId + ".torrent");
        File temp = new File(directory, torrentId + ".tmp");
        try {
            try (Response response = RutorRequestFactory.get()
                    .newCall(request, Constants.DIRECT_TIMEOUT_MS, null, null).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new IOException("HTTP " + response.code());
                }
                long length = response.body().contentLength();
                if (length > MAX_TORRENT_BYTES) throw new IOException("Torrent file too large");
                try (InputStream input = response.body().byteStream();
                     FileOutputStream output = new FileOutputStream(temp)) {
                    int first = input.read();
                    if (first != 'd') throw new IOException("Invalid torrent file");
                    output.write(first);
                    byte[] buffer = new byte[8192];
                    long total = 1;
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        if (total > MAX_TORRENT_BYTES) {
                            throw new IOException("Torrent file too large");
                        }
                        output.write(buffer, 0, count);
                    }
                }
            }
            if (target.exists() && !target.delete()) throw new IOException("Cannot replace torrent");
            if (!temp.renameTo(target)) throw new IOException("Cannot save torrent");
        } finally {
            if (temp.exists()) temp.delete();
        }
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", target);
    }

    static Intent openIntent(Uri uri) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/x-bittorrent");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(intent, null);
    }
}
