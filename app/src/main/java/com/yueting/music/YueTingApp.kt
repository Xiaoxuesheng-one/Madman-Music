package com.yueting.music

import android.app.Application
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.NetworkMonitor
import com.yueting.music.player.MusicController
import com.yueting.music.player.PlaybackUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class YueTingApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        NetworkMonitor.register(this)
        MusicController.connect(this)
        PlaybackUiState.startPolling(appScope) { MusicController.controller }
        appScope.launch {
            val repo = MusicRepository.getInstance(this@YueTingApp)
            repo.seedIfEmpty()
            repo.refreshDownloadedIds()
        }
    }
}
