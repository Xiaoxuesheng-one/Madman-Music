package com.yueting.music.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    val hotSearches = listOf(
        "林小满", "陈屿", "NovaBand", "民谣", "电子", "爵士", "古风", "专注", "通勤", "纯音乐",
    )

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /** null → 显示搜索首页（历史 + 热搜） */
    private val _submitted = MutableStateFlow<String?>(null)
    val submitted: StateFlow<String?> = _submitted.asStateFlow()

    private val _results = MutableStateFlow(
        MusicRepository.SearchResults(emptyList(), emptyList(), emptyList(), emptyList()),
    )
    val results: StateFlow<MusicRepository.SearchResults> = _results.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** 搜索历史（实体化，支持单条删除） */
    val history: StateFlow<List<String>> = repo.searchHistory
        .map { rows -> rows.map { it.keyword } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 「仅搜本地」开关（开发文档 4.3.2 兜底切换） */
    private val _localOnly = MutableStateFlow(false)
    val localOnly: StateFlow<Boolean> = _localOnly.asStateFlow()

    val downloadedIds: StateFlow<Set<Long>> = repo.downloadedIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val allSongs: StateFlow<List<Song>> = repo.allSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteIds: StateFlow<Set<Long>> = repo.favoriteIds
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun toggleFavorite(song: Song) {
        viewModelScope.launch { repo.toggleFavoriteSong(song.id) }
    }

    private var debounceJob: Job? = null

    /** 输入防抖 300ms 的实时检索（在途请求取消）。 */
    fun onQueryChange(q: String) {
        _query.value = q
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(300)
            if (_query.value != q) return@launch
            if (q.isBlank()) {
                _results.value = MusicRepository.SearchResults(
                    emptyList(), emptyList(), emptyList(), emptyList(),
                )
            } else {
                _loading.value = true
                _results.value = repo.search(q, _localOnly.value)
                _loading.value = false
            }
        }
    }

    /** 提交搜索（键盘动作 / 联想词 / 热搜词点击）。 */
    fun submit(q: String) {
        val trimmed = q.trim()
        if (trimmed.isEmpty()) return
        _query.value = trimmed
        _submitted.value = trimmed
        viewModelScope.launch { repo.addSearchHistory(trimmed) }
        debounceJob?.cancel()
        viewModelScope.launch {
            _loading.value = true
            _results.value = repo.search(trimmed, _localOnly.value)
            _loading.value = false
        }
    }

    fun setLocalOnly(value: Boolean) {
        _localOnly.value = value
        if (_submitted.value != null) submitOrRefresh(_query.value)
    }

    private fun submitOrRefresh(q: String) {
        if (q.isBlank()) return
        _submitted.value = q
        viewModelScope.launch {
            _loading.value = true
            _results.value = repo.search(q, _localOnly.value)
            _loading.value = false
        }
    }

    fun backToSearchHome() {
        _submitted.value = null
        _query.value = ""
        onQueryChange("")
    }

    fun deleteHistoryOne(keyword: String) {
        viewModelScope.launch { repo.deleteSearchHistoryOne(keyword) }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }
}
