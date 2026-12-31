package com.glass27.recorder

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.glass27.ui.CompactFloatingTabBar
import com.glass27.ui.GlassTabItem
import com.glass27.ui.LiquidGlassConfig
import com.glass27.ui.LiquidGlassSettingsStore
import com.glass27.ui.LiquidGlassSurface
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VoiceMemo(
    val file: File,
    val title: String,
    val createdAt: String
)

/**
 * Built-in iOS 27 Voice Memos / Perekam Suara app for Redmi Note 8 (ginkgo).
 * Features real AAC audio recording via MediaRecorder, live waveform bars,
 * playback via MediaPlayer, and the compact floating Liquid Glass bottom bar.
 */
class RecorderActivity : ComponentActivity() {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled inline on next tap */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val glassConfig = LiquidGlassSettingsStore.load(this)
        setContent {
            VoiceMemosScreen(
                glassConfig = glassConfig,
                recordingsDir = getExternalFilesDir("Recordings") ?: filesDir,
                onStartRecord = ::startRecording,
                onStopRecord = ::stopRecording,
                onReadAmplitude = { recorder?.maxAmplitude ?: 0 },
                onPlayMemo = ::playMemo
            )
        }
    }

    private fun startRecording(target: File): Boolean {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
            return false
        }
        return runCatching {
            recorder = MediaRecorder(this).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(target.absolutePath)
                prepare()
                start()
            }
            true
        }.getOrDefault(false)
    }

    private fun stopRecording() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
    }

    private fun playMemo(file: File) {
        runCatching {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                start()
            }
        }
    }

    override fun onDestroy() {
        stopRecording()
        player?.release()
        super.onDestroy()
    }
}

@Composable
private fun VoiceMemosScreen(
    glassConfig: LiquidGlassConfig,
    recordingsDir: File,
    onStartRecord: (File) -> Boolean,
    onStopRecord: () -> Unit,
    onReadAmplitude: () -> Int,
    onPlayMemo: (File) -> Unit
) {
    var selectedTab by remember { mutableStateOf("all") }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableStateOf(0) }
    val waveform = remember { mutableStateListOf<Float>() }
    val memos = remember { mutableStateListOf<VoiceMemo>() }

    fun reloadMemos() {
        memos.clear()
        val fmt = SimpleDateFormat("dd MMM • HH:mm", Locale("id", "ID"))
        recordingsDir.listFiles { f -> f.extension == "m4a" }
            ?.sortedByDescending { it.lastModified() }
            ?.forEach { file ->
                memos.add(
                    VoiceMemo(
                        file = file,
                        title = file.nameWithoutExtension,
                        createdAt = fmt.format(Date(file.lastModified()))
                    )
                )
            }
    }

    LaunchedEffect(Unit) { reloadMemos() }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        elapsedSec = 0
        waveform.clear()
        var ticks = 0
        while (isRecording) {
            delay(100L)
            ticks++
            if (ticks % 10 == 0) elapsedSec++
            val norm = (onReadAmplitude() / 24_000f).coerceIn(0.12f, 1f)
            waveform.add(norm)
            if (waveform.size > 44) waveform.removeAt(0)
        }
    }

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
            Text(
                text = "Perekam Suara",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Text(
                text = "${memos.size} Rekaman • Audio AAC 44.1 kHz",
                fontSize = 12.sp,
                color = Color(0xFF6C6C70)
            )
            Spacer(Modifier.height(14.dp))

            // Recordings list
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(memos, key = { it.file.absolutePath }) { memo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .clickable { onPlayMemo(memo.file) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(memo.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(memo.createdAt, fontSize = 12.sp, color = Color(0xFF6C6C70))
                        }
                        Text("Putar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFFF3B30))
                    }
                }
            }

            // Live Waveform & iOS 27 Record Button Deck
            LiquidGlassSurface(
                config = glassConfig,
                shape = RoundedCornerShape(28.dp),
                tintColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 66.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isRecording) Color(0xFFFF3B30) else Color.Black
                    )
                    Spacer(Modifier.height(10.dp))

                    // Live amplitude bars
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        val barCount = 44
                        val spacing = size.width / barCount
                        waveform.forEachIndexed { idx, amp ->
                            val barH = size.height * amp
                            drawRoundRect(
                                color = Color(0xFFFF3B30),
                                topLeft = Offset(idx * spacing + 2f, (size.height - barH) / 2f),
                                size = Size((spacing - 4f).coerceAtLeast(3f), barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE5E5EA))
                            .clickable {
                                if (isRecording) {
                                    onStopRecord()
                                    isRecording = false
                                    reloadMemos()
                                } else {
                                    recordingsDir.mkdirs()
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                                    val out = File(recordingsDir, "Rekaman_$stamp.m4a")
                                    if (onStartRecord(out)) isRecording = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isRecording) 22.dp else 46.dp)
                                .clip(if (isRecording) RoundedCornerShape(6.dp) else CircleShape)
                                .background(Color(0xFFFF3B30))
                        )
                    }
                }
            }
        }

        // Compact Floating Liquid Glass Bottom Pill Bar
        CompactFloatingTabBar(
            items = listOf(
                GlassTabItem("all", "Semua"),
                GlassTabItem("fav", "Favorit")
            ),
            selectedId = selectedTab,
            onSelect = { selectedTab = it },
            config = glassConfig,
            accentColor = Color(0xFFFF3B30),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
