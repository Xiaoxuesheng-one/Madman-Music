package com.yueting.music.player

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.yueting.music.data.NetworkMonitor
import com.yueting.music.data.Song

/** UI-side helper to (re)start playback with a queue. */
object PlaybackStarter {
    fun play(context: Context, songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val intent = Intent(context, PlaybackService::class.java).apply {
            putExtra(PlaybackService.EXTRA_SONG_IDS, songs.map { it.id }.toLongArray())
            putExtra(PlaybackService.EXTRA_START_INDEX, startIndex)
            putExtra(PlaybackService.EXTRA_SHUFFLE, shuffle)
        }
        ContextCompat.startForegroundService(context, intent)
        // (re)bind the controller so UI state follows the service
        MusicController.connect(context)
    }

    /** True when the song can start playing under the current network condition. */
    fun canStart(song: Song, downloadedIds: Set<Long>): Boolean =
        NetworkMonitor.isOnline.value ||
            downloadedIds.contains(song.id) ||
            song.localPath != null
}
