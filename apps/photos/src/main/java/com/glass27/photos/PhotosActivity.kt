package com.glass27.photos

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.glass27.ui.CompactFloatingTabBar
import com.glass27.ui.GlassTabItem
import com.glass27.ui.LiquidGlassSettingsStore

data class GalleryItem(
    val id: Long,
    val title: String,
    val uri: Uri?,
    val fallbackColors: List<Color>
)

/**
 * Built-in iOS 27 Photos / Galeri app reading real MediaStore images
 * with fullscreen viewer and CompactFloatingTabBar.
 */
class PhotosActivity : ComponentActivity() {
    private val requestMedia = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { recreate() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val perm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val items = if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
            queryDevicePhotos().ifEmpty { samplePhotos() }
        } else {
            requestMedia.launch(perm)
            samplePhotos()
        }
        val config = LiquidGlassSettingsStore.load(this)

        setContent {
            var tab by remember { mutableStateOf("all") }
            var opened by remember { mutableStateOf<GalleryItem?>(null) }
            val ctx = LocalContext.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF2F2F7))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(top = 10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text("Perpustakaan", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text("${items.size} Foto • Galeri iOS 27", fontSize = 12.sp, color = Color(0xFF6C6C70))
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 84.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            val bmp = remember(item.uri) {
                                item.uri?.let { u ->
                                    runCatching {
                                        ctx.contentResolver.openInputStream(u)?.use { s ->
                                            BitmapFactory.decodeStream(s)?.asImageBitmap()
                                        }
                                    }.getOrNull()
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(item.fallbackColors))
                                    .clickable { opened = item },
                                contentAlignment = Alignment.BottomStart
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }
                    }
                }

                CompactFloatingTabBar(
                    items = listOf(GlassTabItem("all", "Semua"), GlassTabItem("col", "Koleksi")),
                    selectedId = tab,
                    onSelect = { tab = it },
                    config = config,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                opened?.let { current ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .clickable { opened = null }
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.85f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Brush.linearGradient(current.fallbackColors)),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(
                                text = "${current.title} (Tap untuk tutup)",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun queryDevicePhotos(): List<GalleryItem> {
        val result = mutableListOf<GalleryItem>()
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
        contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            var count = 0
            while (c.moveToNext() && count < 60) {
                val id = c.getLong(idCol)
                result.add(
                    GalleryItem(
                        id = id,
                        title = c.getString(nameCol) ?: "Foto",
                        uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                        fallbackColors = listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8))
                    )
                )
                count++
            }
        }
        return result
    }

    private fun samplePhotos(): List<GalleryItem> = listOf(
        GalleryItem(1, "Senja Bromo", null, listOf(Color(0xFF1E1B4B), Color(0xFFDB2777), Color(0xFFFB923C))),
        GalleryItem(2, "Samudra", null, listOf(Color(0xFF0369A1), Color(0xFF06B6D4))),
        GalleryItem(3, "Hutan Pinus", null, listOf(Color(0xFF022C22), Color(0xFF10B981))),
        GalleryItem(4, "Lampu Kota", null, listOf(Color(0xFF09090B), Color(0xFF4F46E5), Color(0xFFEC4899))),
        GalleryItem(5, "Kopi Pagi", null, listOf(Color(0xFF451A03), Color(0xFFD97706))),
        GalleryItem(6, "Langit Malam", null, listOf(Color(0xFF020617), Color(0xFF38BDF8)))
    )
}
