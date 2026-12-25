package com.yueting.music.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.data.Playlist
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.ConfirmDialog
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.PlaylistEditSheet
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.SongList
import com.yueting.music.ui.components.toast

@Composable
fun PlaylistDetailScreen(
    navController: NavHostController,
    playlistId: Long,
    vm: PlaylistDetailViewModel = viewModel(
        key = "playlist-$playlistId",
        factory = PlaylistDetailViewModel.provideFactory(playlistId),
    ),
) {
    val detail by vm.detail.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showAddSongs by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val playlist = detail?.playlist
    val songs = detail?.songs ?: emptyList()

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
            Text("歌单", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Text("⋮", fontSize = 18.sp)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑歌单") },
                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menuOpen = false; showEdit = true },
                    )
                    DropdownMenuItem(
                        text = { Text("删除歌单") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { menuOpen = false; showDeleteConfirm = true },
                    )
                }
            }
        }

        if (playlist == null) {
            EmptyState(text = "歌单不存在或已被删除")
        } else {
            // header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SongCover(playlist.coverRes, 96)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        playlist.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                    )
                    if (playlist.description.isNotBlank()) {
                        Text(
                            playlist.description,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${songs.size} 首歌曲",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        if (songs.isEmpty()) return@Button
                        PlaybackStarter.play(context, songs, 0)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("播放全部")
                }
                // NetEase-style: wide play button + circular icon actions
                IconButton(
                    onClick = {
                        if (songs.isEmpty()) return@IconButton
                        PlaybackStarter.play(context, songs, 0, shuffle = true)
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            androidx.compose.foundation.shape.CircleShape,
                        ),
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = "随机播放", modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        if (songs.isEmpty()) return@IconButton
                        vm.downloadAll(songs)
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            androidx.compose.foundation.shape.CircleShape,
                        ),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "下载全部", modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { vm.toggleFavoritePlaylist() },
                    modifier = Modifier
                        .size(44.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            androidx.compose.foundation.shape.CircleShape,
                        ),
                ) {
                    Icon(
                        if (playlist.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "收藏歌单",
                        modifier = Modifier.size(20.dp),
                        tint = if (playlist.isFavorited) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (songs.isEmpty()) {
                EmptyState(
                    text = "歌单还是空的，去添加歌曲吧",
                    actionLabel = "添加歌曲",
                    onAction = { showAddSongs = true },
                )
            } else {
                SongList(
                    songs = songs,
                    downloadedIds = downloadedIds,
                    onPlay = { song, index -> PlaybackStarter.play(context, songs, index) },
                    showFavorite = true,
                    favoriteIds = favoriteIds,
                    onToggleFavorite = { s -> vm.toggleFavorite(s.id) },
                    showReorder = true,
                    onMove = { index, delta -> vm.reorder(songs[index].id, delta) },
                )
            }

            // floating add button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                OutlinedButton(
                    onClick = { showAddSongs = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("添加歌曲")
                }
            }
        }
    }

    if (showAddSongs && playlist != null) {
        AddSongsSheet(
            playlistId = playlistId,
            existingSongIds = songs.map { it.id }.toSet(),
            onDismiss = { showAddSongs = false },
            onConfirm = { ids ->
                vm.addSongs(ids)
                if (ids.isNotEmpty()) {
                    toast(context, "已添加 ${ids.size} 首到「${playlist.name}」")
                }
                showAddSongs = false
            },
        )
    }

    if (showEdit && playlist != null) {
        PlaylistEditSheet(
            playlist = playlist,
            onDismiss = { showEdit = false },
            onSave = { name, desc ->
                vm.updatePlaylist(name, desc) { showEdit = false }
            },
        )
    }

    if (showDeleteConfirm && playlist != null) {
        ConfirmDialog(
            title = "删除歌单",
            message = "确定删除「${playlist.name}」吗？仅删除歌单，歌曲不受影响。",
            onConfirm = {
                vm.deletePlaylist {
                    showDeleteConfirm = false
                    navController.popBackStack()
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
