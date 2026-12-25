package com.yueting.music.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

/** Holds the MediaController bound to [PlaybackService] (media3 Builder API). */
object MusicController {

    @Volatile
    var controller: MediaController? = null
        private set

    @Volatile
    private var connecting = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            PlaybackUiState.onPlayingChanged(isPlaying)
            PlaybackUiState.setStatus(
                if (isPlaying) PlaybackStatus.PLAYING else PlaybackStatus.PAUSED,
            )
        }

        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_BUFFERING -> PlaybackUiState.setStatus(PlaybackStatus.LOADING)
                Player.STATE_READY -> PlaybackUiState.setStatus(PlaybackStatus.READY)
                Player.STATE_ENDED -> PlaybackUiState.setStatus(PlaybackStatus.ENDED)
                Player.STATE_IDLE -> PlaybackUiState.setStatus(PlaybackStatus.IDLE)
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            PlaybackUiState.errorCode.value =
                if (error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                ) PlaybackErrorCode.E_NETWORK else PlaybackErrorCode.E_DECODE
            PlaybackUiState.setStatus(PlaybackStatus.ERROR)
        }
    }

    fun connect(context: Context) {
        if (controller != null || connecting) return
        connecting = true
        val appContext = context.applicationContext
        val token = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java),
        )
        val listener = object : MediaController.Listener {
            override fun onDisconnected(controller: MediaController) {
                MusicController.controller = null
                PlaybackUiState.onPlayingChanged(false)
            }
        }
        try {
            val future = MediaController.Builder(appContext, token)
                .setListener(listener)
                .buildAsync()
            future.addListener(
                {
                    try {
                        val c = future.get()
                        controller = c
                        c.addListener(playerListener)
                        PlaybackUiState.onPlayingChanged(c.isPlaying)
                    } catch (e: Exception) {
                        // connection failed; retry on next user action
                    } finally {
                        connecting = false
                    }
                },
                ContextCompat.getMainExecutor(appContext),
            )
        } catch (e: Exception) {
            connecting = false
        }
    }

    fun release() {
        controller?.release()
        controller = null
    }
}
