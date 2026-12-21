package tv.lounge.feature.iptv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tv.lounge.feature.iptv.data.IptvRepository
import tv.lounge.feature.iptv.db.ChannelEntity
import tv.lounge.feature.iptv.db.IptvDatabase
import tv.lounge.feature.iptv.db.ProgramEntity

data class IptvSyncState(
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class IptvViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = IptvDatabase.getInstance(application).iptvDao()
    private val repository = IptvRepository(dao)

    val groups: StateFlow<List<String>> = dao.observeGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedGroup = MutableStateFlow<String?>(null)
    val selectedGroup: StateFlow<String?> = _selectedGroup

    val channels: StateFlow<List<ChannelEntity>> = _selectedGroup
        .flatMapLatest { group ->
            if (group == null) dao.observeAllChannels() else dao.observeChannelsByGroup(group)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedChannel = MutableStateFlow<ChannelEntity?>(null)
    val selectedChannel: StateFlow<ChannelEntity?> = _selectedChannel

    private val _upcomingPrograms = MutableStateFlow<List<ProgramEntity>>(emptyList())
    val upcomingPrograms: StateFlow<List<ProgramEntity>> = _upcomingPrograms

    private val _syncState = MutableStateFlow(IptvSyncState())
    val syncState: StateFlow<IptvSyncState> = _syncState

    fun selectGroup(group: String?) {
        _selectedGroup.value = group
    }

    fun selectChannel(channel: ChannelEntity) {
        _selectedChannel.value = channel
        val epgId = channel.epgId
        if (epgId.isNullOrBlank()) {
            _upcomingPrograms.value = emptyList()
            return
        }
        viewModelScope.launch {
            _upcomingPrograms.value = dao.getUpcomingPrograms(epgId, System.currentTimeMillis())
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            dao.setFavorite(channel.id, !channel.isFavorite)
        }
    }

    fun syncM3uAndEpg(m3uUrl: String, epgUrl: String?) {
        viewModelScope.launch {
            _syncState.value = IptvSyncState(isSyncing = true, statusMessage = "Syncing playlist...")
            val playlistResult = repository.syncM3u(m3uUrl)
            if (playlistResult.isFailure) {
                _syncState.value = IptvSyncState(
                    isSyncing = false,
                    errorMessage = playlistResult.exceptionOrNull()?.message ?: "Playlist sync failed"
                )
                return@launch
            }
            val channelCount = playlistResult.getOrDefault(0)
            var message = "Loaded $channelCount channels"

            if (!epgUrl.isNullOrBlank()) {
                _syncState.value = IptvSyncState(isSyncing = true, statusMessage = "$message. Syncing EPG...")
                val epgResult = repository.syncEpg(epgUrl)
                message = if (epgResult.isSuccess) {
                    "$message,${epgResult.getOrDefault(0)} EPG entries"
                } else {
                    "$message (EPG failed:${epgResult.exceptionOrNull()?.message})"
                }
            }

            _syncState.value = IptvSyncState(isSyncing = false, statusMessage = message)
        }
    }

    fun syncXtreamAndEpg(baseUrl: String, username: String, password: String, epgUrl: String? = null) {
        viewModelScope.launch {
            _syncState.value = IptvSyncState(isSyncing = true, statusMessage = "Syncing Xtream live streams...")
            val result = repository.syncXtreamLive(baseUrl, username, password)
            if (result.isFailure) {
                _syncState.value = IptvSyncState(
                    isSyncing = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Xtream sync failed"
                )
                return@launch
            }
            val count = result.getOrDefault(0)
            var message = "Loaded $count live channels"

            val resolvedEpg = epgUrl?.takeIf { it.isNotBlank() }
                ?: "${baseUrl.trimEnd('/')}/xmltv.php?username=$username&password=$password"
            _syncState.value = IptvSyncState(isSyncing = true, statusMessage = "$message. Syncing EPG...")
            val epgResult = repository.syncEpg(resolvedEpg)
            message = if (epgResult.isSuccess) {
                "$message,${epgResult.getOrDefault(0)} EPG entries"
            } else {
                "$message (EPG failed:${epgResult.exceptionOrNull()?.message})"
            }

            _syncState.value = IptvSyncState(isSyncing = false, statusMessage = message)
        }
    }
}
