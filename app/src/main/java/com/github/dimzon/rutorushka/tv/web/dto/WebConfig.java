package com.github.dimzon.rutorushka.tv.web.dto;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

@Keep
public class WebConfig {
    @SerializedName("sections")
    public List<WebSection> sections;
    @SerializedName("categories")
    public List<WebCategory> categories;
    @SerializedName("sorts")
    public List<WebSortOption> sorts;
    @SerializedName("labels")
    public Map<String, String> labels;

    public WebConfig() {
    }

    public WebConfig(List<WebSection> sections, List<WebCategory> categories,
                     List<WebSortOption> sorts, Map<String, String> labels) {
        this.sections = sections;
        this.categories = categories;
        this.sorts = sorts;
        this.labels = labels;
    }
}
