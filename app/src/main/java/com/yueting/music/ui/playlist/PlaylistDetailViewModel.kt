package com.yueting.music.ui.playlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.PlaylistWithSongs
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistDetailViewModel(
    app: Application,
    private val playlistId: Long,
) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    val detail: StateFlow<PlaylistWithSongs?> = repo.playlistSongs(playlistId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val downloadedIds: StateFlow<Set<Long>> = repo.downloadedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favoriteIds: StateFlow<Set<Long>> = repo.favoriteIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { repo.toggleFavoriteSong(songId) }
    }

    /** 歌单内曲目上移/下移（排序持久化）。 */
    fun reorder(songId: Long, delta: Int) {
        viewModelScope.launch { repo.reorderPlaylistSong(playlistId, songId, delta) }
    }

    fun addSongs(songIds: List<Long>) {
        viewModelScope.launch { repo.addSongsToPlaylist(playlistId, songIds) }
    }

    fun removeSong(songId: Long) {
        viewModelScope.launch { repo.removeSongFromPlaylist(playlistId, songId) }
    }

    fun updatePlaylist(name: String, description: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val current = detail.value?.playlist ?: return@launch
            repo.updatePlaylist(current.copy(name = name, description = description))
            onDone()
        }
    }

    fun deletePlaylist(onDone: () -> Unit) {
        viewModelScope.launch {
            val current = detail.value?.playlist ?: return@launch
            repo.deletePlaylist(current)
            onDone()
        }
    }

    fun downloadAll(songs: List<com.yueting.music.data.Song>) {
        songs.forEach { com.yueting.music.download.DownloadQueue.start(getApplication(), it) }
    }

    fun toggleFavoritePlaylist() {
        viewModelScope.launch {
            detail.value?.playlist?.let { repo.toggleFavoritePlaylist(it.id) }
        }
    }

    companion object {
        fun provideFactory(playlistId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                    val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                    return PlaylistDetailViewModel(app, playlistId) as T
                }
            }
    }
}
