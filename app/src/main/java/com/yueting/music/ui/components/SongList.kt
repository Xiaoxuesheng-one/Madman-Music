package com.yueting.music.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.yueting.music.data.Song
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.player.PlaybackUiState

/**
 * Song list with built-in offline gating, now-playing highlight and
 * per-song action sheet. [onPlay] is invoked only when playback is allowed.
 */
@Composable
fun SongList(
    songs: List<Song>,
    downloadedIds: Set<Long>,
    onPlay: (Song, Int) -> Unit,
    modifier: Modifier = Modifier,
    numbered: Boolean = false,
    showFavorite: Boolean = false,
    favoriteIds: Set<Long> = emptySet(),
    onToggleFavorite: (Song) -> Unit = {},
    showReorder: Boolean = false,
    onMove: (Int, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val currentId by PlaybackUiState.currentSongId.collectAsStateWithLifecycle()
    var sheetSong by remember { mutableStateOf<Song?>(null) }

    Column(modifier) {
        songs.forEachIndexed { i, song ->
            val blocked = !PlaybackStarter.canStart(song, downloadedIds)
            val favAction: (() -> Unit)? =
                if (showFavorite) ({ onToggleFavorite(song) }) else null
            val reorderAction: ((Int) -> Unit)? =
                if (showReorder) ({ delta: Int -> onMove(i, delta) }) else null
            SongRow(
                song = song,
                downloaded = downloadedIds.contains(song.id),
                playing = currentId == song.id,
                blocked = blocked,
                index = if (numbered) i else null,
                onClick = {
                    if (blocked) {
                        Toast.makeText(
                            context,
                            "「${song.title}」未下载，离线状态下无法播放",
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        onPlay(song, i)
                    }
                },
                onMore = { sheetSong = song },
                isFavorite = if (showFavorite) favoriteIds.contains(song.id) else null,
                onFavorite = favAction,
                onReorder = reorderAction,
            )
        }
    }

    sheetSong?.let { song ->
        SongActionsSheet(song = song, onDismiss = { sheetSong = null })
    }
}

fun toast(context: android.content.Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
