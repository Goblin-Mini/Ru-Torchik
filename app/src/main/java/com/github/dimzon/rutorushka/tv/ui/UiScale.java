package com.github.dimzon.rutorushka.tv.ui;

/** Continuous interface scale expressed as a percentage of the 100% baseline. */
public final class UiScale {
    public static final int MIN_PERCENT = 50;
    public static final int MAX_PERCENT = 200;
    public static final int DEFAULT_PERCENT = 100;
    public static final UiScale DEFAULT = fromPercent(DEFAULT_PERCENT);
    /** Single knob for all spacing: 1.0 is the current baseline, lower values are denser. */
    public static final float INTERFACE_DENSITY = 1.0f;

    private final int percent;

    private UiScale(int percent) {
        this.percent = Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, percent));
    }

    public static UiScale fromPercent(int percent) {
        return new UiScale(percent);
    }

    public int getPercent() {
        return percent;
    }

    public float getFactor() {
        return percent / 100.0f;
    }

    /**
     * Multiplier for spatial dimensions: sizes, paddings, margins and offsets.
     * Baseline pixels are first adjusted by INTERFACE_DENSITY, then by the user scale.
     */
    public float getSpatialFactor() {
        return getFactor() * INTERFACE_DENSITY;
    }

    public float getCategoryTextSp() {
        return 16.0f * getFactor();
    }

    public float getCategoryHeightDp() {
        return 54.0f * getSpatialFactor();
    }

    public float getCategoryWidthDp() {
        return 231.0f * getSpatialFactor();
    }

    public float getTorrentTitleSp() {
        return 16.0f * getFactor();
    }

    public float getTorrentMetaSp() {
        return 13.0f * getFactor();
    }

    public float getTorrentMinHeightDp() {
        return 68.0f * getSpatialFactor();
    }

    public float getTorrentPaddingDp() {
        return 11.0f * getSpatialFactor();
    }

    public float getTorrentMarginDp() {
        return 7.0f * getSpatialFactor();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UiScale && percent == ((UiScale) other).percent;
    }

    @Override
    public int hashCode() {
        return percent;
    }
}
