package com.android.systemui.glass27

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemProperties
import android.provider.Settings
import android.view.Window

/**
 * Drop-in SystemUI controller for LineageOS 24.0 (Android 17) on Redmi Note 8 (ginkgo).
 *
 * Manages:
 * 1. Real-Time Gaussian Blur ON/OFF (Window.setBackgroundBlurRadius + SurfaceFlinger prop)
 * 2. Liquid Glass Transparency Intensity (0..100%) across Lock Screen, Notifications & Control Center
 * 3. Modern iOS 27 Multi-Page Control Center layout spec:
 *    - No Close (X) button (tap outside / home indicator to dismiss)
 *    - No Blur toggle inside Control Center (kept clean in Settings -> Liquid Glass)
 *    - Expanded/taller Now Playing Music module (2x3 grid span)
 *    - 2x2 Connectivity card with mini 4-icon sub-cluster jumping to Connectivity page
 */
class LiquidGlassController(private val context: Context) {

    data class GlassSpec(
        val blurEnabled: Boolean,
        val transparencyPct: Int,
        val effectiveBlurPx: Int,
        val surfaceAlpha: Float
    )

    companion object {
        const val KEY_BLUR_ENABLED = "glass27_realtime_blur_enabled"
        const val KEY_TRANSPARENCY = "glass27_transparency_pct"
        const val KEY_BLUR_RADIUS = "glass27_blur_radius_dp"

        // Modern iOS 27 Control Center grid spans (4-column grid)
        const val CC_CONNECTIVITY_SPAN_COLS = 2
        const val CC_CONNECTIVITY_SPAN_ROWS = 2
        const val CC_MUSIC_SPAN_COLS = 2
        const val CC_MUSIC_SPAN_ROWS = 3 // Taller music player per user feedback
        const val CC_SHOW_CLOSE_BUTTON = false
        const val CC_SHOW_BLUR_TOGGLE = false
    }

    private val listeners = mutableListOf<(GlassSpec) -> Unit>()

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val spec = currentSpec()
            listeners.forEach { it(spec) }
        }
    }

    fun start() {
        val cr = context.contentResolver
        listOf(KEY_BLUR_ENABLED, KEY_TRANSPARENCY, KEY_BLUR_RADIUS).forEach { key ->
            cr.registerContentObserver(Settings.Secure.getUriFor(key), false, observer)
        }
    }

    fun stop() {
        context.contentResolver.unregisterContentObserver(observer)
    }

    fun addListener(listener: (GlassSpec) -> Unit) {
        listeners.add(listener)
        listener(currentSpec())
    }

    fun currentSpec(): GlassSpec {
        val cr = context.contentResolver
        val userBlur = Settings.Secure.getInt(cr, KEY_BLUR_ENABLED, 1) == 1
        val thermalDisabled = SystemProperties.getInt("persist.sys.sf.disable_blurs", 0) == 1
        val blurOn = userBlur && !thermalDisabled

        val transparency = Settings.Secure.getInt(cr, KEY_TRANSPARENCY, 68).coerceIn(0, 100)
        val userDp = Settings.Secure.getInt(cr, KEY_BLUR_RADIUS, 16).coerceIn(4, 28)
        val thermalCapDp = SystemProperties.getInt("sys.glass27.effective_blur_dp", userDp)
        val effectiveDp = if (blurOn) userDp.coerceAtMost(thermalCapDp) else 0

        val density = context.resources.displayMetrics.density
        val blurPx = (effectiveDp * density).toInt()

        val t = transparency / 100f
        val floor = if (blurOn) 0.08f else 0.22f
        val alpha = 0.64f - t * (0.64f - floor)

        return GlassSpec(
            blurEnabled = blurOn,
            transparencyPct = transparency,
            effectiveBlurPx = blurPx,
            surfaceAlpha = alpha
        )
    }

    /** Applies Liquid Glass compositor blur directly to any SystemUI shade/panel window. */
    fun applyToWindow(window: Window) {
        val spec = currentSpec()
        window.setBackgroundBlurRadius(spec.effectiveBlurPx)
    }
}
