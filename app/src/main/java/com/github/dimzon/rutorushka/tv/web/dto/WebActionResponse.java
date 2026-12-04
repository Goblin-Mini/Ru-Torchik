package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebActionResponse {
    @SerializedName("ok")
    public boolean ok;
    @SerializedName("favorite")
    public boolean favorite;

    public WebActionResponse() {
    }

    public WebActionResponse(boolean ok) {
        this.ok = ok;
    }
}
