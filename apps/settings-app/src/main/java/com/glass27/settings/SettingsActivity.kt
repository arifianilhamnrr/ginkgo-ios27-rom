package com.glass27.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glass27.ui.LiquidGlassConfig
import com.glass27.ui.LiquidGlassSettingsStore
import com.glass27.ui.LiquidGlassSurface

/**
 * Built-in iOS 27 Settings & Liquid Glass Engine Control Center.
 * Controls Real-Time Gaussian Blur ON/OFF, Glass Transparency (0..100%),
 * Blur Radius (4..28 dp), Specular Rim, Icon Mode, and GitHub Releases OTA checks.
 */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var config by remember { mutableStateOf(LiquidGlassSettingsStore.load(context)) }
            var darkMode by remember { mutableStateOf(false) }

            fun updateConfig(next: LiquidGlassConfig) {
                config = next
                LiquidGlassSettingsStore.save(context, next)
            }

            val bg = if (darkMode) Color.Black else Color(0xFFF2F2F7)
            val card = if (darkMode) Color(0xFF1C1C1E) else Color.White
            val fg = if (darkMode) Color.White else Color.Black
            val muted = if (darkMode) Color(0xFF8E8E93) else Color(0xFF6C6C70)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Setelan", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = fg)

                // Live Preview Liquid Glass Card
                LiquidGlassSurface(
                    config = config,
                    shape = RoundedCornerShape(24.dp),
                    tintColor = if (darkMode) Color(0xFF2C2C32) else Color(0xFF0A84FF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Glass27 • Redmi Note 8 (ginkgo)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Base LineageOS 24.0 (Android ${Build.VERSION.RELEASE}) • Blur ${if (config.realtimeBlurEnabled) "${config.blurRadiusDp}dp" else "OFF"} • Kaca ${config.transparencyPct}%",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                // Liquid Glass Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(card)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TAMPILAN & LIQUID GLASS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = muted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Real-Time Gaussian Blur", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = fg)
                            Text("Matikan untuk mode 60fps ringan Adreno 610", fontSize = 11.sp, color = muted)
                        }
                        Switch(
                            checked = config.realtimeBlurEnabled,
                            onCheckedChange = { updateConfig(config.copy(realtimeBlurEnabled = it)) }
                        )
                    }
                    HorizontalDivider(color = muted.copy(alpha = 0.18f))

                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Transparansi Liquid Glass", fontSize = 13.sp, color = fg)
                            Text("${config.transparencyPct}%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF007AFF))
                        }
                        Slider(
                            value = config.transparencyPct.toFloat(),
                            onValueChange = { updateConfig(config.copy(transparencyPct = it.toInt())) },
                            valueRange = 0f..100f
                        )
                    }

                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Radius Blur", fontSize = 13.sp, color = fg)
                            Text(if (config.realtimeBlurEnabled) "${config.blurRadiusDp} dp" else "Mati", fontSize = 13.sp, color = Color(0xFF007AFF))
                        }
                        Slider(
                            value = config.blurRadiusDp.toFloat(),
                            onValueChange = { updateConfig(config.copy(blurRadiusDp = it.toInt())) },
                            enabled = config.realtimeBlurEnabled,
                            valueRange = 4f..28f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mode Gelap", fontSize = 14.sp, color = fg)
                        Switch(checked = darkMode, onCheckedChange = { darkMode = it })
                    }
                }

                // GitHub Releases OTA Update Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(card)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PEMBARUAN PERANGKAT LUNAK (GITHUB OTA)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = muted)
                    Text("Sumber: GitHub Releases (ota/ginkgo.json)", fontSize = 12.sp, color = fg)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color(0xFF007AFF))
                            .clickable {
                                val url = "https://github.com/arifianilhamnrr/ginkgo-ios27-rom/releases"
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Periksa Pembaruan di GitHub Releases", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
