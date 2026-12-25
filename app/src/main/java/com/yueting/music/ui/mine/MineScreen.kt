package com.yueting.music.ui.mine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.Routes
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.SectionHeader
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.SongList
import java.util.Locale
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yueting.music.ui.components.ConfirmDialog
import com.yueting.music.ui.components.PlaylistEditSheet
import kotlin.math.pow

@Composable
fun MineScreen(
    navController: NavHostController,
    vm: MineViewModel = viewModel(),
) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favoritedPlaylists by vm.favoritedPlaylists.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val downloadedCount by vm.downloadedCount.collectAsStateWithLifecycle()
    val storageBytes by vm.storageBytes.collectAsStateWithLifecycle()
    val userPlaylists by vm.userPlaylists.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var creatingPlaylist by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<com.yueting.music.data.PlaylistDao.PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<com.yueting.music.data.PlaylistDao.PlaylistSummary?>(null) }
    var menuFor by remember { mutableStateOf<com.yueting.music.data.PlaylistDao.PlaylistSummary?>(null) }

    Column(Modifier.fillMaxWidth()) {
        Text(
            "我的",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EntryCard(
                icon = { Icon(Icons.Filled.Download, null, tint = MaterialTheme.colorScheme.primary) },
                title = "离线下载",
                subtitle = "已下载 $downloadedCount 首 · 占用 ${formatSize(storageBytes)}",
                onClick = { navController.navigate(Routes.DOWNLOADS) },
            )

            EntryCard(
                icon = { Icon(Icons.Filled.Settings, null, tint = MaterialTheme.colorScheme.primary) },
                title = "设置",
                subtitle = "主题 / 音质 / 缓存管理 / 隐私与关于",
                onClick = { navController.navigate(Routes.SETTINGS) },
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("我喜欢的音乐", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "${favorites.size} 首",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (favorites.isNotEmpty()) {
                        HorizontalDivider()
                        SongList(
                            songs = favorites,
                            downloadedIds = downloadedIds,
                            onPlay = { song, index ->
                                PlaybackStarter.play(context, favorites, index)
                            },
                        )
                    }
                }
            }

            // 我的歌单（P08）：创建 / 编辑 / 删除 / 进入
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "我的歌单",
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        TextButton(onClick = { creatingPlaylist = true }) {
                            Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                            Text("新建")
                        }
                    }
                    HorizontalDivider()
                    if (userPlaylists.isEmpty()) {
                        Text(
                            "还没有歌单，点击右上角新建",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    userPlaylists.forEachIndexed { i, pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { navController.navigate(Routes.playlistDetail(pl.id)) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SongCover(pl.coverRes, 44)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(pl.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "${pl.songCount} 首",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuFor = pl }) {
                                    Text("⋮", fontSize = 16.sp)
                                }
                                DropdownMenu(
                                    expanded = menuFor?.id == pl.id,
                                    onDismissRequest = { menuFor = null },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("编辑") },
                                        onClick = {
                                            menuFor = null
                                            editing = pl
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("删除") },
                                        onClick = {
                                            menuFor = null
                                            deleting = pl
                                        },
                                    )
                                }
                            }
                        }
                        if (i < userPlaylists.size - 1) HorizontalDivider()
                    }
                }
            }

            if (favoritedPlaylists.isNotEmpty()) {
                SectionHeader("收藏的歌单", modifier = Modifier.padding(0.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column {
                        favoritedPlaylists.forEachIndexed { i, pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { navController.navigate(Routes.playlistDetail(pl.id)) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SongCover(pl.coverRes, 44)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(pl.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${pl.songCount} 首",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                )
                            }
                            if (i < favoritedPlaylists.size - 1) HorizontalDivider()
                        }
                    }
                }
            }

            if (favorites.isEmpty() && favoritedPlaylists.isEmpty() && downloadedCount == 0) {
                EmptyState(text = "还没有收藏内容，去首页发现喜欢的音乐吧")
            }
        }
        Spacer(Modifier.padding(16.dp))
    }

    if (creatingPlaylist) {
        PlaylistEditSheet(
            playlist = null,
            onDismiss = { creatingPlaylist = false },
            onSave = { name, desc ->
                vm.createPlaylist(name, desc) { creatingPlaylist = false }
            },
        )
    }
    editing?.let { pl ->
        PlaylistEditSheet(
            playlist = com.yueting.music.data.Playlist(
                id = pl.id, name = pl.name, description = pl.description,
                coverRes = pl.coverRes, isFavorited = pl.isFavorited,
            ),
            onDismiss = { editing = null },
            onSave = { name, desc ->
                vm.updatePlaylist(pl.id, name, desc)
                editing = null
            },
        )
    }
    deleting?.let { pl ->
        ConfirmDialog(
            title = "删除歌单",
            message = "确定删除「${pl.name}」吗？仅删除歌单，歌曲与缓存不受影响。",
            onConfirm = {
                vm.deletePlaylist(pl.id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun EntryCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> String.format(Locale.CHINA, "%.2f GB", bytes.toDouble() / (1024.0.pow(3)))
    bytes >= 1L shl 20 -> String.format(Locale.CHINA, "%.1f MB", bytes.toDouble() / (1024.0.pow(2)))
    bytes >= 1024 -> String.format(Locale.CHINA, "%.0f KB", bytes.toDouble() / 1024.0)
    else -> "$bytes B"
}
