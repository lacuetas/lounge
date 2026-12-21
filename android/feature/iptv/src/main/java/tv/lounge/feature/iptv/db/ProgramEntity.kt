package tv.lounge.feature.iptv.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "iptv_programs",
    indices = [
        Index(value = ["channelEpgId", "startTimeMs"]),
        Index(value = ["endTimeMs"])
    ]
)
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelEpgId: String,
    val title: String,
    val description: String? = null,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val category: String? = null
)
