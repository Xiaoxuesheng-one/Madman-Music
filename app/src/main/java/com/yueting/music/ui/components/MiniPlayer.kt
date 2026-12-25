package com.yueting.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yueting.music.player.MusicController
import com.yueting.music.player.PlaybackUiState

/** Persistent mini player shown above the bottom navigation bar. */
@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val currentId by PlaybackUiState.currentSongId.collectAsStateWithLifecycle()
    if (currentId == null) return
    val isPlaying by PlaybackUiState.isPlaying.collectAsStateWithLifecycle()
    val coverRes by PlaybackUiState.coverRes.collectAsStateWithLifecycle()
    val title by PlaybackUiState.title.collectAsStateWithLifecycle()
    val artist by PlaybackUiState.artist.collectAsStateWithLifecycle()

    Surface(tonalElevation = 2.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            // NetEase-style thin red progress line on top of the mini bar
            val pos by PlaybackUiState.positionMs.collectAsStateWithLifecycle()
            val dur by PlaybackUiState.durationMs.collectAsStateWithLifecycle()
            LinearProgressIndicator(
                progress = {
                    if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                trackColor = Color.Transparent,
            )
            Row(
                modifier = Modifier
                    .clickable(onClick = onOpen)
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            SongCover(coverRes ?: "", 42)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    artist ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = {
                    val c = MusicController.controller ?: return@IconButton
                    if (isPlaying) c.pause() else c.play()
                },
            ) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "暂停" else "播放",
                )
            }
            IconButton(onClick = { MusicController.controller?.seekToNext() }) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = "下一首",
                )
            }
            }
        }
    }
}
