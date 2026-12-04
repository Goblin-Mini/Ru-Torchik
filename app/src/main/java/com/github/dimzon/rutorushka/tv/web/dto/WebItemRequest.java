package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebItemRequest {
    @SerializedName("id")
    public long id;
    @SerializedName("item")
    public WebTorrentItem item;

    public WebItemRequest() {
    }
}
