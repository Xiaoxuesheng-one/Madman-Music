package com.yueting.music.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.yueting.music.Routes
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.SongCard
import com.yueting.music.ui.components.SongList
import com.yueting.music.ui.components.SectionHeader
import com.yueting.music.ui.components.toast

/** P03 曲库浏览：分类/榜单/新歌/筛选排序/曲目列表。 */
@Composable
fun LibraryScreen(
    navController: NavHostController,
    vm: LibraryViewModel = viewModel(),
) {
    val songs by vm.filtered.collectAsStateWithLifecycle()
    val genres by vm.genres.collectAsStateWithLifecycle()
    val genre by vm.genre.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val charts by vm.charts.collectAsStateWithLifecycle()
    val newest by vm.newest.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sortMenu by remember { mutableStateOf(false) }
    val currentId by com.yueting.music.player.PlaybackUiState.currentSongId
        .collectAsStateWithLifecycle()
    var sheetSong by remember { mutableStateOf<com.yueting.music.data.Song?>(null) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("曲库", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = { sortMenu = true }) {
                Icon(Icons.Filled.Sort, contentDescription = "排序")
            }
            DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                DropdownMenuItem(
                    text = { Text(if (sort == LibraryViewModel.Sort.DEFAULT) "✓ 默认顺序" else "默认顺序") },
                    onClick = { vm.setSort(LibraryViewModel.Sort.DEFAULT); sortMenu = false },
                )
                DropdownMenuItem(
                    text = { Text(if (sort == LibraryViewModel.Sort.NEWEST) "✓ 最新上架" else "最新上架") },
                    onClick = { vm.setSort(LibraryViewModel.Sort.NEWEST); sortMenu = false },
                )
                DropdownMenuItem(
                    text = { Text(if (sort == LibraryViewModel.Sort.LONGEST) "✓ 时长最长" else "时长最长") },
                    onClick = { vm.setSort(LibraryViewModel.Sort.LONGEST); sortMenu = false },
                )
            }
        }

        // 曲风筛选 chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = genre == null,
                onClick = { vm.setGenre(null) },
                label = { Text("全部") },
            )
            genres.forEach { g ->
                FilterChip(
                    selected = genre == g,
                    onClick = { vm.setGenre(if (genre == g) null else g) },
                    label = { Text(g) },
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (charts.isNotEmpty()) {
                item { SectionHeader("榜单") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(charts, key = { "c-${it.id}" }) { pl ->
                            SongCard(
                                song = com.yueting.music.data.Song(
                                    id = pl.id, title = pl.name, artist = pl.description,
                                    album = "榜单", genre = "榜单", durationMs = 0,
                                    assetPath = "", coverRes = pl.coverRes,
                                ),
                                onClick = { navController.navigate(Routes.playlistDetail(pl.id)) },
                            )
                        }
                    }
                }
            }
            if (newest.isNotEmpty()) {
                item { SectionHeader("新歌上架") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(newest, key = { "n-${it.id}" }) { song ->
                            SongCard(song = song, onClick = {
                                if (!PlaybackStarter.canStart(song, downloadedIds)) {
                                    toast(context, "「${song.title}」未下载，离线状态下无法播放")
                                } else {
                                    PlaybackStarter.play(context, newest, newest.indexOf(song))
                                }
                            })
                        }
                    }
                }
            }
            item { SectionHeader("全部曲目（${songs.size}）") }
            items(songs, key = { it.id }) { song ->
                val idx = songs.indexOf(song)
                val blocked = !PlaybackStarter.canStart(song, downloadedIds)
                com.yueting.music.ui.components.SongRow(
                    song = song,
                    downloaded = downloadedIds.contains(song.id),
                    playing = currentId == song.id,
                    blocked = blocked,
                    onClick = {
                        if (blocked) {
                            toast(context, "「${song.title}」未下载，离线状态下无法播放")
                        } else {
                            PlaybackStarter.play(context, songs, idx)
                        }
                    },
                    onMore = { sheetSong = song },
                    index = idx,
                    isFavorite = favoriteIds.contains(song.id),
                    onFavorite = { vm.toggleFavorite(song) },
                )
            }
            if (songs.isEmpty()) {
                item {
                    androidx.compose.material3.Text(
                        "没有符合筛选条件的曲目",
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    sheetSong?.let { song ->
        com.yueting.music.ui.components.SongActionsSheet(
            song = song,
            onDismiss = { sheetSong = null },
        )
    }
}
