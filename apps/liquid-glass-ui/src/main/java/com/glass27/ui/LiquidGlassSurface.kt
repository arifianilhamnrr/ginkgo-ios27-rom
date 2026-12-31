package com.glass27.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Renders an authentic iOS 27 Liquid Glass container:
 * - Real-time GPU Gaussian blur via Android RenderEffect when config.realtimeBlurEnabled == true
 * - Zero-blur lightweight translucent fallback for Snapdragon 665 (Adreno 610) when OFF
 * - Dual-stop specular edge sheen + subtle contrast outline
 */
@Composable
fun LiquidGlassSurface(
    config: LiquidGlassConfig,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val blurPx = with(density) { config.blurRadiusDp.dp.toPx() }
    val rimStrength = config.specularRimPct / 100f
    val fillAlpha = config.surfaceAlpha()

    val sheenBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f + rimStrength * 0.25f),
            Color.White.copy(alpha = 0.015f),
            Color.White.copy(alpha = 0.02f + rimStrength * 0.08f)
        )
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.16f + rimStrength * 0.48f),
            Color.White.copy(alpha = 0.10f + rimStrength * 0.16f)
        )
    )

    Box(modifier = modifier.clip(shape)) {
        // Backdrop blur layer (only allocates RenderEffect when Real-Time Blur is ON)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (config.realtimeBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        renderEffect = RenderEffect
                            .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                }
                .background(tintColor.copy(alpha = fillAlpha))
                .background(sheenBrush)
        )

        // Crisp foreground content + iOS 27 specular border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 0.85.dp, brush = borderBrush, shape = shape),
            content = content
        )
    }
}
