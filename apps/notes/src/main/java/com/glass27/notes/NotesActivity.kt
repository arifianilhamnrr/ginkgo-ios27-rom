package com.glass27.notes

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

data class LocalNote(val file: File, val title: String, val body: String)

/** Built-in iOS 27 Notes app persisting notes locally on device storage. */
class NotesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val config = LiquidGlassSettingsStore.load(this)
        val notesDir = File(filesDir, "notes").apply { mkdirs() }
        if (notesDir.listFiles().isNullOrEmpty()) {
            File(notesDir, "Roadmap_ROM_ginkgo.txt").writeText(
                "Base: LineageOS 24.0 (Android 17)\nUI: iOS 27 Liquid Glass\nOTA: GitHub Releases"
            )
        }

        setContent {
            val notes = remember { mutableStateListOf<LocalNote>() }
            var editing by remember { mutableStateOf<LocalNote?>(null) }
            var editBody by remember { mutableStateOf("") }

            fun reload() {
                notes.clear()
                notesDir.listFiles()?.sortedByDescending { it.lastModified() }?.forEach { f ->
                    notes.add(LocalNote(f, f.nameWithoutExtension.replace('_', ' '), f.readText()))
                }
            }
            remember { reload(); true }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF2F2F7))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                if (editing == null) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Catatan", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text("${notes.size} Catatan tersimpan", fontSize = 12.sp, color = Color(0xFF6C6C70))
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(notes, key = { it.file.absolutePath }) { n ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .clickable { editing = n; editBody = n.body }
                                        .padding(14.dp)
                                ) {
                                    Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color.Black)
                                    Text(n.body.lines().firstOrNull().orEmpty(), fontSize = 12.sp, color = Color(0xFF6C6C70), maxLines = 1)
                                }
                            }
                        }
                        Spacer(Modifier.height(68.dp))
                    }
                } else {
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "‹ Catatan",
                                color = Color(0xFFFF9500),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    editing?.file?.writeText(editBody)
                                    editing = null
                                    reload()
                                }
                            )
                            Text("Simpan", color = Color(0xFFFF9500), fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                                editing?.file?.writeText(editBody)
                                editing = null
                                reload()
                            })
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(editing!!.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editBody,
                            onValueChange = { editBody = it },
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 72.dp)
                        )
                    }
                }

                CompactFloatingTabBar(
                    items = listOf(GlassTabItem("list", "Semua"), GlassTabItem("new", "+ Baru")),
                    selectedId = if (editing == null) "list" else "new",
                    onSelect = { id ->
                        if (id == "new") {
                            val f = File(notesDir, "Catatan_${System.currentTimeMillis() % 10000}.txt")
                            f.writeText("")
                            reload()
                            val created = LocalNote(f, f.nameWithoutExtension, "")
                            editing = created
                            editBody = ""
                        } else {
                            editing?.file?.writeText(editBody)
                            editing = null
                            reload()
                        }
                    },
                    config = config,
                    accentColor = Color(0xFFFF9500),
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
