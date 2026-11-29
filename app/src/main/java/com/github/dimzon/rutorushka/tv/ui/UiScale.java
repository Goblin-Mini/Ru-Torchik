package com.github.dimzon.rutorushka.tv.ui;

public enum UiScale {
    LEVEL_1(1.0f, 16.0f, 54.0f, 231.0f, 16.0f, 13.0f, 68.0f, 11.0f, 7.0f),
    LEVEL_2(0.875f, 14.0f, 48.0f, 205.0f, 14.0f, 12.0f, 58.0f, 8.0f, 5.0f),
    LEVEL_3(0.75f, 12.5f, 42.0f, 185.0f, 12.5f, 11.0f, 50.0f, 6.0f, 4.0f),
    LEVEL_4(0.625f, 11.0f, 36.0f, 165.0f, 11.0f, 9.5f, 42.0f, 4.0f, 3.0f);

    private final float factor;
    private final float categoryTextSp;
    private final float categoryHeightDp;
    private final float categoryWidthDp;
    private final float torrentTitleSp;
    private final float torrentMetaSp;
    private final float torrentMinHeightDp;
    private final float torrentPaddingDp;
    private final float torrentMarginDp;

    UiScale(float factor, float categoryTextSp, float categoryHeightDp,
            float categoryWidthDp, float torrentTitleSp, float torrentMetaSp,
            float torrentMinHeightDp, float torrentPaddingDp, float torrentMarginDp) {
        this.factor = factor;
        this.categoryTextSp = categoryTextSp;
        this.categoryHeightDp = categoryHeightDp;
        this.categoryWidthDp = categoryWidthDp;
        this.torrentTitleSp = torrentTitleSp;
        this.torrentMetaSp = torrentMetaSp;
        this.torrentMinHeightDp = torrentMinHeightDp;
        this.torrentPaddingDp = torrentPaddingDp;
        this.torrentMarginDp = torrentMarginDp;
    }

    public float getFactor() {
        return factor;
    }

    public float getCategoryTextSp() {
        return categoryTextSp;
    }

    public float getCategoryHeightDp() {
        return categoryHeightDp;
    }

    public float getCategoryWidthDp() {
        return categoryWidthDp;
    }

    public float getTorrentTitleSp() {
        return torrentTitleSp;
    }

    public float getTorrentMetaSp() {
        return torrentMetaSp;
    }

    public float getTorrentMinHeightDp() {
        return torrentMinHeightDp;
    }

    public float getTorrentPaddingDp() {
        return torrentPaddingDp;
    }

    public float getTorrentMarginDp() {
        return torrentMarginDp;
    }
}
