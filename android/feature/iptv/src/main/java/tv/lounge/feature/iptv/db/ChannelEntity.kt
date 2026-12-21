package tv.lounge.feature.iptv.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "iptv_channels",
    indices = [Index(value = ["groupName"]), Index(value = ["epgId"])]
)
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupName: String = "Uncategorized",
    val epgId: String? = null,
    val channelNumber: Int = 0,
    val isFavorite: Boolean = false
)
