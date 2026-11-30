package com.github.dimzon.rutorushka.tv.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UiScaleTest {
    @Test
    public void defaultIsBaseline100Percent() {
        UiScale scale = UiScale.DEFAULT;
        assertEquals(100, scale.getPercent());
        assertEquals(1.0f, scale.getFactor(), 0.001f);
        assertEquals(1.0f, scale.getSpatialFactor(), 0.001f);
        assertEquals(16.0f, scale.getCategoryTextSp(), 0.001f);
    }

    @Test
    public void percentIsClampedToSupportedRange() {
        assertEquals(50, UiScale.fromPercent(10).getPercent());
        assertEquals(200, UiScale.fromPercent(250).getPercent());
    }

    @Test
    public void metricsScaleLinearlyFromBaseline() {
        UiScale scale = UiScale.fromPercent(150);
        assertEquals(1.5f, scale.getFactor(), 0.001f);
        assertEquals(1.5f * UiScale.INTERFACE_DENSITY, scale.getSpatialFactor(), 0.001f);
        assertEquals(24.0f, scale.getCategoryTextSp(), 0.001f);
        assertEquals(231.0f * 1.5f * UiScale.INTERFACE_DENSITY,
                scale.getCategoryWidthDp(), 0.001f);
        assertEquals(68.0f * 1.5f * UiScale.INTERFACE_DENSITY,
                scale.getTorrentMinHeightDp(), 0.001f);
        assertTrue(scale.equals(UiScale.fromPercent(150)));
    }
}
