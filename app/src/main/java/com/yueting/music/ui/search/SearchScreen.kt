package com.yueting.music.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.yueting.music.ui.components.toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    navController: NavHostController,
    vm: SearchViewModel = viewModel(),
) {
    val query by vm.query.collectAsStateWithLifecycle()
    val submitted by vm.submitted.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val allSongs by vm.allSongs.collectAsStateWithLifecycle()
    val localOnly by vm.localOnly.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val related by vm.related.collectAsStateWithLifecycle()
    val favoriteGenres by vm.favoriteGenres.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    /** (type, name) of the artist/album drill-down page, null = not drilling */
    var drill by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (submitted != null) {
                IconButton(onClick = { vm.backToSearchHome() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { vm.onQueryChange(it) },
                modifier = Modifier.weight(1f),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "清空")
                        }
                    }
                },
                placeholder = { Text("搜索歌曲、歌手、专辑或歌单") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.submit(query) }),
            )
            TextButton(onClick = { vm.submit(query) }) { Text("搜索") }
        }

        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        // ---- live suggestion dropdown (NetEase style) ----
        if (submitted == null && drill == null && query.isNotBlank()) {
            val sugSongs = results.songs.take(3)
            val sugArtists = results.artists.take(2)
            val sugAlbums = results.albums.take(2)
            if (sugSongs.isNotEmpty() || sugArtists.isNotEmpty() || sugAlbums.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        ),
                ) {
                    sugSongs.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (PlaybackStarter.canStart(s, downloadedIds)) {
                                        PlaybackStarter.play(context, listOf(s), 0)
                                    } else {
                                        toast(context, "「${s.title}」未下载，离线状态下无法播放")
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(s.title, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(s.artist, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    sugArtists.forEach { a ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { drill = "artist" to a }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text("歌手 · $a", fontSize = 14.sp, modifier = Modifier.weight(1f))
                        }
                    }
                    sugAlbums.forEach { al ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { drill = "album" to al }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text("专辑 · $al", fontSize = 14.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        val drillNow = drill
        if (drillNow != null) {
            val (type, name) = drillNow
            val list = if (type == "artist") {
                allSongs.filter { it.artist == name }
            } else {
                allSongs.filter { it.album == name }
            }
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { drill = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                    Text(
                        if (type == "artist") "歌手 · $name" else "专辑 · $name",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (list.isEmpty()) {
                    EmptyState(text = "暂无相关歌曲")
                } else {
                    SongList(
                        songs = list,
                        downloadedIds = downloadedIds,
                        onPlay = { song, index -> PlaybackStarter.play(context, list, index) },
                    )
                }
            }
        } else if (submitted == null) {
            SearchHome(
                history = history,
                hotSearches = vm.hotSearches,
                onHistoryClick = { vm.submit(it) },
                onClearHistory = { vm.clearHistory() },
                onHistoryDelete = { vm.deleteHistoryOne(it) },
                localOnly = localOnly,
                onLocalOnlyChange = { vm.setLocalOnly(it) },
                genres = favoriteGenres,
                onGenreClick = { vm.submit(it) },
                onHotClick = { vm.submit(it) },
            )
        } else {
            val tabs = listOf("单曲", "歌手", "专辑", "歌单")
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }) {
                        Text(title, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
            when (tab) {
                0 -> {
                    if (results.songs.isEmpty() && !loading) {
                        EmptyState(text = "未找到与「$submitted」相关的单曲，换个关键词试试")
                    } else {
                        SongList(
                            songs = results.songs,
                            downloadedIds = downloadedIds,
                            onPlay = { song, index ->
                                PlaybackStarter.play(context, results.songs, index)
                            },
                            showFavorite = true,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = { vm.toggleFavorite(it) },
                        )
                        if (related.isNotEmpty()) {
                            SectionHeader("猜你喜欢")
                            SongList(
                                songs = related,
                                downloadedIds = downloadedIds,
                                onPlay = { song, index ->
                                    PlaybackStarter.play(context, related, index)
                                },
                                showFavorite = true,
                                favoriteIds = favoriteIds,
                                onToggleFavorite = { vm.toggleFavorite(it) },
                            )
                        }
                    }
                }
                1 -> NameList(
                    names = results.artists,
                    emptyText = "未找到相关歌手",
                    onPick = { drill = "artist" to it },
                )
                2 -> NameList(
                    names = results.albums,
                    emptyText = "未找到相关专辑",
                    onPick = { drill = "album" to it },
                )
                3 -> PlaylistResults(
                    playlists = results.playlists,
                    onNavigate = { id -> navController.navigate(Routes.playlistDetail(id)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchHome(
    history: List<String>,
    hotSearches: List<String>,
    onHistoryClick: (String) -> Unit,
    onClearHistory: () -> Unit,
    onHistoryDelete: (String) -> Unit,
    localOnly: Boolean,
    onLocalOnlyChange: (Boolean) -> Unit,
    genres: List<String>,
    onGenreClick: (String) -> Unit,
    onHotClick: (String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxWidth()) {
        if (history.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "搜索历史",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onClearHistory) {
                        Icon(Icons.Filled.Close, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("清空")
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    history.chunked(4).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { term ->
                                SearchChip(
                                    text = term,
                                    onClick = { onHistoryClick(term) },
                                    onRemove = { onHistoryDelete(term) },
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("仅搜本地", fontSize = 14.sp)
                    Text(
                        "网络失败或离线时仅检索已下载/本地曲目",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = localOnly, onCheckedChange = onLocalOnlyChange)
            }
        }
        if (genres.isNotEmpty()) {
            item { SectionHeader("根据收藏") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    genres.forEach { g ->
                        SearchChip(text = g, onClick = { onGenreClick(g) })
                    }
                }
            }
        }
        item { SectionHeader("热门搜索") }
        items(hotSearches.indices.toList()) { i ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHotClick(hotSearches[i]) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${i + 1}",
                    modifier = Modifier.width(24.dp),
                    fontWeight = FontWeight.Bold,
                    color = if (i < 3) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (i < 3) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(hotSearches[i], fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SearchChip(
    text: String,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(8.dp),
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, fontSize = 13.sp)
            if (onRemove != null) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "删除该历史",
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onRemove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PlaylistResults(
    playlists: List<com.yueting.music.data.Playlist>,
    onNavigate: (Long) -> Unit,
) {
    if (playlists.isEmpty()) {
        EmptyState(text = "未找到相关歌单")
    } else {
        LazyColumn {
            items(playlists, key = { it.id }) { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(pl.id) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SongCover(pl.coverRes, 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pl.name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            pl.description.ifBlank { "歌单" },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun NameList(
    names: List<String>,
    emptyText: String,
    onPick: (String) -> Unit,
) {
    if (names.isEmpty()) {
        EmptyState(text = emptyText)
    } else {
        LazyColumn {
            items(names) { name ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(name) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, fontSize = 15.sp)
                }
                HorizontalDivider()
            }
        }
    }
}
