package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebCategory {
    @SerializedName("id")
    public int id;
    @SerializedName("label")
    public String label;

    public WebCategory() {
    }

    public WebCategory(int id, String label) {
        this.id = id;
        this.label = label;
    }
}
