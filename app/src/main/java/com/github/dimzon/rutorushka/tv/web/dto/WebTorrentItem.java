package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

/** Web-facing torrent row: no mirror-specific URL, only a stable numeric ID. */
@Keep
public class WebTorrentItem {
    @SerializedName("id")
    public long id;
    @SerializedName("title")
    public String title;
    @SerializedName("size")
    public String size;
    @SerializedName("seeds")
    public String seeds;
    @SerializedName("leechers")
    public String leechers;
    @SerializedName("posterUrl")
    public String posterUrl;
    @SerializedName("favorite")
    public boolean favorite;

    public WebTorrentItem() {
    }

    public WebTorrentItem(long id, String title, String size, String seeds,
                          String leechers, String posterUrl, boolean favorite) {
        this.id = id;
        this.title = title;
        this.size = size;
        this.seeds = seeds;
        this.leechers = leechers;
        this.posterUrl = posterUrl;
        this.favorite = favorite;
    }
}
