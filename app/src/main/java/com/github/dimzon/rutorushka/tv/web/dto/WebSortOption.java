package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebSortOption {
    @SerializedName("value")
    public int value;
    @SerializedName("label")
    public String label;

    public WebSortOption() {
    }

    public WebSortOption(int value, String label) {
        this.value = value;
        this.label = label;
    }
}
