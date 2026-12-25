package com.yueting.music.player

/**
 * 播放状态机（开发文档 7.3）：
 * IDLE → LOADING → READY → PLAYING ⇄ PAUSED → STOPPED / ENDED → ERROR
 * SEEK 与切歌为瞬态动作，不改变主状态语义；非法迁移被丢弃。
 */
enum class PlaybackStatus {
    IDLE, LOADING, READY, PLAYING, PAUSED, STOPPED, ENDED, ERROR;

    fun canTransitionTo(next: PlaybackStatus): Boolean = when (this) {
        IDLE -> next == LOADING
        LOADING -> next == READY || next == ERROR || next == STOPPED
        READY -> next == PLAYING || next == STOPPED || next == LOADING
        PLAYING -> next == PAUSED || next == STOPPED || next == ENDED ||
            next == ERROR || next == LOADING
        PAUSED -> next == PLAYING || next == STOPPED || next == LOADING
        STOPPED, ENDED, ERROR -> next == LOADING
    }
}

/** 统一错误码（跨端、跨模块一致）。 */
object PlaybackErrorCode {
    const val E_AUTH = "E_AUTH"
    const val E_PERMISSION = "E_PERMISSION"
    const val E_NETWORK = "E_NETWORK"
    const val E_FORMAT = "E_FORMAT"
    const val E_NOT_FOUND = "E_NOT_FOUND"
    const val E_QUOTA = "E_QUOTA"
    const val E_DECODE = "E_DECODE"
    const val E_COPYRIGHT = "E_COPYRIGHT"
    const val E_CONFLICT = "E_CONFLICT"
    const val E_BACKGROUND = "E_BACKGROUND"
}
