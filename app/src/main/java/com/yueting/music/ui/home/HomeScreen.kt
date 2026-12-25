package com.yueting.music.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.Routes
import com.yueting.music.data.Song
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.SongCard
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.SectionHeader
import com.yueting.music.ui.components.toast
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(navController: NavHostController, vm: HomeViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val charts by vm.charts.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val dislikedIds by vm.dislikedIds.collectAsStateWithLifecycle()
    val personalizationOff by vm.personalizationOff.collectAsStateWithLifecycle()
    val searchKeywords by vm.searchKeywords.collectAsStateWithLifecycle()
    val newest by vm.newest.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var discoverTab by remember { mutableIntStateOf(0) }
    val personalized =
        if (personalizationOff) emptyList()
        else state.personalizedWith(dislikedIds, searchKeywords.toSet())

    fun playFrom(list: List<Song>, index: Int) = PlaybackStarter.play(context, list, index)

    fun gatedPlay(list: List<Song>, song: Song) {
        if (!PlaybackStarter.canStart(song, state.downloadedIds)) {
            toast(context, "「${song.title}」未下载，离线状态下无法播放")
        } else {
            playFrom(list, list.indexOf(song))
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("悦听音乐", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    "发现你的下一首心动单曲",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { navController.navigate(Routes.SEARCH) }) {
                Icon(Icons.Filled.Search, contentDescription = "搜索")
            }
        }

        if (state.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            // ---- 每日推荐（网易云式日期卡） ----
            if (state.daily.isNotEmpty()) {
                item {
                    DailyRecCard(
                        dateLabel = dailyLabel(),
                        songs = state.daily,
                        onPlayAll = { playFrom(state.daily, 0) },
                        onPlaySong = { song -> gatedPlay(state.daily, song) },
                    )
                }
            }

            // ---- 猜你喜欢（个性化开关关闭时隐藏，保留榜单/每日兜底） ----
            if (personalized.isNotEmpty()) {
                item { SectionHeader("猜你喜欢") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(personalized) { song ->
                            SongCard(song = song, onClick = { gatedPlay(personalized, song) })
                        }
                    }
                }
            }

            // ---- 热门歌单 ----
            // ---- 发现（歌单 / 榜单 / 新歌 聚合，Tab 切换单行展示，降低首页层级噪音） ----
            item { SectionHeader("发现") }
            item {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("歌单", "榜单", "新歌").forEachIndexed { i, label ->
                            FilterChip(
                                selected = discoverTab == i,
                                onClick = { discoverTab = i },
                                label = { Text(label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (discoverTab) {
                            0 -> items(playlists, key = { "p-${it.id}" }) { pl ->
                                PlaylistCard(
                                    coverRes = pl.coverRes,
                                    title = pl.name,
                                    subtitle = "${pl.songCount} 首",
                                    onClick = { navController.navigate(Routes.playlistDetail(pl.id)) },
                                )
                            }
                            1 -> items(charts, key = { "c-${it.id}" }) { pl ->
                                ChartCard(
                                    rank = charts.indexOf(pl) + 1,
                                    coverRes = pl.coverRes,
                                    title = pl.name,
                                    subtitle = pl.description,
                                    onClick = { navController.navigate(Routes.playlistDetail(pl.id)) },
                                )
                            }
                            else -> items(newest, key = { "n-${it.id}" }) { song ->
                                SongCard(song = song, onClick = { gatedPlay(newest, song) })
                            }
                        }
                    }
                }
            }

            // ---- 最近播放 ----
            if (state.recent.isNotEmpty()) {
                item { SectionHeader("最近播放") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.recent) { song ->
                            SongCard(song = song, onClick = { gatedPlay(state.recent, song) })
                        }
                    }
                }
            }

            if (!state.loading && state.songs.isEmpty()) {
                item {
                    EmptyState(
                        text = "暂无内容",
                        actionLabel = "去搜索",
                        onAction = { navController.navigate(Routes.SEARCH) },
                    )
                }
            }
        }
    }
}

private fun dailyLabel(): String {
    val c = Calendar.getInstance()
    return String.format(
        Locale.CHINA,
        "%d月%d日",
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH),
    )
}

/** NetEase-style "每日推荐" card: date header + 3 song previews + play-all. */
@Composable
private fun DailyRecCard(
    dateLabel: String,
    songs: List<Song>,
    onPlayAll: () -> Unit,
    onPlaySong: (Song) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("每日推荐", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    dateLabel,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onPlayAll) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "播放全部",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                songs.take(3).forEach { song ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onPlaySong(song) },
                    ) {
                        SongCover(
                            song.coverRes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            shape = RoundedCornerShape(10.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            song.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            song.artist,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    coverRes: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            SongCover(
                coverRes,
                132,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
            )
            Column(Modifier.padding(10.dp)) {
                Text(
                    title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChartCard(
    rank: Int,
    coverRes: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            Box {
                SongCover(
                    coverRes,
                    140,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                )
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(6.dp),
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        "TOP$rank",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
