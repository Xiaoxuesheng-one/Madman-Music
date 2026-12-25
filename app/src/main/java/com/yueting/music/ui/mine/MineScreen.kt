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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.yueting.music.Routes
import com.yueting.music.data.Playlist
import com.yueting.music.data.PlaylistDao
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.ConfirmDialog
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.PlaylistEditSheet
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.SongList
import com.yueting.music.ui.downloads.OfflineManageContent


/**
 * P09 个人中心：Tab 枢纽统一内容管理入口
 * （我的收藏 / 我的歌单 / 离线与上传），消除收藏、歌单、下载的功能交叉。
 */
@Composable
fun MineScreen(
    navController: NavHostController,
    vm: MineViewModel = viewModel(),
) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val favoritedPlaylists by vm.favoritedPlaylists.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val userPlaylists by vm.userPlaylists.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var creatingPlaylist by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<PlaylistDao.PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<PlaylistDao.PlaylistSummary?>(null) }
    var menuFor by remember { mutableStateOf<PlaylistDao.PlaylistSummary?>(null) }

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
                icon = { Icon(Icons.Filled.Settings, null, tint = MaterialTheme.colorScheme.primary) },
                title = "设置",
                subtitle = "主题 / 音质 / 缓存管理 / 隐私与关于",
                onClick = { navController.navigate(Routes.SETTINGS) },
            )
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }) {
                Text("我的收藏", modifier = Modifier.padding(vertical = 12.dp))
            }
            Tab(selected = tab == 1, onClick = { tab = 1 }) {
                Text("我的歌单", modifier = Modifier.padding(vertical = 12.dp))
            }
            Tab(selected = tab == 2, onClick = { tab = 2 }) {
                Text("离线与上传", modifier = Modifier.padding(vertical = 12.dp))
            }
        }

        when (tab) {
            // ---- 我的收藏 ----
            0 -> Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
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
                                tint = MaterialTheme.colorScheme.primary,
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
                                showFavorite = true,
                                onToggleFavorite = { s -> vm.toggleFavorite(s.id) },
                            )
                        } else {
                            EmptyState(text = "还没有收藏内容，去首页发现喜欢的音乐吧")
                        }
                    }
                }
            }

            // ---- 我的歌单（含收藏的歌单） ----
            1 -> Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                                "我创建的歌单",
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
                            PlaylistRow(
                                pl = pl,
                                onOpen = { navController.navigate(Routes.playlistDetail(pl.id)) },
                                onMenu = { menuFor = pl },
                            )
                            if (i < userPlaylists.size - 1) HorizontalDivider()
                        }
                    }
                }

                if (favoritedPlaylists.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column {
                            Text(
                                "收藏的歌单",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                            HorizontalDivider()
                            favoritedPlaylists.forEachIndexed { i, pl ->
                                PlaylistRow(
                                    pl = pl,
                                    onOpen = { navController.navigate(Routes.playlistDetail(pl.id)) },
                                    onMenu = { menuFor = pl },
                                )
                                if (i < favoritedPlaylists.size - 1) HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // ---- 离线与上传（复用统一内容管理组件） ----
            2 -> OfflineManageContent()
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
            playlist = Playlist(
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

    // 歌单行菜单（编辑/删除）全局挂载
    menuFor?.let { pl ->
        DropdownMenu(
            expanded = true,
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

@Composable
private fun PlaylistRow(
    pl: PlaylistDao.PlaylistSummary,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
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
        IconButton(onClick = onMenu) {
            Text("⋮", fontSize = 16.sp)
        }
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


