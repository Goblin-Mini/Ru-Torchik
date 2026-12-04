package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

/** A section in the exact order and visibility configured on the TV. */
@Keep
public class WebSection {
    @SerializedName("key")
    public String key;
    @SerializedName("kind")
    public String kind;
    @SerializedName("categoryId")
    public int categoryId;
    @SerializedName("label")
    public String label;

    public WebSection() {
    }

    public WebSection(String key, String kind, int categoryId, String label) {
        this.key = key;
        this.kind = kind;
        this.categoryId = categoryId;
        this.label = label;
    }
}
