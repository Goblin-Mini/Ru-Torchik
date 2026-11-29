package com.github.dimzon.rutorushka.tv.data;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Objects;

/** A torrent list entry and its optionally enriched metadata. */
@Keep
public class TorrentItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @SerializedName("title")
    private String title;
    @SerializedName("size")
    private String size;
    @SerializedName("seeds")
    private String seeds;
    @SerializedName("leechers")
    private String leechers;
    @SerializedName("detailUrl")
    private String detailUrl;
    @SerializedName("isFreeContent")
    private boolean isFreeContent;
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

    public TorrentItem() {
        this("", "", "", "", "", false, "", "", "", "", "", "");
    }

    public TorrentItem(String title, String size, String seeds, String leechers,
                       String detailUrl, boolean isFreeContent, String posterUrl) {
        this(title, size, seeds, leechers, detailUrl, isFreeContent, posterUrl,
                "", "", "", "", "");
    }

    public TorrentItem(String title, String size, String seeds, String leechers,
                       String detailUrl, boolean isFreeContent, String posterUrl,
                       String originalPosterUrl, String magnetUrl,
                       String kinopoiskPosterUrl, String kinopoiskBadgeUrl,
                       String rutorRating) {
        this.title = nonNull(title);
        this.size = nonNull(size);
        this.seeds = nonNull(seeds);
        this.leechers = nonNull(leechers);
        this.detailUrl = nonNull(detailUrl);
        this.isFreeContent = isFreeContent;
        this.posterUrl = nonNull(posterUrl);
        this.originalPosterUrl = nonNull(originalPosterUrl);
        this.magnetUrl = nonNull(magnetUrl);
        this.kinopoiskPosterUrl = nonNull(kinopoiskPosterUrl);
        this.kinopoiskBadgeUrl = nonNull(kinopoiskBadgeUrl);
        this.rutorRating = nonNull(rutorRating);
    }

    public static TorrentItem fromDetails(TorrentDetails details, String detailUrl) {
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
        item.setDetailUrl(detailUrl);
        return item;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = nonNull(title);
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = nonNull(size);
    }

    public String getSeeds() {
        return seeds;
    }

    public void setSeeds(String seeds) {
        this.seeds = nonNull(seeds);
    }

    public String getLeechers() {
        return leechers;
    }

    public void setLeechers(String leechers) {
        this.leechers = nonNull(leechers);
    }

    public String getDetailUrl() {
        return detailUrl;
    }

    public void setDetailUrl(String detailUrl) {
        this.detailUrl = nonNull(detailUrl);
    }

    public boolean isFreeContent() {
        return isFreeContent;
    }

    public void setFreeContent(boolean isFreeContent) {
        this.isFreeContent = isFreeContent;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = nonNull(posterUrl);
    }

    public String getOriginalPosterUrl() {
        return originalPosterUrl;
    }

    public void setOriginalPosterUrl(String originalPosterUrl) {
        this.originalPosterUrl = nonNull(originalPosterUrl);
    }

    public String getMagnetUrl() {
        return magnetUrl;
    }

    public void setMagnetUrl(String magnetUrl) {
        this.magnetUrl = nonNull(magnetUrl);
    }

    public String getKinopoiskPosterUrl() {
        return kinopoiskPosterUrl;
    }

    public void setKinopoiskPosterUrl(String kinopoiskPosterUrl) {
        this.kinopoiskPosterUrl = nonNull(kinopoiskPosterUrl);
    }

    public String getKinopoiskBadgeUrl() {
        return kinopoiskBadgeUrl;
    }

    public void setKinopoiskBadgeUrl(String kinopoiskBadgeUrl) {
        this.kinopoiskBadgeUrl = nonNull(kinopoiskBadgeUrl);
    }

    public String getRutorRating() {
        return rutorRating;
    }

    public void setRutorRating(String rutorRating) {
        this.rutorRating = nonNull(rutorRating);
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
        return isFreeContent == item.isFreeContent
                && Objects.equals(title, item.title)
                && Objects.equals(size, item.size)
                && Objects.equals(seeds, item.seeds)
                && Objects.equals(leechers, item.leechers)
                && Objects.equals(detailUrl, item.detailUrl)
                && Objects.equals(posterUrl, item.posterUrl)
                && Objects.equals(originalPosterUrl, item.originalPosterUrl)
                && Objects.equals(magnetUrl, item.magnetUrl)
                && Objects.equals(kinopoiskPosterUrl, item.kinopoiskPosterUrl)
                && Objects.equals(kinopoiskBadgeUrl, item.kinopoiskBadgeUrl)
                && Objects.equals(rutorRating, item.rutorRating);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, size, seeds, leechers, detailUrl, isFreeContent,
                posterUrl, originalPosterUrl, magnetUrl, kinopoiskPosterUrl,
                kinopoiskBadgeUrl, rutorRating);
    }

    @Override
    public String toString() {
        return "TorrentItem{title='" + title + '\''
                + ", size='" + size + '\''
                + ", seeds='" + seeds + '\''
                + ", leechers='" + leechers + '\''
                + ", detailUrl='" + detailUrl + '\''
                + ", isFreeContent=" + isFreeContent
                + ", posterUrl='" + posterUrl + '\''
                + ", originalPosterUrl='" + originalPosterUrl + '\''
                + ", magnetUrl='" + magnetUrl + '\''
                + ", kinopoiskPosterUrl='" + kinopoiskPosterUrl + '\''
                + ", kinopoiskBadgeUrl='" + kinopoiskBadgeUrl + '\''
                + ", rutorRating='" + rutorRating + '\''
                + '}';
    }

    void normalizeNulls() {
        setTitle(title);
        setSize(size);
        setSeeds(seeds);
        setLeechers(leechers);
        setDetailUrl(detailUrl);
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
