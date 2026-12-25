package com.yueting.music.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** P10 设置与缓存管理（M8 偏好 + M6 缓存清理）。 */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    val theme: StateFlow<String> = repo.observePref("theme", "system")
        .stateIn(viewModelScope, SharingStarted.Eagerly, "system")
    val personalization: StateFlow<String> = repo.observePref("personalization", "on")
        .stateIn(viewModelScope, SharingStarted.Eagerly, "on")
    val cacheUsage: StateFlow<Long> = repo.cacheUsage
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    fun setTheme(value: String) {
        viewModelScope.launch { repo.setPref("theme", value) }
    }

    fun setPersonalization(on: Boolean) {
        viewModelScope.launch { repo.setPref("personalization", if (on) "on" else "off") }
    }

    fun clearCache() {
        viewModelScope.launch { repo.clearCache() }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repo.clearSearchHistory() }
    }
}
