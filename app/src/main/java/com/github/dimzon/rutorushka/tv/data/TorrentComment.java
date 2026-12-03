package com.github.dimzon.rutorushka.tv.data;

import java.io.Serializable;
import java.util.Objects;

/** A single user comment parsed from a torrent detail page. */
public class TorrentComment implements Serializable {
    private static final long serialVersionUID = 1L;

    private String author;
    private String date;
    private String rating;
    private String text;

    public TorrentComment() {
        this("", "", "", "");
    }

    public TorrentComment(String author, String date, String rating, String text) {
        this.author = nonNull(author);
        this.date = nonNull(date);
        this.rating = nonNull(rating);
        this.text = nonNull(text);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = nonNull(author);
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = nonNull(date);
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = nonNull(rating);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = nonNull(text);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TorrentComment)) {
            return false;
        }
        TorrentComment comment = (TorrentComment) other;
        return Objects.equals(author, comment.author)
                && Objects.equals(date, comment.date)
                && Objects.equals(rating, comment.rating)
                && Objects.equals(text, comment.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(author, date, rating, text);
    }

    @Override
    public String toString() {
        return "TorrentComment{"
                + "author='" + author + "', "
                + "date='" + date + "', "
                + "rating='" + rating + "', "
                + "text='" + text + "'"
                + '}';
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }
}
