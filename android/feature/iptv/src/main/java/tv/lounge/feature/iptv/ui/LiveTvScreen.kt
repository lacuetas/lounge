package tv.lounge.feature.iptv.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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

@Composable
fun LiveTvScreen(
    modifier: Modifier = Modifier,
    viewModel: IptvViewModel = viewModel()
) {
    val groups by viewModel.groups.collectAsState()
    val selectedGroup by viewModel.selectedGroup.collectAsState()
    val channels by viewModel.channels.collectAsState()
    val selectedChannel by viewModel.selectedChannel.collectAsState()
    val upcomingPrograms by viewModel.upcomingPrograms.collectAsState()
    val syncState by viewModel.syncState.collectAsState()

    var showSyncDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F13))
            .padding(24.dp)
    ) {
        // Header + sync status + Sync button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Live TV", color = Color.White)
                Spacer(modifier = Modifier.width(16.dp))
                GroupChip(
                    label = if (syncState.isSyncing) "Syncing..." else "Sync / Settings",
                    selected = showSyncDialog,
                    onClick = { showSyncDialog = true }
                )
            }
            val statusText = syncState.errorMessage ?: syncState.statusMessage ?: "${channels.size} channels"
            Text(text = statusText, color = Color(0xFFB0B3B8))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Group filter chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                GroupChip(
                    label = "All",
                    selected = selectedGroup == null,
                    onClick = { viewModel.selectGroup(null) }
                )
            }
            items(groups) { group ->
                GroupChip(
                    label = group,
                    selected = selectedGroup == group,
                    onClick = { viewModel.selectGroup(group) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main split view: channel list on left, player + EPG on right
        Row(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .width(340.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(channels, key = { it.id }) { channel ->
                    ChannelRow(
                        channel = channel,
                        selected = selectedChannel?.id == channel.id,
                        onClick = { viewModel.selectChannel(channel) }
                    )
                }
            }

            Spacer(modifier = Modifier.width(20.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val active = selectedChannel
                if (active != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        LiveStreamPlayer(
                            streamUrl = active.streamUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = active.name, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(upcomingPrograms, key = { it.id }) { program ->
                            ProgramRow(program = program)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF181A20)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (channels.isEmpty()) "No channels synced yet." else "Select a channel to watch.",
                                color = Color(0xFFB0B3B8)
                            )
                            if (channels.isEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                GroupChip(
                                    label = "Add Playlist / Xtream",
                                    selected = true,
                                    onClick = { showSyncDialog = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSyncDialog) {
        SyncSettingsDialog(
            onDismiss = { showSyncDialog = false },
            onSyncXtream = { baseUrl, user, pass, epgUrl ->
                showSyncDialog = false
                viewModel.syncXtreamAndEpg(baseUrl, user, pass, epgUrl.ifBlank { null })
            },
            onSyncM3u = { m3uUrl, epgUrl ->
                showSyncDialog = false
                viewModel.syncM3uAndEpg(m3uUrl, epgUrl.ifBlank { null })
            }
        )
    }
}

@Composable
private fun SyncSettingsDialog(
    onDismiss: () -> Unit,
    onSyncXtream: (baseUrl: String, username: String, password: String, epgUrl: String) -> Unit,
    onSyncM3u: (m3uUrl: String, epgUrl: String) -> Unit
) {
    var useXtream by remember { mutableStateOf(true) }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF181A20))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "IPTV Sync Settings", color = Color.White)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupChip(
                    label = "Xtream Codes",
                    selected = useXtream,
                    onClick = { useXtream = true }
                )
                GroupChip(
                    label = "M3U Playlist",
                    selected = !useXtream,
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

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                GroupChip(
                    label = "Cancel",
                    selected = false,
                    onClick = onDismiss
                )
                Spacer(modifier = Modifier.width(8.dp))
                GroupChip(
                    label = "Save & Sync",
                    selected = true,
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
        Text(text = label, color = Color(0xFFB0B3B8))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0E0F13))
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) Color(0xFF3A7AFE) else Color(0xFF2E323D),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                cursorBrush = SolidColor(Color(0xFF3A7AFE)),
                visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
    }
}

@Composable
private fun GroupChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF3A7AFE) else Color(0xFF23262F))
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color.White else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text = label, color = Color.White)
    }
}

@Composable
private fun ChannelRow(
    channel: ChannelEntity,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF2A3245) else Color(0xFF181A20))
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Color(0xFF3A7AFE) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${channel.channelNumber}",
            color = Color(0xFF8E929B),
            modifier = Modifier.width(36.dp)
        )
        Text(
            text = channel.name,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ProgramRow(program: ProgramEntity) {
    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    val range = "${timeFormat.format(Date(program.startTimeMs))} – ${timeFormat.format(Date(program.endTimeMs))}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF181A20))
            .padding(12.dp)
    ) {
        Text(text = "$range  •  ${program.title}", color = Color.White)
        if (!program.description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = program.description, color = Color(0xFF9EA2AB))
        }
    }
}
