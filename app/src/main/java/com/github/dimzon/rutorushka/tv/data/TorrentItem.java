package com.github.dimzon.rutorushka.tv.data;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Objects;

/** A torrent list entry identified by its numeric ID, not by a mirror-specific URL. */
@Keep
public class TorrentItem implements Serializable {
    private static final long serialVersionUID = 2L;

    @SerializedName("title")
    private String title;
    @SerializedName("size")
    private String size;
    @SerializedName("seeds")
    private String seeds;
    @SerializedName("leechers")
    private String leechers;
    @SerializedName("torrentId")
    private long torrentId;
    @SerializedName("posterUrl")
    private String posterUrl;
    @SerializedName("originalPosterUrl")
    private String originalPosterUrl;
    @SerializedName("magnetUrl")
    private String magnetUrl;
    @SerializedName("kinopoiskPosterUrl")
    private String kinopoiskPosterUrl;
    @SerializedName("kinopoiskBadgeUrl")
    private String kinopoiskBadgeUrl;
    @SerializedName("rutorRating")
    private String rutorRating;

    /** UI state only: never persisted into the SQLite JSON payload. */
    private transient boolean favorite;
    private transient boolean sectionHeader;

    public static TorrentItem sectionHeader(String title, long stableId) {
        TorrentItem item = new TorrentItem();
        item.setTitle(title);
        item.setTorrentId(stableId);
        item.sectionHeader = true;
        return item;
    }

    public boolean isSectionHeader() {
        return sectionHeader;
    }

    public TorrentItem() {
        this("", "", "", "", 0, "", "", "", "", "", "");
    }

    public TorrentItem(String title, String size, String seeds, String leechers,
                       long torrentId, String posterUrl) {
        this(title, size, seeds, leechers, torrentId, posterUrl,
                "", "", "", "", "");
    }

    public TorrentItem(String title, String size, String seeds, String leechers,
                       long torrentId, String posterUrl,
                       String originalPosterUrl, String magnetUrl,
                       String kinopoiskPosterUrl, String kinopoiskBadgeUrl,
                       String rutorRating) {
        this.title = nonNull(title);
        this.size = nonNull(size);
        this.seeds = nonNull(seeds);
        this.leechers = nonNull(leechers);
        this.torrentId = torrentId;
        this.posterUrl = nonNull(posterUrl);
        this.originalPosterUrl = nonNull(originalPosterUrl);
        this.magnetUrl = nonNull(magnetUrl);
        this.kinopoiskPosterUrl = nonNull(kinopoiskPosterUrl);
        this.kinopoiskBadgeUrl = nonNull(kinopoiskBadgeUrl);
        this.rutorRating = nonNull(rutorRating);
    }

    public static TorrentItem fromDetails(TorrentDetails details, long torrentId) {
        TorrentItem item = new TorrentItem();
        if (details != null) {
            item.setTitle(details.getTitle());
            item.setPosterUrl(details.getPosterUrl());
            item.setOriginalPosterUrl(details.getPosterUrl());
            item.setMagnetUrl(details.getMagnetUrl());
            item.setKinopoiskPosterUrl(details.getKinopoiskPosterUrl());
            item.setKinopoiskBadgeUrl(details.getKinopoiskBadgeUrl());
            item.setRutorRating(details.getRating());
        }
        item.setTorrentId(torrentId);
        return item;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String value) {
        title = nonNull(value);
    }

    public String getSize() {
        return size;
    }

    public void setSize(String value) {
        size = nonNull(value);
    }

    public String getSeeds() {
        return seeds;
    }

    public void setSeeds(String value) {
        seeds = nonNull(value);
    }

    public String getLeechers() {
        return leechers;
    }

    public void setLeechers(String value) {
        leechers = nonNull(value);
    }

    public long getTorrentId() {
        return torrentId;
    }

    public void setTorrentId(long value) {
        torrentId = value;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String value) {
        posterUrl = nonNull(value);
    }

    public String getOriginalPosterUrl() {
        return originalPosterUrl;
    }

    public void setOriginalPosterUrl(String value) {
        originalPosterUrl = nonNull(value);
    }

    public String getMagnetUrl() {
        return magnetUrl;
    }

    public void setMagnetUrl(String value) {
        magnetUrl = nonNull(value);
    }

    public String getKinopoiskPosterUrl() {
        return kinopoiskPosterUrl;
    }

    public void setKinopoiskPosterUrl(String value) {
        kinopoiskPosterUrl = nonNull(value);
    }

    public String getKinopoiskBadgeUrl() {
        return kinopoiskBadgeUrl;
    }

    public void setKinopoiskBadgeUrl(String value) {
        kinopoiskBadgeUrl = nonNull(value);
    }

    public String getRutorRating() {
        return rutorRating;
    }

    public void setRutorRating(String value) {
        rutorRating = nonNull(value);
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean value) {
        favorite = value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TorrentItem)) {
            return false;
        }
        TorrentItem item = (TorrentItem) other;
        return torrentId == item.torrentId
                && Objects.equals(title, item.title)
                && Objects.equals(size, item.size)
                && Objects.equals(seeds, item.seeds)
                && Objects.equals(leechers, item.leechers)
                && Objects.equals(posterUrl, item.posterUrl)
                && Objects.equals(originalPosterUrl, item.originalPosterUrl)
                && Objects.equals(magnetUrl, item.magnetUrl)
                && Objects.equals(kinopoiskPosterUrl, item.kinopoiskPosterUrl)
                && Objects.equals(kinopoiskBadgeUrl, item.kinopoiskBadgeUrl)
                && Objects.equals(rutorRating, item.rutorRating)
                && favorite == item.favorite
                && sectionHeader == item.sectionHeader;
    }

    @Override
    public int hashCode() {
        return Objects.hash(torrentId, title, size, seeds, leechers, posterUrl,
                originalPosterUrl, magnetUrl, kinopoiskPosterUrl,
                kinopoiskBadgeUrl, rutorRating, favorite, sectionHeader);
    }

    @Override
    public String toString() {
        return "TorrentItem{id=" + torrentId + ", title='" + title + '\''
                + ", size='" + size + '\'' + ", seeds='" + seeds + '\''
                + ", leechers='" + leechers + '\'' + '}';
    }

    void normalizeNulls() {
        setTitle(title);
        setSize(size);
        setSeeds(seeds);
        setLeechers(leechers);
        setPosterUrl(posterUrl);
        setOriginalPosterUrl(originalPosterUrl);
        setMagnetUrl(magnetUrl);
        setKinopoiskPosterUrl(kinopoiskPosterUrl);
        setKinopoiskBadgeUrl(kinopoiskBadgeUrl);
        setRutorRating(rutorRating);
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }
}
