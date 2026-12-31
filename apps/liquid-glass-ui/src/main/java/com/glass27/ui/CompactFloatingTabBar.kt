package com.glass27.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class GlassTabItem(
    val id: String,
    val label: String
)

/**
 * Compact iOS 27 Floating Liquid Glass bottom tab bar for built-in apps.
 * Intentionally uses wrapContentWidth() (compact pill width) instead of stretching
 * edge-to-edge, matching user feedback for a sleeker floating navigation dock inside apps.
 */
@Composable
fun CompactFloatingTabBar(
    items: List<GlassTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    config: LiquidGlassConfig,
    accentColor: Color = Color(0xFF007AFF),
    darkTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pillTint = if (darkTheme) Color(0xFF1F1F24) else Color(0xFFF7F7FC)
    val inactiveText = if (darkTheme) Color(0xFFAEAEB2) else Color(0xFF5A5A60)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            config = config,
            shape = CircleShape,
            tintColor = pillTint,
            modifier = Modifier.wrapContentWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = item.id == selectedId
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) accentColor else Color.Transparent)
                            .clickable { onSelect(item.id) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else inactiveText
                        )
                    }
                }
            }
        }
    }
}
