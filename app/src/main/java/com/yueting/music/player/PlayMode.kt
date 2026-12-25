package com.yueting.music.player

import androidx.annotation.StringRes
import androidx.media3.common.Player
import com.yueting.music.R

enum class PlayMode {
    LIST_LOOP, SINGLE_LOOP, SHUFFLE, ORDER;

    fun next(): PlayMode = values()[(ordinal + 1) % values().size]

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            LIST_LOOP -> R.string.mode_list_loop
            SINGLE_LOOP -> R.string.mode_single_loop
            SHUFFLE -> R.string.mode_shuffle
            ORDER -> R.string.mode_order
        }

    fun applyTo(player: Player) {
        player.repeatMode = when (this) {
            LIST_LOOP, SHUFFLE -> Player.REPEAT_MODE_ALL
            SINGLE_LOOP -> Player.REPEAT_MODE_ONE
            ORDER -> Player.REPEAT_MODE_OFF
        }
        player.shuffleModeEnabled = this == SHUFFLE
    }
}
