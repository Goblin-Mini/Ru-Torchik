package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebHistoryRemoveRequest {
    @SerializedName("id")
    public long id;

    public WebHistoryRemoveRequest() {
    }
}
