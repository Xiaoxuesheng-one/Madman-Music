package com.yueting.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Playlist
import com.yueting.music.data.Song
import com.yueting.music.download.DownloadQueue
import kotlinx.coroutines.launch

/** Context actions for a single song: favorite / add-to-playlist / download. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsSheet(
    song: Song,
    onDismiss: () -> Unit,
    extraRemoveFromPlaylist: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val repo = remember { MusicRepository.getInstance(context) }
    val downloadedIds by repo.downloadedIdsFlow.collectAsStateWithLifecycle(initialValue = emptySet())
    val favoriteIds by repo.favoriteIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val scope = rememberCoroutineScope()
    var showPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SongCover(song.coverRes, 48)
            Spacer(Modifier.size(12.dp))
            Column {
                Text(song.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "${song.artist} · ${song.album}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider()
        SheetItem(
            icon = if (favoriteIds.contains(song.id)) Icons.Filled.Favorite
            else Icons.Filled.FavoriteBorder,
            text = if (favoriteIds.contains(song.id)) "取消收藏" else "收藏",
            onClick = {
                scope.launch { repo.toggleFavoriteSong(song.id) }
                onDismiss()
            },
        )
        SheetItem(
            icon = Icons.Filled.Close,
            text = "不感兴趣",
            onClick = {
                scope.launch { repo.addDislike(song.id) }
                toast(context, "已减少此类推荐")
                onDismiss()
            },
        )
        SheetItem(
            icon = Icons.Filled.QueueMusic,
            text = "收藏到歌单",
            onClick = {
                showPicker = true
                onDismiss()
            },
        )
        if (downloadedIds.contains(song.id)) {
            SheetItem(
                icon = Icons.Filled.Delete,
                text = "删除下载",
                onClick = {
                    scope.launch { repo.deleteDownload(song.id) }
                    onDismiss()
                },
            )
        } else {
            SheetItem(
                icon = Icons.Filled.Download,
                text = "下载",
                onClick = {
                    DownloadQueue.start(context, song)
                    onDismiss()
                },
            )
        }
        if (extraRemoveFromPlaylist != null) {
            SheetItem(
                icon = Icons.Filled.Delete,
                text = "从这首歌单移除",
                onClick = {
                    extraRemoveFromPlaylist()
                    onDismiss()
                },
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPicker) {
        PlaylistPickerSheet(songId = song.id, onDismiss = { showPicker = false })
    }
}

/** Choose which playlists a song belongs to; supports inline creation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(songId: Long, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { MusicRepository.getInstance(context) }
    val playlists by repo.userPlaylists.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val membership = remember { mutableStateOf(mapOf<Long, Boolean>()) }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(playlists) {
        val map = mutableMapOf<Long, Boolean>()
        playlists.forEach { pl -> map[pl.id] = repo.isInPlaylist(pl.id, songId) }
        membership.value = map
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "收藏到歌单",
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            if (playlists.isEmpty()) {
                EmptyState(text = "还没有歌单，先创建一个吧")
            }
            playlists.forEach { pl ->
                val checked = membership.value[pl.id] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                if (checked) {
                                    repo.removeSongFromPlaylist(pl.id, songId)
                                    membership.value = membership.value + (pl.id to false)
                                } else {
                                    repo.addSongsToPlaylist(pl.id, listOf(songId))
                                    membership.value = membership.value + (pl.id to true)
                                }
                            }
                        }
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Spacer(Modifier.size(8.dp))
                    Text(pl.name, fontSize = 15.sp)
                }
            }
            SheetItem(
                icon = Icons.Filled.Add,
                text = "新建歌单",
                onClick = { showCreate = true },
            )
        }
    }

    if (showCreate) {
        PlaylistEditSheet(
            playlist = null,
            onDismiss = { showCreate = false },
            onSave = { name, desc ->
                scope.launch {
                    val id = repo.createPlaylist(name, desc)
                    repo.addSongsToPlaylist(id, listOf(songId))
                    membership.value = membership.value + (id to true)
                }
                showCreate = false
            },
        )
    }
}

/** Create / edit playlist sheet with name & description validation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistEditSheet(
    playlist: Playlist?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String) -> Unit,
) {
    var name by remember { mutableStateOf(playlist?.name ?: "") }
    var desc by remember { mutableStateOf(playlist?.description ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            if (playlist == null) "新建歌单" else "编辑歌单",
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 30) {
                        name = it
                        error = null
                    }
                },
                label = { Text("歌单名称（必填，≤30 字）") },
                isError = error != null,
                supportingText = error?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = desc,
                onValueChange = { if (it.length <= 100) desc = it },
                label = { Text("简介（≤100 字）") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(
                    onClick = {
                        val trimmed = name.trim()
                        when {
                            trimmed.isEmpty() -> error = "请输入歌单名称"
                            else -> onSave(trimmed, desc.trim())
                        }
                    },
                ) { Text("保存") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "删除",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
