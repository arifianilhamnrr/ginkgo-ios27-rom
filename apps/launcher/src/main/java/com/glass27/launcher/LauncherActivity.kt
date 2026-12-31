package com.glass27.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.glass27.ui.LiquidGlassConfig
import com.glass27.ui.LiquidGlassSettingsStore
import com.glass27.ui.LiquidGlassSurface

data class InstalledApp(
    val label: String,
    val packageName: String,
    val launchIntent: Intent
)

/**
 * Pure iOS 27 Home Screen Launcher for Redmi Note 8 (ginkgo) / LineageOS 24.0.
 * - Zero App Drawer (all installed apps live directly on Home Screen pages)
 * - Compact Liquid Glass "Cari" Spotlight search pill above the Dock
 * - Floating iOS 27 Liquid Glass Dock with Real-Time Blur ON/OFF support
 */
class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val apps = loadLaunchableApps()
        val glassConfig = LiquidGlassSettingsStore.load(this)

        setContent {
            IOS27HomeScreen(
                apps = apps,
                glassConfig = glassConfig,
                onLaunch = { app -> startActivity(app.launchIntent) }
            )
        }
    }

    private fun loadLaunchableApps(): List<InstalledApp> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val pkg = info.activityInfo.packageName
                val launch = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
                InstalledApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = pkg,
                    launchIntent = launch
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}

@Composable
private fun IOS27HomeScreen(
    apps: List<InstalledApp>,
    glassConfig: LiquidGlassConfig,
    onLaunch: (InstalledApp) -> Unit
) {
    val context = LocalContext.current
    var spotlightOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val dockApps = remember(apps) { apps.take(4) }
    val gridApps = remember(apps, searchQuery, spotlightOpen) {
        val base = apps.drop(4)
        if (spotlightOpen && searchQuery.isNotBlank()) {
            apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
        } else {
            base
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (spotlightOpen) {
                LiquidGlassSurface(
                    config = glassConfig,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari aplikasi...", color = Color.White.copy(alpha = 0.75f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            // Home Screen 4-column App Grid (no Android App Drawer)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(gridApps, key = { it.packageName }) { app ->
                    val iconBitmap = remember(app.packageName) {
                        runCatching {
                            context.packageManager.getApplicationIcon(app.packageName)
                                .toBitmap(128, 128)
                                .asImageBitmap()
                        }.getOrNull()
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onLaunch(app) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = app.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Compact iOS 27 Spotlight "Cari" Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    config = glassConfig,
                    shape = CircleShape,
                    modifier = Modifier
                        .wrapContentWidth()
                        .clickable {
                            spotlightOpen = !spotlightOpen
                            if (!spotlightOpen) searchQuery = ""
                        }
                ) {
                    Text(
                        text = if (spotlightOpen) "Tutup Cari" else "Cari",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Authentic iOS 27 Liquid Glass Home Dock
            LiquidGlassSurface(
                config = glassConfig,
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        val iconBitmap = remember(app.packageName) {
                            runCatching {
                                context.packageManager.getApplicationIcon(app.packageName)
                                    .toBitmap(128, 128)
                                    .asImageBitmap()
                            }.getOrNull()
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .clickable { onLaunch(app) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
