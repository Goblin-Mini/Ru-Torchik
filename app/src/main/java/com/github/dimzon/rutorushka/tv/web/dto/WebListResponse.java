package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.util.List;

@Keep
public class WebListResponse {
    @SerializedName("items")
    public List<WebTorrentItem> items;
    @SerializedName("hasMore")
    public boolean hasMore;

    public WebListResponse() {
    }

    public WebListResponse(List<WebTorrentItem> items, boolean hasMore) {
        this.items = items;
        this.hasMore = hasMore;
    }
}
