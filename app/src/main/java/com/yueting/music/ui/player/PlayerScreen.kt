package com.yueting.music.ui.player

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.data.MusicRepository
import com.yueting.music.download.DownloadQueue
import com.yueting.music.player.MusicController
import com.yueting.music.player.PlayMode
import com.yueting.music.player.PlaybackService
import com.yueting.music.player.PlaybackUiState
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.SongActionsSheet
import com.yueting.music.ui.components.SongCover
import com.yueting.music.ui.components.PlaylistPickerSheet
import com.yueting.music.ui.components.coverPainter
import com.yueting.music.util.LyricsProvider
import com.yueting.music.util.formatDuration
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun PlayerScreen(
    navController: NavHostController,
    vm: PlayerViewModel = viewModel(),
) {
    val song by vm.currentSong.collectAsStateWithLifecycle()
    val downloadedIds by vm.downloadedIds.collectAsStateWithLifecycle()
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val lyricOffset by vm.lyricOffset.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val isPlaying by PlaybackUiState.isPlaying.collectAsStateWithLifecycle()
    val position by PlaybackUiState.positionMs.collectAsStateWithLifecycle()
    val duration by PlaybackUiState.durationMs.collectAsStateWithLifecycle()
    val mode by PlaybackUiState.playMode.collectAsStateWithLifecycle()
    val coverRes by PlaybackUiState.coverRes.collectAsStateWithLifecycle()
    val fallbackTitle by PlaybackUiState.title.collectAsStateWithLifecycle()
    val fallbackArtist by PlaybackUiState.artist.collectAsStateWithLifecycle()

    var dragPosition by remember { mutableFloatStateOf(-1f) }
    var showLyrics by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var sheetVisible by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    val uiScope = rememberCoroutineScope()
    val repo = remember { MusicRepository.getInstance(context) }

    val controller = MusicController.controller

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04201D)),
    ) {
        // NetEase-style blurred cover backdrop
        val bgRes = song?.coverRes ?: coverRes
        if (bgRes != null) {
            coverPainter(bgRes)?.let { painter ->
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.35f)
                        .blur(56.dp)
                        .alpha(0.5f),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f)),
        )

        Column(Modifier.fillMaxSize()) {
            // top bar: collapse + volume (no center text, per NetEase)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "收起",
                        tint = Color.White,
                    )
                }
                IconButton(onClick = { navController.navigate(com.yueting.music.Routes.QUEUE) }) {
                    Icon(
                        Icons.Filled.QueueMusic,
                        contentDescription = "播放队列",
                        tint = Color.White,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showVolume = !showVolume }) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "音量", tint = Color.White)
                }
            }

            val current = song
            if (current == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(text = "暂无正在播放的歌曲")
                }
                return@Column
            }

            val title = current.title.ifBlank { fallbackTitle.orEmpty() }
            val artist = current.artist.ifBlank { fallbackArtist.orEmpty() }

            if (showLyrics) {
                Column(Modifier.weight(1f)) {
                    LyricsView(
                        songId = current.id,
                        durationMs = duration,
                        positionMs = position,
                        offsetMs = lyricOffset,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    // 歌词偏移校正（开发文档：同步漂移可校正）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "−",
                            color = Color.White,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clickable { vm.setLyricOffset(lyricOffset - 100) }
                                .padding(horizontal = 16.dp),
                        )
                        Text(
                            "歌词偏移 ${lyricOffset}ms",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                        )
                        Text(
                            "+",
                            color = Color.White,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clickable { vm.setLyricOffset(lyricOffset + 100) }
                                .padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable { showLyrics = true },
                    contentAlignment = Alignment.Center,
                ) {
                    // spinning vinyl behind the cover (NetEase signature)
                    VinylDisc(isPlaying = isPlaying, modifier = Modifier.size(330.dp))
                    SongCover(
                        current.coverRes,
                        250,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }

            // title & favorite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        artist,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // progress
            val displayPos = if (dragPosition >= 0f) dragPosition else position.toFloat()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Slider(
                    value = displayPos.coerceIn(0f, (duration.coerceAtLeast(1)).toFloat()),
                    onValueChange = { dragPosition = it },
                    onValueChangeFinished = {
                        if (dragPosition >= 0f) {
                            controller?.seekTo(dragPosition.toLong())
                        }
                        dragPosition = -1f
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = com.yueting.music.ui.theme.BrandAmber,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatDuration(displayPos.toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                    Text(formatDuration(duration), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                }
            }

            // volume panel
            if (showVolume) {
                VolumeSlider(
                    context = context,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                )
            }

            // controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = {
                    val svc = PlaybackService.instance
                    if (svc != null) {
                        svc.cyclePlayMode()
                    } else {
                        val next = mode.next()
                        PlaybackUiState.playMode.value = next
                        MusicController.controller?.let { next.applyTo(it) }
                    }
                }) {
                    Icon(
                        when (mode) {
                            PlayMode.LIST_LOOP -> Icons.Filled.Repeat
                            PlayMode.SINGLE_LOOP -> Icons.Filled.RepeatOne
                            PlayMode.SHUFFLE -> Icons.Filled.Shuffle
                            PlayMode.ORDER -> Icons.Filled.Repeat
                        },
                        contentDescription = "播放模式",
                        tint = if (mode == PlayMode.SHUFFLE || mode == PlayMode.SINGLE_LOOP) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        },
                    )
                }
                IconButton(onClick = { controller?.seekToPrevious() }) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "上一首",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
                // NetEase-style red circular play button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(com.yueting.music.ui.theme.BrandAmber, CircleShape)
                        .clickable {
                            val c = controller ?: run {
                                MusicController.connect(context)
                                MusicController.controller
                            }
                            if (isPlaying) c?.pause() else c?.play()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(onClick = { controller?.seekToNext() }) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "下一首",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            // 直接操作栏：高频操作一键直达（收藏/下载/加入歌单/歌词）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val isFav = favoriteIds.contains(current.id)
                val isDl = downloadedIds.contains(current.id)
                ActionIcon(
                    icon = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = if (isFav) "已收藏" else "收藏",
                    active = isFav,
                    onClick = { vm.toggleFavorite(current.id) },
                )
                ActionIcon(
                    icon = if (isDl) Icons.Filled.CheckCircle else Icons.Filled.Download,
                    label = if (isDl) "已下载" else "下载",
                    active = isDl,
                    onClick = {
                        if (isDl) uiScope.launch { repo.deleteDownload(current.id) }
                        else DownloadQueue.start(context, current)
                    },
                )
                ActionIcon(
                    icon = Icons.Filled.QueueMusic,
                    label = "加入歌单",
                    onClick = { showPlaylistPicker = true },
                )
                ActionIcon(
                    icon = Icons.Filled.Description,
                    label = if (showLyrics) "收起歌词" else "歌词",
                    active = showLyrics,
                    onClick = { showLyrics = !showLyrics },
                )
                IconButton(onClick = { sheetVisible = true }) {
                    Text("⋮", color = Color.White, fontSize = 18.sp)
                }
            }
            if (showPlaylistPicker) {
                PlaylistPickerSheet(
                    songId = current.id,
                    onDismiss = { showPlaylistPicker = false },
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (sheetVisible && song != null) {
        SongActionsSheet(song = song!!, onDismiss = { sheetVisible = false })
    }
}

/** Rotating vinyl record shown behind the album cover while playing. */
@Composable
private fun VinylDisc(isPlaying: Boolean, modifier: Modifier = Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (currentCoroutineContext().isActive) {
                angle += 0.5f
                delay(16)
            }
        }
    }
    Canvas(modifier = modifier) {
        rotate(angle) {
            val r = size.minDimension / 2f
            // body
            drawCircle(Color(0xFF101010), r)
            // grooves
            for (i in 1..6) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = r * (0.45f + i * 0.09f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            // label（品牌琥珀色）
            drawCircle(com.yueting.music.ui.theme.BrandAmber, r * 0.34f)
            // spindle hole
            drawCircle(Color.White, r * 0.05f)
        }
    }
}

@Composable
private fun LyricsView(
    songId: Long,
    durationMs: Long,
    positionMs: Long,
    offsetMs: Long = 0,
    modifier: Modifier = Modifier,
) {
    val lines = remember(songId, durationMs) { LyricsProvider.lyricsFor(songId, durationMs) }
    val listState = rememberLazyListState()
    val currentIndex = lines.indexOfLast { it.first + offsetMs <= positionMs }

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem(currentIndex.coerceAtLeast(0))
        }
    }

    if (lines.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("暂无歌词", color = Color.White.copy(alpha = 0.6f))
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            top = 120.dp, bottom = 120.dp,
        ),
    ) {
        items(lines.size) { i ->
            val (_, line) = lines[i]
            val active = i == currentIndex
            Text(
                line,
                color = if (active) Color.White else Color.White.copy(alpha = 0.4f),
                fontSize = if (active) 18.sp else 15.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun VolumeSlider(context: Context, modifier: Modifier = Modifier) {
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val max = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var volume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Slider(
            value = volume,
            onValueChange = {
                volume = it
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
            },
            valueRange = 0f..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
            ),
            modifier = Modifier.weight(1f),
        )
        Text(
            "${(volume / max * 100).toInt()}",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp,
        )
    }
}

/** 播放页直接操作栏的图标+文字按钮。 */
@Composable
private fun ActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) com.yueting.music.ui.theme.BrandAmber else Color.White,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 11.sp,
        )
    }
}
