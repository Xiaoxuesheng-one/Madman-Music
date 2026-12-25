package com.yueting.music.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import com.yueting.music.util.Recommendations
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    data class HomeUiState(
        val loading: Boolean = true,
        val songs: List<Song> = emptyList(),
        val favorites: List<Song> = emptyList(),
        val historyIds: List<Long> = emptyList(),
        val downloadedIds: Set<Long> = emptySet(),
    ) {
        val hero: Song? get() = songs.firstOrNull()

        val daily: List<Song> get() = Recommendations.dailyPicks(songs, 6)

        fun personalizedWith(
            disliked: Set<Long>,
            searchBoost: Set<String> = emptySet(),
        ): List<Song> = Recommendations.personalized(
            songs, favorites, historyIds.toSet(), 8,
            disliked = disliked, searchBoost = searchBoost,
        )

        val recent: List<Song>
            get() {
                val byId = songs.associateBy { it.id }
                return historyIds.distinct().mapNotNull { byId[it] }.take(10)
            }

        val chart: List<Song>
            get() {
                val byId = songs.associateBy { it.id }
                val counts = historyIds.groupingBy { it }.eachCount()
                val fromHistory = counts.entries
                    .sortedByDescending { it.value }
                    .mapNotNull { byId[it.key] }
                val result = fromHistory.toMutableList()
                songs.forEach { if (result.size < 10 && it !in result) result.add(it) }
                return result.take(10)
            }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repo.allSongs,
        repo.favoriteSongs,
        repo.recentHistory,
        repo.downloadedIdsFlow,
    ) { songs, favorites, historyIds, downloadedIds ->
        HomeUiState(
            loading = false,
            songs = songs,
            favorites = favorites,
            historyIds = historyIds,
            downloadedIds = downloadedIds,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    val charts: StateFlow<List<com.yueting.music.data.PlaylistDao.PlaylistSummary>> =
        repo.chartSummaries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlists: StateFlow<List<com.yueting.music.data.PlaylistDao.PlaylistSummary>> =
        repo.playlistSummaries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 新歌上架（id 倒序前 6），用于首页「发现」聚合区。 */
    val newest: StateFlow<List<Song>> = repo.allSongs
        .map { list -> list.sortedByDescending { it.id }.take(6) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dislikedIds: StateFlow<Set<Long>> = repo.dislikedIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** 近期搜索词：回灌个性化推荐，形成发现闭环。 */
    val searchKeywords: StateFlow<List<String>> = repo.searchHistory
        .map { rows -> rows.map { it.keyword } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _personalizationOff = MutableStateFlow(false)
    val personalizationOff: StateFlow<Boolean> = _personalizationOff

    init {
        viewModelScope.launch {
            _personalizationOff.value = repo.getPref("personalization", "on") == "off"
        }
    }
}
