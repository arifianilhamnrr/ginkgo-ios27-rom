package com.glass27.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassConfigTest {
    @Test
    fun surfaceAlphaDecreasesAsTransparencyIncreases() {
        val opaque = LiquidGlassConfig(realtimeBlurEnabled = true, transparencyPct = 0).surfaceAlpha()
        val clear = LiquidGlassConfig(realtimeBlurEnabled = true, transparencyPct = 100).surfaceAlpha()
        assertTrue("Clear glass should have lower alpha than opaque glass", clear < opaque)
    }

    @Test
    fun blurOffUsesHigherLegibilityFloor() {
        val blurOn = LiquidGlassConfig(realtimeBlurEnabled = true, transparencyPct = 100).surfaceAlpha()
        val blurOff = LiquidGlassConfig(realtimeBlurEnabled = false, transparencyPct = 100).surfaceAlpha()
        assertTrue("Blur OFF fallback must stay more opaque for legibility", blurOff > blurOn)
    }

    @Test
    fun appPillAlphaStaysWithinSafeBounds() {
        for (pct in listOf(0, 50, 100)) {
            val a = LiquidGlassConfig(transparencyPct = pct).appPillAlpha()
            assertTrue("appPillAlpha out of bounds: $a", a in 0.30f..0.88f)
        }
    }
}
