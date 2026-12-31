package com.glass27.phone

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glass27.ui.CompactFloatingTabBar
import com.glass27.ui.GlassTabItem
import com.glass27.ui.LiquidGlassSettingsStore

/** Built-in iOS 27 Phone / Dialer app with circular keypad and CompactFloatingTabBar. */
class PhoneActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val config = LiquidGlassSettingsStore.load(this)

        setContent {
            var number by remember { mutableStateOf("") }
            var tab by remember { mutableStateOf("keypad") }
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("*", "0", "#")
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF2F2F7))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = number.ifEmpty { "Ketik Nomor" },
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (number.isEmpty()) Color(0xFF8E8E93) else Color.Black,
                        modifier = Modifier.padding(top = 24.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        rows.forEach { r ->
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                r.forEach { digit ->
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE5E5EA))
                                            .clickable { if (number.length < 18) number += digit },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(digit, fontSize = 26.sp, fontWeight = FontWeight.Normal, color = Color.Black)
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.size(72.dp))
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF34C759))
                                    .clickable {
                                        if (number.isNotEmpty()) {
                                            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Panggil", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable { if (number.isNotEmpty()) number = number.dropLast(1) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Hapus", color = Color(0xFF6C6C70), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Spacer(Modifier.height(64.dp))
                }

                CompactFloatingTabBar(
                    items = listOf(GlassTabItem("recents", "Terbaru"), GlassTabItem("keypad", "Papan Ketik")),
                    selectedId = tab,
                    onSelect = { tab = it },
                    config = config,
                    accentColor = Color(0xFF34C759),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
