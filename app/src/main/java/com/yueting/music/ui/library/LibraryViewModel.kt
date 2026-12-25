package com.yueting.music.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** P03 曲库浏览：曲风筛选、排序、榜单与新歌、曲目列表。 */
class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    enum class Sort { DEFAULT, NEWEST, LONGEST }

    private val _genre = MutableStateFlow<String?>(null)
    val genre: StateFlow<String?> = _genre

    private val _sort = MutableStateFlow(Sort.DEFAULT)
    val sort: StateFlow<Sort> = _sort

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    val songs: StateFlow<List<Song>> = repo.allSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val charts: StateFlow<List<com.yueting.music.data.PlaylistDao.PlaylistSummary>> =
        repo.chartSummaries.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedIds: StateFlow<Set<Long>> = repo.downloadedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val favoriteIds: StateFlow<Set<Long>> = repo.favoriteIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { repo.toggleFavoriteSong(song.id) }
    }

    val genres: StateFlow<List<String>> = songs.map { list ->
        list.map { it.genre }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 当前筛选 + 排序后的曲目列表。 */
    val filtered: StateFlow<List<Song>> = combine(
        songs, genre, sort, query,
    ) { list, g, s, q ->
        val base = list
            .let { if (g == null) it else it.filter { song -> song.genre == g } }
            .let {
                if (q.isBlank()) it else it.filter {
                    song -> song.title.contains(q, true) || song.artist.contains(q, true)
                }
            }
        when (s) {
            Sort.DEFAULT -> base
            Sort.NEWEST -> base.sortedByDescending { it.id }
            Sort.LONGEST -> base.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 新歌上架（id 倒序前 6）。 */
    val newest: StateFlow<List<Song>> = songs.map { list ->
        list.sortedByDescending { it.id }.take(6)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setGenre(g: String?) {
        _genre.value = g
    }

    fun setSort(s: Sort) {
        _sort.value = s
    }

    fun setQuery(q: String) {
        _query.value = q
    }
}
