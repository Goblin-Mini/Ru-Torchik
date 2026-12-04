package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

@Keep
public class WebComment {
    @SerializedName("author")
    public String author;
    @SerializedName("date")
    public String date;
    @SerializedName("rating")
    public String rating;
    @SerializedName("text")
    public String text;

    public WebComment() {
    }
}
