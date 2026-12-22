package tv.lounge.feature.iptv.ui

import android.content.Intent
import android.content.pm.ResolveInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

private val AppsBg = Color(0xFF0B0E14)
private val AppsCard = Color(0xFF151C28)
private val AppsAccent = Color(0xFF2CD3E1)
private val AppsMuted = Color(0xFF8E9BAE)

private data class InstalledApp(
    val label: String,
    val packageName: String,
    val isMedia: Boolean
)

@Composable
fun AppsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pm = context.packageManager

    val apps = remember {
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val seen = mutableSetOf<String>()
        val results = mutableListOf<ResolveInfo>()
        for (intent in listOf(leanback, launcher)) {
            for (info in pm.queryIntentActivities(intent, 0)) {
                val pkg = info.activityInfo.packageName
                if (pkg != context.packageName && seen.add(pkg)) {
                    results.add(info)
                }
            }
        }
        val mediaKeywords = listOf(
            "youtube", "netflix", "prime", "amazon", "disney", "plex",
            "jellyfin", "spotify", "vlc", "kodi", "hulu", "max", "tv",
            "video", "media", "music", "stream", "tubi", "pluto"
        )
        results.map { info ->
            val label = info.loadLabel(pm).toString()
            val lower = (label + " " + info.activityInfo.packageName).lowercase()
            InstalledApp(
                label = label,
                packageName = info.activityInfo.packageName,
                isMedia = mediaKeywords.any { lower.contains(it) }
            )
        }.sortedBy { it.label.lowercase() }
    }

    val mediaApps = apps.filter { it.isMedia }
    val utilityApps = apps.filter { !it.isMedia }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppsBg)
            .padding(horizontal = 28.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        if (mediaApps.isNotEmpty()) {
            item {
                AppsSection(
                    title = "Streaming & Media",
                    apps = mediaApps,
                    onLaunch = { pkg ->
                        val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                            ?: pm.getLaunchIntentForPackage(pkg)
                        if (intent != null) context.startActivity(intent)
                    }
                )
            }
        }
        if (utilityApps.isNotEmpty()) {
            item {
                AppsSection(
                    title = "TV & Utilities",
                    apps = utilityApps,
                    onLaunch = { pkg ->
                        val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                            ?: pm.getLaunchIntentForPackage(pkg)
                        if (intent != null) context.startActivity(intent)
                    }
                )
            }
        }
    }
}

@Composable
private fun AppsSection(
    title: String,
    apps: List<InstalledApp>,
    onLaunch: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            color = Color(0xFFD5DCE6),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                AppCard(app = app, onClick = { onLaunch(app.packageName) })
            }
        }
    }
}

@Composable
private fun AppCard(
    app: InstalledApp,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 180.dp, height = 104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (focused) Color(0xFF1A2A38) else AppsCard)
                .border(
                    width = if (focused) 2.5.dp else 1.dp,
                    color = if (focused) AppsAccent else Color(0xFF232C3B),
                    shape = RoundedCornerShape(14.dp)
                )
                .onFocusChanged { focused = it.isFocused }
                .focusable()
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.label.take(1).uppercase(),
                color = if (focused) AppsAccent else Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = app.label,
            color = if (focused) Color.White else AppsMuted,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LoungeTopNav(
    activeTab: String,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Home", "Live TV", "Apps", "Settings")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .background(Color(0xFF0E131B))
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Text(
            text = "LOUNGE",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab == activeTab
                var focused by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (focused) 2.dp else 0.dp,
                            color = if (focused) AppsAccent else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tab,
                        color = if (selected || focused) Color.White else AppsMuted,
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 3.dp)
                            .background(if (selected) AppsAccent else Color.Transparent)
                    )
                }
            }
        }
    }
}
