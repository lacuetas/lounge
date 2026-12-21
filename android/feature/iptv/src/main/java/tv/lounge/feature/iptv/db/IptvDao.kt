package tv.lounge.feature.iptv.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IptvDao {

    @Query("SELECT * FROM iptv_channels ORDER BY channelNumber ASC, name ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM iptv_channels WHERE groupName = :group ORDER BY channelNumber ASC, name ASC")
    fun observeChannelsByGroup(group: String): Flow<List<ChannelEntity>>

    @Query("SELECT DISTINCT groupName FROM iptv_channels ORDER BY groupName ASC")
    fun observeGroups(): Flow<List<String>>

    @Query("SELECT * FROM iptv_programs WHERE channelEpgId = :epgId AND endTimeMs > :nowMs ORDER BY startTimeMs ASC LIMIT :limit")
    suspend fun getUpcomingPrograms(epgId: String, nowMs: Long, limit: Int = 10): List<ProgramEntity>

    @Query("SELECT * FROM iptv_programs WHERE startTimeMs <= :windowEndMs AND endTimeMs >= :windowStartMs ORDER BY startTimeMs ASC")
    fun observeProgramsInWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<ProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(programs: List<ProgramEntity>)

    @Query("DELETE FROM iptv_channels")
    suspend fun clearChannels()

    @Query("DELETE FROM iptv_programs")
    suspend fun clearPrograms()

    @Query("DELETE FROM iptv_programs WHERE endTimeMs < :cutoffMs")
    suspend fun pruneOldPrograms(cutoffMs: Long)

    @Query("UPDATE iptv_channels SET isFavorite = :favorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: String, favorite: Boolean)

    @Transaction
    suspend fun replaceAllChannels(channels: List<ChannelEntity>) {
        clearChannels()
        upsertChannels(channels)
    }
}
