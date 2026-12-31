package com.glass27.ui

import android.content.Context
import android.provider.Settings

/**
 * Centralized Liquid Glass Engine settings shared across SystemUI, Launcher,
 * and all built-in apps (Settings, Photos, Calendar, Files, Notes, Messages, Phone, Recorder).
 *
 * Reads from Settings.Secure when built into the ROM (no root/LSPosed needed),
 * and gracefully falls back to SharedPreferences during standalone APK testing.
 */
data class LiquidGlassConfig(
    val realtimeBlurEnabled: Boolean = true,
    val transparencyPct: Int = 68,   // 0 = Tinted opaque, 100 = Ultra-clear Liquid Glass
    val blurRadiusDp: Int = 16,      // 4..28 dp (default 16dp optimal for Adreno 610)
    val specularRimPct: Int = 84,    // 15..100 %
    val iconStyle: IconStyle = IconStyle.DEFAULT
) {
    enum class IconStyle { DEFAULT, DARK, CLEAR_GLASS }

    /** Computes glass fill alpha from transparency slider (higher floor when blur is OFF). */
    fun surfaceAlpha(): Float {
        val t = (transparencyPct.coerceIn(0, 100)) / 100f
        val minAlpha = if (realtimeBlurEnabled) 0.08f else 0.22f
        val maxAlpha = 0.66f
        return maxAlpha - t * (maxAlpha - minAlpha)
    }

    /** Computes in-app floating pill alpha (CompactFloatingTabBar). */
    fun appPillAlpha(): Float {
        val t = (transparencyPct.coerceIn(0, 100)) / 100f
        return (0.88f - t * 0.54f).coerceIn(0.30f, 0.88f)
    }
}

object LiquidGlassSettingsStore {
    const val KEY_BLUR_ENABLED = "glass27_realtime_blur_enabled"
    const val KEY_TRANSPARENCY = "glass27_transparency_pct"
    const val KEY_BLUR_RADIUS = "glass27_blur_radius_dp"
    const val KEY_SPECULAR_RIM = "glass27_specular_rim_pct"
    const val KEY_ICON_STYLE = "glass27_icon_style"

    private const val PREF_NAME = "glass27_liquid_glass_prefs"

    fun load(context: Context): LiquidGlassConfig {
        val cr = context.contentResolver
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        val blur = runCatching {
            Settings.Secure.getInt(cr, KEY_BLUR_ENABLED) == 1
        }.getOrElse { prefs.getBoolean(KEY_BLUR_ENABLED, true) }

        val transparency = runCatching {
            Settings.Secure.getInt(cr, KEY_TRANSPARENCY)
        }.getOrElse { prefs.getInt(KEY_TRANSPARENCY, 68) }

        val radius = runCatching {
            Settings.Secure.getInt(cr, KEY_BLUR_RADIUS)
        }.getOrElse { prefs.getInt(KEY_BLUR_RADIUS, 16) }

        val rim = runCatching {
            Settings.Secure.getInt(cr, KEY_SPECULAR_RIM)
        }.getOrElse { prefs.getInt(KEY_SPECULAR_RIM, 84) }

        val iconStyleRaw = runCatching {
            Settings.Secure.getString(cr, KEY_ICON_STYLE)
        }.getOrNull() ?: prefs.getString(KEY_ICON_STYLE, LiquidGlassConfig.IconStyle.DEFAULT.name)

        val iconStyle = runCatching {
            LiquidGlassConfig.IconStyle.valueOf(iconStyleRaw ?: "DEFAULT")
        }.getOrDefault(LiquidGlassConfig.IconStyle.DEFAULT)

        return LiquidGlassConfig(
            realtimeBlurEnabled = blur,
            transparencyPct = transparency.coerceIn(0, 100),
            blurRadiusDp = radius.coerceIn(4, 28),
            specularRimPct = rim.coerceIn(15, 100),
            iconStyle = iconStyle
        )
    }

    fun save(context: Context, config: LiquidGlassConfig) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_BLUR_ENABLED, config.realtimeBlurEnabled)
            .putInt(KEY_TRANSPARENCY, config.transparencyPct)
            .putInt(KEY_BLUR_RADIUS, config.blurRadiusDp)
            .putInt(KEY_SPECULAR_RIM, config.specularRimPct)
            .putString(KEY_ICON_STYLE, config.iconStyle.name)
            .apply()

        // Also persist to Settings.Secure when running as privileged system app in ROM
        runCatching {
            val cr = context.contentResolver
            Settings.Secure.putInt(cr, KEY_BLUR_ENABLED, if (config.realtimeBlurEnabled) 1 else 0)
            Settings.Secure.putInt(cr, KEY_TRANSPARENCY, config.transparencyPct)
            Settings.Secure.putInt(cr, KEY_BLUR_RADIUS, config.blurRadiusDp)
            Settings.Secure.putInt(cr, KEY_SPECULAR_RIM, config.specularRimPct)
            Settings.Secure.putString(cr, KEY_ICON_STYLE, config.iconStyle.name)
        }
    }
}
