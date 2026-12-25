package com.yueting.music.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import com.yueting.music.player.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    val allSongs: StateFlow<List<Song>> = repo.allSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentSong: StateFlow<Song?> = combine(
        allSongs,
        PlaybackUiState.currentSongId,
    ) { songs, id ->
        id?.let { songId -> songs.find { it.id == songId } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val downloadedIds: StateFlow<Set<Long>> = repo.downloadedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favoriteIds: StateFlow<Set<Long>> = repo.favoriteIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { repo.toggleFavoriteSong(songId) }
    }

    /** 歌词时间偏移（持久化偏好，M4/M8）。 */
    val lyricOffset: StateFlow<Long> = repo.observePref("lyric_offset", "0")
        .map { it.toLongOrNull() ?: 0L }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    fun setLyricOffset(ms: Long) {
        viewModelScope.launch { repo.setPref("lyric_offset", ms.toString()) }
    }
}
