package com.glass27.calendar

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glass27.ui.CompactFloatingTabBar
import com.glass27.ui.GlassTabItem
import com.glass27.ui.LiquidGlassSettingsStore
import java.util.Calendar
import java.util.Locale

/** Built-in iOS 27 Calendar app with interactive monthly view and CompactFloatingTabBar. */
class CalendarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val config = LiquidGlassSettingsStore.load(this)
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale("id", "ID")) ?: "Desember"
        val year = cal.get(Calendar.YEAR)

        setContent {
            var selectedDay by remember { mutableStateOf(today) }
            var tab by remember { mutableStateOf("month") }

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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("$year", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFF3B30))
                    Text(monthName, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Spacer(Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("S", "S", "R", "K", "J", "S", "M").forEach { d ->
                                Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E93))
                            }
                        }
                        val weeks = (1..maxDay).chunked(7)
                        weeks.forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                week.forEach { day ->
                                    val active = day == selectedDay
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (active) Color(0xFFFF3B30) else Color.Transparent)
                                            .clickable { selectedDay = day },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$day",
                                            color = if (active) Color.White else Color.Black,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Jadwal • $selectedDay $monthName $year", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF6C6C70))
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(14.dp)
                    ) {
                        Text(
                            if (selectedDay == today) "Build & Rilis Glass27 Android 17 (ginkgo)" else "Tidak ada agenda tersimpan",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Black
                        )
                        Text(
                            if (selectedDay == today) "Sepanjang hari • LineageOS 24.0" else "Ketuk tanggal hari ini untuk melihat agenda",
                            fontSize = 12.sp,
                            color = Color(0xFF6C6C70)
                        )
                    }
                }

                CompactFloatingTabBar(
                    items = listOf(GlassTabItem("today", "Hari Ini"), GlassTabItem("month", "Bulan")),
                    selectedId = tab,
                    onSelect = {
                        tab = it
                        if (it == "today") selectedDay = today
                    },
                    config = config,
                    accentColor = Color(0xFFFF3B30),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
