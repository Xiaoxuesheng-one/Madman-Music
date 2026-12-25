package com.yueting.music.ui.mine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MineViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    val favorites: StateFlow<List<Song>> = repo.favoriteSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoritedPlaylists: StateFlow<List<com.yueting.music.data.PlaylistDao.PlaylistSummary>> =
        repo.favoritedSummaries
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedIds: StateFlow<Set<Long>> = repo.downloadedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val userPlaylists: StateFlow<List<com.yueting.music.data.PlaylistDao.PlaylistSummary>> =
        repo.playlistSummaries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun createPlaylist(name: String, description: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.createPlaylist(name, description)
            onDone()
        }
    }

    fun updatePlaylist(id: Long, name: String, description: String) {
        viewModelScope.launch {
            val existing = repo.getPlaylist(id) ?: return@launch
            repo.updatePlaylist(existing.copy(name = name, description = description))
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            val existing = repo.getPlaylist(id) ?: return@launch
            repo.deletePlaylist(existing)
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { repo.toggleFavoriteSong(songId) }
    }

    private val _downloadedCount = MutableStateFlow(0)
    val downloadedCount: StateFlow<Int> = _downloadedCount

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes

    init {
        viewModelScope.launch {
            repo.downloadedSongs.collect { list ->
                _downloadedCount.value = list.size
                _storageBytes.value = withContext(Dispatchers.IO) {
                    list.sumOf { runCatching { File(it.filePath).length() }.getOrDefault(0L) }
                }
            }
        }
    }
}
