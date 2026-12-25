package com.yueting.music.ui.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import com.yueting.music.ui.components.SongCover

/** Bottom sheet to pick songs (with search) and add them to the playlist. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongsSheet(
    playlistId: Long,
    existingSongIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo = remember { MusicRepository.getInstance(context) }
    val allSongs by repo.allSongs.collectAsStateWithLifecycle(initialValue = emptyList())

    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateOf(setOf<Long>()) }

    val candidates: List<Song> = allSongs.filterNot { existingSongIds.contains(it.id) }
        .filter {
            val q = query.trim().lowercase()
            q.isEmpty() ||
                it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "添加歌曲到歌单",
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("搜索歌名 / 歌手 / 专辑") },
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        // 批量操作：全选 / 反选（开发文档 4.3.4）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
        ) {
            TextButton(onClick = {
                val ids = candidates.map { it.id }
                selected.value =
                    if (selected.value.containsAll(ids)) selected.value - ids.toSet()
                    else selected.value + ids.toSet()
            }) { Text(if (selected.value.containsAll(candidates.map { it.id }) && candidates.isNotEmpty()) "取消全选" else "全选") }
            TextButton(onClick = {
                val ids = candidates.map { it.id }.toSet()
                selected.value = (selected.value - ids) + (ids - selected.value)
            }) { Text("反选") }
        }
        LazyColumn(modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
        ) {
            if (candidates.isEmpty()) {
                item {
                    Text(
                        if (query.isBlank()) "所有歌曲都已在歌单中" else "未找到匹配歌曲",
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(candidates, key = { it.id }) { song ->
                val checked = selected.value.contains(song.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected.value = if (checked) {
                                selected.value - song.id
                            } else {
                                selected.value + song.id
                            }
                        }
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(Modifier.width(8.dp))
                    SongCover(song.coverRes, 40)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            song.title,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${song.artist} · ${song.album}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text("取消") }
            TextButton(
                enabled = selected.value.isNotEmpty(),
                onClick = { onConfirm(selected.value.toList()) },
            ) {
                Text("添加(${selected.value.size})")
            }
        }
    }
}
