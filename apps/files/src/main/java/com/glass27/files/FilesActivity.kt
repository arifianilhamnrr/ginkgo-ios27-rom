package com.glass27.files

import android.os.Bundle
import android.os.Environment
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glass27.ui.CompactFloatingTabBar
import com.glass27.ui.GlassTabItem
import com.glass27.ui.LiquidGlassSettingsStore
import java.io.File

/** Built-in iOS 27 Files / File Manager app browsing real Android internal storage. */
class FilesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val config = LiquidGlassSettingsStore.load(this)
        val rootDir = Environment.getExternalStorageDirectory() ?: filesDir

        setContent {
            var currentDir by remember { mutableStateOf(rootDir) }
            var tab by remember { mutableStateOf("browse") }
            val entries = remember(currentDir) {
                currentDir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
                    ?: emptyList()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF2F2F7))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Berkas", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        if (currentDir != rootDir && currentDir.parentFile != null) {
                            Text(
                                text = "‹ Kembali",
                                color = Color(0xFF007AFF),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { currentDir = currentDir.parentFile!! }
                            )
                        }
                    }
                    Text(currentDir.absolutePath, fontSize = 11.sp, color = Color(0xFF6C6C70))
                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(entries, key = { it.absolutePath }) { f ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .clickable(enabled = f.isDirectory) { currentDir = f }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                                    Text(
                                        if (f.isDirectory) "Folder" else "${f.length() / 1024} KB",
                                        fontSize = 11.sp,
                                        color = Color(0xFF6C6C70)
                                    )
                                }
                                if (f.isDirectory) {
                                    Text("›", fontSize = 18.sp, color = Color(0xFF007AFF))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(68.dp))
                }

                CompactFloatingTabBar(
                    items = listOf(GlassTabItem("browse", "Telusuri"), GlassTabItem("recent", "Terbaru")),
                    selectedId = tab,
                    onSelect = { tab = it },
                    config = config,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
