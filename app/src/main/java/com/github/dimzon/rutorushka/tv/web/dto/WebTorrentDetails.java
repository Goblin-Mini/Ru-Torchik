package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.util.List;

@Keep
public class WebTorrentDetails {
    @SerializedName("id")
    public long id;
    @SerializedName("title")
    public String title;
    @SerializedName("description")
    public String description;
    @SerializedName("posterUrl")
    public String posterUrl;
    @SerializedName("originalPosterUrl")
    public String originalPosterUrl;
    @SerializedName("hasMagnet")
    public boolean hasMagnet;
    @SerializedName("favorite")
    public boolean favorite;
    @SerializedName("size")
    public String size;
    @SerializedName("added")
    public String added;
    @SerializedName("seeds")
    public String seeds;
    @SerializedName("leechers")
    public String leechers;
    @SerializedName("rating")
    public String rating;
    @SerializedName("related")
    public List<WebTorrentItem> related;
    @SerializedName("comments")
    public List<WebComment> comments;

    public WebTorrentDetails() {
    }
}
