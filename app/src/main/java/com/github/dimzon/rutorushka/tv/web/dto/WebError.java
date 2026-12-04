package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebError {
    @SerializedName("ok")
    public boolean ok;
    @SerializedName("error")
    public String error;

    public WebError() {
    }

    public WebError(String error) {
        this.ok = false;
        this.error = error;
    }
}
