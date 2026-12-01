package com.github.dimzon.rutorushka.tv.data;

import android.content.Context;

import androidx.annotation.Keep;
import androidx.annotation.Nullable;

import com.github.dimzon.rutorushka.tv.BuildConfig;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Checks the public GitHub release channel and downloads the APK through the shared
 * {@link NetworkClient}, so the configured DNS, proxy and TLS settings apply.
 */
public final class UpdateChecker {
    public static final String REPOSITORY_URL = "https://github.com/dimzon/Ru-Torchik";

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/dimzon/Ru-Torchik/releases/latest";
    private static final int CHECK_TIMEOUT_MS = 30_000;
    private static final int DOWNLOAD_TIMEOUT_MS = 180_000;
    private static final Gson GSON = new Gson();

    public interface ProgressListener {
        void onProgress(int percent);
    }

    public static final class UpdateInfo {
        private final String versionName;
        private final String apkUrl;
        private final String releaseUrl;
        private final long sizeBytes;

        UpdateInfo(String versionName, String apkUrl, String releaseUrl, long sizeBytes) {
            this.versionName = versionName;
            this.apkUrl = apkUrl;
            this.releaseUrl = releaseUrl;
            this.sizeBytes = sizeBytes;
        }

        public String getVersionName() {
            return versionName;
        }

        public String getApkUrl() {
            return apkUrl;
        }

        public String getReleaseUrl() {
            return releaseUrl;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }
    }

    @Keep
    static final class GitHubRelease {
        @SerializedName("tag_name")
        String tagName;
        @SerializedName("html_url")
        String releaseUrl;
        @SerializedName("assets")
        List<GitHubAsset> assets;
    }

    @Keep
    static final class GitHubAsset {
        @SerializedName("name")
        String name;
        @SerializedName("browser_download_url")
        String downloadUrl;
        @SerializedName("size")
        long size;
    }

    private UpdateChecker() {
    }

    /** Returns the newer release or {@code null} when the installed version is up to date. */
    @Nullable
    public static UpdateInfo check(Context context, String currentVersion) throws IOException {
        Request request = new Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "Ru-Torchik/" + currentVersion)
                .build();
        try (Response response = NetworkClient.getInstance(context)
                .newCall(request, CHECK_TIMEOUT_MS).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("empty response");
            }
            GitHubRelease release = GSON.fromJson(body.charStream(), GitHubRelease.class);
            if (release == null || release.tagName == null || release.assets == null) {
                throw new IOException("invalid release");
            }
            String remoteVersion = normalizeVersion(release.tagName);
            if (!isNewerVersion(remoteVersion, currentVersion)) {
                return null;
            }
            GitHubAsset apk = findApk(release.assets);
            if (apk == null || apk.downloadUrl == null) {
                throw new IOException("APK asset is missing");
            }
            String releaseUrl = release.releaseUrl == null
                    ? REPOSITORY_URL : release.releaseUrl;
            return new UpdateInfo(remoteVersion, apk.downloadUrl, releaseUrl, apk.size);
        }
    }

    /** Downloads the update APK into the private cache used by the FileProvider. */
    public static File download(Context context, UpdateInfo info,
                                @Nullable ProgressListener listener) throws IOException {
        File directory = new File(context.getCacheDir(), "updates");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("cannot create update directory");
        }
        String safeVersion = info.getVersionName().replaceAll("[^A-Za-z0-9._-]", "_");
        File target = new File(directory, "Ru-Torchik-" + safeVersion + ".apk");
        File temporary = new File(directory, target.getName() + ".part");
        if (temporary.exists() && !temporary.delete()) {
            throw new IOException("cannot reset update file");
        }

        Request request = new Request.Builder()
                .url(info.getApkUrl())
                .header("User-Agent", "Ru-Torchik/" + BuildConfig.VERSION_NAME)
                .build();
        try (Response response = NetworkClient.getInstance(context)
                .newCall(request, DOWNLOAD_TIMEOUT_MS).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("empty response");
            }
            long total = body.contentLength();
            try (InputStream input = body.byteStream();
                 FileOutputStream output = new FileOutputStream(temporary)) {
                byte[] buffer = new byte[16 * 1024];
                long copied = 0;
                int lastPercent = -1;
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    copied += read;
                    if (listener != null && total > 0) {
                        int percent = (int) Math.min(100, copied * 100 / total);
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            listener.onProgress(percent);
                        }
                    }
                }
                output.flush();
            }
        }

        if (temporary.length() == 0) {
            temporary.delete();
            throw new IOException("downloaded APK is empty");
        }
        if (target.exists() && !target.delete()) {
            temporary.delete();
            throw new IOException("cannot replace update file");
        }
        if (!temporary.renameTo(target)) {
            temporary.delete();
            throw new IOException("cannot finalize update file");
        }
        return target;
    }

    @Nullable
    private static GitHubAsset findApk(List<GitHubAsset> assets) {
        for (GitHubAsset asset : assets) {
            if (asset != null && asset.name != null
                    && asset.name.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                return asset;
            }
        }
        return null;
    }

    /** Compares dotted numeric versions; pre-release suffixes are ignored. */
    static boolean isNewerVersion(@Nullable String remoteVersion,
                                  @Nullable String currentVersion) {
        String remote = normalizeVersion(remoteVersion);
        String current = normalizeVersion(currentVersion);
        if (remote.isEmpty()) {
            return false;
        }
        if (current.isEmpty()) {
            return true;
        }
        String[] remoteParts = remote.split("[.-]");
        String[] currentParts = current.split("[.-]");
        int count = Math.max(remoteParts.length, currentParts.length);
        for (int index = 0; index < count; index++) {
            long remotePart = index < remoteParts.length
                    ? numericPrefix(remoteParts[index]) : 0;
            long currentPart = index < currentParts.length
                    ? numericPrefix(currentParts[index]) : 0;
            if (remotePart != currentPart) {
                return remotePart > currentPart;
            }
        }
        return false;
    }

    private static String normalizeVersion(@Nullable String version) {
        if (version == null) {
            return "";
        }
        String normalized = version.trim();
        if (normalized.startsWith("v") || normalized.startsWith("V")) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static long numericPrefix(String value) {
        long result = 0;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < '0' || character > '9') {
                break;
            }
            result = result * 10 + (character - '0');
        }
        return result;
    }
}
