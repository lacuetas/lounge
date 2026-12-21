package tv.lounge.feature.iptv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0F13))
            .padding(24.dp)
    ) {
        // Header + sync status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Live TV", color = Color.White)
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
                        Text(
                            text = if (channels.isEmpty()) "No channels synced yet." else "Select a channel to watch.",
                            color = Color(0xFFB0B3B8)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF3A7AFE) else Color(0xFF23262F))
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF2A3245) else Color(0xFF181A20))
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
