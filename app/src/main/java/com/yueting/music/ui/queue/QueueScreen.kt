package com.yueting.music.ui.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.data.Song
import com.yueting.music.player.MusicController
import com.yueting.music.player.PlaybackUiState
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.EmptyState

/** P06 播放队列页：查看当前队列并支持上移/下移调整与点击播放。 */
@Composable
fun QueueScreen(
    navController: NavHostController,
    vm: QueueViewModel = viewModel(),
) {
    val allSongs by vm.allSongs.collectAsStateWithLifecycle()
    val queueIds by PlaybackUiState.queueIds.collectAsStateWithLifecycle()
    val currentIndex by PlaybackUiState.queueIndex.collectAsStateWithLifecycle()
    val currentId by PlaybackUiState.currentSongId.collectAsStateWithLifecycle()

    val queue: List<Song> = queueIds.mapNotNull { id -> allSongs.find { it.id == id } }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            Text("播放队列", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                "${queue.size} 首",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (queue.isEmpty()) {
            EmptyState(text = "队列为空，去播放一首歌曲吧")
        } else {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(queue, key = { it.id }) { song ->
                    val idx = queue.indexOf(song)
                    val isCurrent = song.id == currentId || idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val c = MusicController.controller
                                if (c != null) {
                                    c.seekTo(idx, 0)
                                    c.play()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${idx + 1}",
                            modifier = Modifier.width(24.dp),
                            fontSize = 13.sp,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SongCover(song.coverRes, 40)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                song.title,
                                fontSize = 14.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                song.artist,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            enabled = idx > 0,
                            onClick = { moveQueue(idx, idx - 1) },
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowUp,
                                contentDescription = "上移",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            enabled = idx < queue.size - 1,
                            onClick = { moveQueue(idx, idx + 1) },
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = "下移",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

/** 同时调整播放器队列与 UI 状态队列顺序。 */
private fun moveQueue(from: Int, to: Int) {
    val ids = PlaybackUiState.queueIds.value.toMutableList()
    if (from !in ids.indices || to !in ids.indices) return
    val id = ids.removeAt(from)
    ids.add(to, id)
    PlaybackUiState.queueIds.value = ids
    val current = PlaybackUiState.currentSongId.value
    PlaybackUiState.queueIndex.value = ids.indexOf(current).coerceAtLeast(0)
    MusicController.controller?.moveMediaItem(from, to)
}
