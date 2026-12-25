package com.yueting.music.player

import androidx.media3.common.Player
import androidx.media3.session.MediaController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Global, UI-observable playback state fed by the MediaController. */
object PlaybackUiState {
    val isPlaying = MutableStateFlow(false)
    val isBuffering = MutableStateFlow(false)
    val currentSongId = MutableStateFlow<Long?>(null)
    val coverRes = MutableStateFlow<String?>(null)
    val title = MutableStateFlow<String?>(null)
    val artist = MutableStateFlow<String?>(null)
    val positionMs = MutableStateFlow(0L)
    val durationMs = MutableStateFlow(0L)
    val playMode = MutableStateFlow(PlayMode.LIST_LOOP)
    /** 播放状态机当前状态（开发文档 7.3）。 */
    val status = MutableStateFlow(PlaybackStatus.IDLE)
    /** 统一错误码（E_*）。 */
    val errorCode = MutableStateFlow<String?>(null)
    /** 当前播放队列（P06 队列页与续播使用）。 */
    val queueIds = MutableStateFlow<List<Long>>(emptyList())
    val queueIndex = MutableStateFlow(-1)

    /** 状态机守卫：非法迁移丢弃。 */
    fun setStatus(next: PlaybackStatus) {
        if (status.value == next || status.value.canTransitionTo(next)) {
            status.value = next
        }
    }

    private var pollingJob: Job? = null

    fun startPolling(scope: CoroutineScope, controllerProvider: () -> MediaController?) {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                val controller = controllerProvider()
                if (controller != null) {
                    positionMs.value = controller.currentPosition.coerceAtLeast(0)
                    durationMs.value = controller.duration.coerceAtLeast(0)
                    isBuffering.value =
                        controller.playbackState == Player.STATE_BUFFERING
                    val item = controller.currentMediaItem
                    currentSongId.value = item?.mediaId?.toLongOrNull()
                    title.value = item?.mediaMetadata?.title?.toString()
                    artist.value = item?.mediaMetadata?.artist?.toString()
                }
                delay(250)
            }
        }
    }

    fun onPlayingChanged(playing: Boolean) {
        isPlaying.value = playing
    }

    fun reset() {
        isPlaying.value = false
        currentSongId.value = null
        coverRes.value = null
        title.value = null
        artist.value = null
        positionMs.value = 0
        durationMs.value = 0
        status.value = PlaybackStatus.IDLE
        errorCode.value = null
        queueIds.value = emptyList()
        queueIndex.value = -1
    }
}
