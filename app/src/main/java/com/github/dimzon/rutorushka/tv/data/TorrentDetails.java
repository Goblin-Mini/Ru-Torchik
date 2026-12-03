package com.github.dimzon.rutorushka.tv.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Metadata parsed from a torrent detail page. */
public class TorrentDetails implements Serializable {
    private static final long serialVersionUID = 1L;

    private String title;
    private String description;
    private String posterUrl;
    private String magnetUrl;
    private List<TorrentItem> relatedTorrents;
    private List<TorrentComment> comments = new ArrayList<TorrentComment>();
    private String rating;
    private String kinopoiskBadgeUrl;
    private String kinopoiskPosterUrl;
    private String size = "";
    private String added = "";
    private String seeds = "";
    private String leechers = "";

    public TorrentDetails() {
        this("", "", "", "", new ArrayList<TorrentItem>(), "", "", "");
    }

    public TorrentDetails(String title, String description, String posterUrl,
                          String magnetUrl, List<TorrentItem> relatedTorrents,
                          String rating, String kinopoiskBadgeUrl,
                          String kinopoiskPosterUrl) {
        this.title = nonNull(title);
        this.description = nonNull(description);
        this.posterUrl = nonNull(posterUrl);
        this.magnetUrl = nonNull(magnetUrl);
        this.relatedTorrents = copy(relatedTorrents);
        this.rating = nonNull(rating);
        this.kinopoiskBadgeUrl = nonNull(kinopoiskBadgeUrl);
        this.kinopoiskPosterUrl = nonNull(kinopoiskPosterUrl);
    }

    /** Constructor matching the field order used by the reference data class. */
    public TorrentDetails(String title, String posterUrl, String description,
                          String magnetUrl, String kinopoiskBadgeUrl, String rating,
                          List<TorrentItem> relatedTorrents, String kinopoiskPosterUrl) {
        this(title, description, posterUrl, magnetUrl, relatedTorrents, rating,
                kinopoiskBadgeUrl, kinopoiskPosterUrl);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = nonNull(title);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = nonNull(description);
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = nonNull(posterUrl);
    }

    public String getMagnetUrl() {
        return magnetUrl;
    }

    public void setMagnetUrl(String magnetUrl) {
        this.magnetUrl = nonNull(magnetUrl);
    }

    public List<TorrentItem> getRelatedTorrents() {
        return relatedTorrents;
    }

    public void setRelatedTorrents(List<TorrentItem> relatedTorrents) {
        this.relatedTorrents = copy(relatedTorrents);
    }

    public List<TorrentComment> getComments() {
        return comments;
    }

    public void setComments(List<TorrentComment> comments) {
        this.comments = copyComments(comments);
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = nonNull(rating);
    }

    public String getKinopoiskBadgeUrl() {
        return kinopoiskBadgeUrl;
    }

    public void setKinopoiskBadgeUrl(String kinopoiskBadgeUrl) {
        this.kinopoiskBadgeUrl = nonNull(kinopoiskBadgeUrl);
    }

    public String getKinopoiskPosterUrl() {
        return kinopoiskPosterUrl;
    }

    public void setKinopoiskPosterUrl(String kinopoiskPosterUrl) {
        this.kinopoiskPosterUrl = nonNull(kinopoiskPosterUrl);
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = nonNull(size);
    }

    public String getAdded() {
        return added;
    }

    public void setAdded(String added) {
        this.added = nonNull(added);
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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TorrentDetails)) {
            return false;
        }
        TorrentDetails details = (TorrentDetails) other;
        return Objects.equals(title, details.title)
                && Objects.equals(description, details.description)
                && Objects.equals(posterUrl, details.posterUrl)
                && Objects.equals(magnetUrl, details.magnetUrl)
                && Objects.equals(relatedTorrents, details.relatedTorrents)
                && Objects.equals(comments, details.comments)
                && Objects.equals(rating, details.rating)
                && Objects.equals(kinopoiskBadgeUrl, details.kinopoiskBadgeUrl)
                && Objects.equals(kinopoiskPosterUrl, details.kinopoiskPosterUrl)
                && Objects.equals(size, details.size)
                && Objects.equals(added, details.added)
                && Objects.equals(seeds, details.seeds)
                && Objects.equals(leechers, details.leechers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(title, description, posterUrl, magnetUrl, relatedTorrents,
                comments, rating, kinopoiskBadgeUrl, kinopoiskPosterUrl,
                size, added, seeds, leechers);
    }

    @Override
    public String toString() {
        return "TorrentDetails{"
                + "title='" + title + "', "
                + "description='" + description + "', "
                + "posterUrl='" + posterUrl + "', "
                + "magnetUrl='" + magnetUrl + "', "
                + "relatedTorrents=" + relatedTorrents + ", "
                + "comments=" + comments + ", "
                + "rating='" + rating + "', "
                + "kinopoiskBadgeUrl='" + kinopoiskBadgeUrl + "', "
                + "kinopoiskPosterUrl='" + kinopoiskPosterUrl + "', "
                + "size='" + size + "', "
                + "added='" + added + "', "
                + "seeds='" + seeds + "', "
                + "leechers='" + leechers + "'"
                + '}';
    }

    private static List<TorrentItem> copy(List<TorrentItem> items) {
        return items == null ? new ArrayList<TorrentItem>()
                : new ArrayList<TorrentItem>(items);
    }

    private static List<TorrentComment> copyComments(List<TorrentComment> comments) {
        return comments == null ? new ArrayList<TorrentComment>()
                : new ArrayList<TorrentComment>(comments);
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }
}
