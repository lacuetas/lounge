package tv.lounge.feature.iptv.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Text
import tv.lounge.feature.iptv.db.ChannelEntity
import tv.lounge.feature.iptv.db.ProgramEntity
import tv.lounge.feature.iptv.player.LiveStreamPlayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgDark = Color(0xFF0B0E14)
private val PanelDark = Color(0xFF131822)
private val CardDark = Color(0xFF1A2230)
private val AccentCyan = Color(0xFF2CD3E1)
private val AccentCyanSoft = Color(0xFF173D47)
private val TextMuted = Color(0xFF8E9BAE)

@Composable
fun LiveTvScreen(
    modifier: Modifier = Modifier,
    viewModel: IptvViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lounge_iptv_prefs", Context.MODE_PRIVATE) }

    val groups by viewModel.groups.collectAsState()
    val selectedGroup by viewModel.selectedGroup.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val selectedChannel by viewModel.selectedChannel.collectAsState()
    val upcomingPrograms by viewModel.upcomingPrograms.collectAsState()
    val syncState by viewModel.syncState.collectAsState()

    var showSyncDialog by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }

    if (isFullscreen && selectedChannel != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            LiveStreamPlayer(
                streamUrl = selectedChannel!!.streamUrl,
                modifier = Modifier.fillMaxSize()
            )
            ActionButton(
                label = "Exit Fullscreen",
                primary = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp),
                onClick = { isFullscreen = false }
            )
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Category Rail (Mockup style)
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(PanelDark)
                .padding(12.dp)
        ) {
            Text(
                text = "LOUNGE LIVE",
                color = AccentCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    CategoryItem(
                        label = "All Channels",
                        selected = selectedGroup == null,
                        onClick = { viewModel.selectGroup(null) }
                    )
                }
                items(groups) { group ->
                    CategoryItem(
                        label = group,
                        selected = selectedGroup == group,
                        onClick = { viewModel.selectGroup(group) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            ActionButton(
                label = if (syncState.isSyncing) "Syncing..." else "Sync / Settings",
                primary = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showSyncDialog = true }
            )
        }

        // Right Main Content: Hero Preview + Channel/EPG Grid
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Hero Preview Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PanelDark)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val active = selectedChannel
                Box(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (active != null) {
                        LiveStreamPlayer(
                            streamUrl = active.streamUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = if (channels.isEmpty()) "No playlist synced" else "Select a channel",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val subtitle = syncState.errorMessage
                            ?: syncState.statusMessage
                            ?: if (active != null) "CH ${active.channelNumber} • ${active.groupTitle ?: "Live"}" else "${channels.size} channels loaded"
                        Text(
                            text = subtitle,
                            color = AccentCyan,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = active?.name ?: "Live TV Guide",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val nowPlaying = upcomingPrograms.firstOrNull()
                        if (nowPlaying != null) {
                            Text(
                                text = nowPlaying.title,
                                color = Color(0xFFD5DCE6),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (channels.isEmpty()) {
                            Text(
                                text = "Open Sync / Settings to add your Xtream Codes login or M3U link.",
                                color = TextMuted,
                                fontSize = 14.sp,
                                maxLines = 2
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (active != null) {
                            ActionButton(
                                label = "Watch Fullscreen",
                                primary = true,
                                onClick = { isFullscreen = true }
                            )
                        } else {
                            ActionButton(
                                label = "Add Xtream / M3U",
                                primary = true,
                                onClick = { showSyncDialog = true }
                            )
                        }
                        ActionButton(
                            label = "Sync / Settings",
                            primary = false,
                            onClick = { showSyncDialog = true }
                        )
                    }
                }
            }

            // Bottom Channel & EPG Timeline Rows
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(channels, key = { it.id }) { channel ->
                    val isSelected = selectedChannel?.id == channel.id
                    ChannelGuideRow(
                        channel = channel,
                        selected = isSelected,
                        programs = if (isSelected) upcomingPrograms else emptyList(),
                        onClick = {
                            if (isSelected) {
                                isFullscreen = true
                            } else {
                                viewModel.selectChannel(channel)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showSyncDialog) {
        SyncSettingsDialog(
            initialUseXtream = prefs.getBoolean("use_xtream", true),
            initialServerUrl = prefs.getString("server_url", "") ?: "",
            initialUsername = prefs.getString("username", "") ?: "",
            initialPassword = prefs.getString("password", "") ?: "",
            initialM3uUrl = prefs.getString("m3u_url", "") ?: "",
            initialEpgUrl = prefs.getString("epg_url", "") ?: "",
            onDismiss = { showSyncDialog = false },
            onSyncXtream = { baseUrl, user, pass, epgUrl ->
                prefs.edit()
                    .putBoolean("use_xtream", true)
                    .putString("server_url", baseUrl)
                    .putString("username", user)
                    .putString("password", pass)
                    .putString("epg_url", epgUrl)
                    .apply()
                showSyncDialog = false
                viewModel.syncXtreamAndEpg(baseUrl, user, pass, epgUrl.ifBlank { null })
            },
            onSyncM3u = { m3uUrl, epgUrl ->
                prefs.edit()
                    .putBoolean("use_xtream", false)
                    .putString("m3u_url", m3uUrl)
                    .putString("epg_url", epgUrl)
                    .apply()
                showSyncDialog = false
                viewModel.syncM3uAndEpg(m3uUrl, epgUrl.ifBlank { null })
            }
        )
    }
}

@Composable
private fun CategoryItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentCyanSoft else Color.Transparent)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) AccentCyan else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = if (selected || focused) Color.White else TextMuted,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChannelGuideRow(
    channel: ChannelEntity,
    selected: Boolean,
    programs: List<ProgramEntity>,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF192B36) else PanelDark)
            .border(
                width = if (focused || selected) 2.dp else 1.dp,
                color = when {
                    focused -> AccentCyan
                    selected -> AccentCyan.copy(alpha = 0.6f)
                    else -> Color(0xFF232C3B)
                },
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.width(190.dp)) {
            Text(
                text = "${channel.channelNumber}",
                color = TextMuted,
                fontSize = 12.sp
            )
            Text(
                text = channel.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (programs.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(programs.take(6), key = { it.id }) { program ->
                    val range = "${timeFormat.format(Date(program.startTimeMs))} – ${timeFormat.format(Date(program.endTimeMs))}"
                    Column(
                        modifier = Modifier
                            .width(240.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardDark)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = program.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = range,
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardDark.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (selected) "Press OK again for fullscreen" else (channel.groupTitle ?: "Live Broadcast"),
                    color = TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SyncSettingsDialog(
    initialUseXtream: Boolean,
    initialServerUrl: String,
    initialUsername: String,
    initialPassword: String,
    initialM3uUrl: String,
    initialEpgUrl: String,
    onDismiss: () -> Unit,
    onSyncXtream: (baseUrl: String, username: String, password: String, epgUrl: String) -> Unit,
    onSyncM3u: (m3uUrl: String, epgUrl: String) -> Unit
) {
    var useXtream by remember { mutableStateOf(initialUseXtream) }
    var serverUrl by remember { mutableStateOf(initialServerUrl) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var m3uUrl by remember { mutableStateOf(initialM3uUrl) }
    var epgUrl by remember { mutableStateOf(initialEpgUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(540.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PanelDark)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "IPTV Sync Settings",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(
                    label = "Xtream Codes",
                    primary = useXtream,
                    onClick = { useXtream = true }
                )
                ActionButton(
                    label = "M3U Playlist",
                    primary = !useXtream,
                    onClick = { useXtream = false }
                )
            }

            if (useXtream) {
                TvTextField(
                    label = "Server URL (e.g. http://example.com:8080)",
                    value = serverUrl,
                    onValueChange = { serverUrl = it }
                )
                TvTextField(
                    label = "Username",
                    value = username,
                    onValueChange = { username = it }
                )
                TvTextField(
                    label = "Password",
                    value = password,
                    onValueChange = { password = it },
                    isPassword = true
                )
                TvTextField(
                    label = "Custom XMLTV EPG URL (optional)",
                    value = epgUrl,
                    onValueChange = { epgUrl = it }
                )
            } else {
                TvTextField(
                    label = "M3U Playlist URL",
                    value = m3uUrl,
                    onValueChange = { m3uUrl = it }
                )
                TvTextField(
                    label = "XMLTV EPG URL (optional)",
                    value = epgUrl,
                    onValueChange = { epgUrl = it }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ActionButton(
                    label = "Cancel",
                    primary = false,
                    onClick = onDismiss
                )
                Spacer(modifier = Modifier.width(8.dp))
                ActionButton(
                    label = "Save & Sync",
                    primary = true,
                    onClick = {
                        if (useXtream) {
                            if (serverUrl.isNotBlank() && username.isNotBlank()) {
                                onSyncXtream(serverUrl.trim(), username.trim(), password.trim(), epgUrl.trim())
                            }
                        } else {
                            if (m3uUrl.isNotBlank()) {
                                onSyncM3u(m3uUrl.trim(), epgUrl.trim())
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TvTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, color = TextMuted, fontSize = 12.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(BgDark)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) AccentCyan else Color(0xFF2B3547),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(AccentCyan),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (primary) AccentCyan else CardDark)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (primary) Color(0xFF081018) else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
