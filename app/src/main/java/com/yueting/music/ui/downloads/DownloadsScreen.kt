package com.yueting.music.ui.downloads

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.yueting.music.data.Song
import com.yueting.music.download.QualityStore
import com.yueting.music.player.PlaybackStarter
import com.yueting.music.ui.components.EmptyState
import com.yueting.music.ui.components.SectionHeader
import com.yueting.music.ui.components.SongCover

@Composable
fun DownloadsScreen(
    navController: NavHostController,
    vm: DownloadsViewModel = viewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
            Text("下载管理", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (state.downloaded.isNotEmpty()) {
                FilledTonalButton(
                    onClick = {
                        PlaybackStarter.play(context, state.downloaded, 0)
                    },
                ) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("播放全部")
                }
            }
        }
    }
    OfflineManageContent(vm)
}

/** 离线缓存与上传管理内容（P12 页与「我的」枢纽复用，统一内容管理入口）。 */
@Composable
fun OfflineManageContent(vm: DownloadsViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showQualityPicker by remember { mutableStateOf(false) }
    val uploadTasks by vm.uploadTasks.collectAsStateWithLifecycle()
    val uploadLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) vm.startUpload(context, uri)
    }

    Column(Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("下载设置", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.size(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("下载音质", fontSize = 14.sp, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { showQualityPicker = true }) {
                                Text(state.quality)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("仅在 Wi-Fi 下下载", fontSize = 14.sp)
                                Text(
                                    "关闭后将使用移动网络下载",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.wifiOnly,
                                onCheckedChange = { vm.setWifiOnly(it) },
                            )
                        }
                    }
                }
            }

            if (state.activeSongs.isNotEmpty()) {
                item { SectionHeader("下载中 (${state.activeSongs.size})") }
                items(state.activeSongs, key = { "a-${it.id}" }) { song ->
                    ActiveDownloadRow(
                        song = song,
                        progress = state.progress[song.id] ?: 0f,
                        onCancel = { vm.cancelDownload(song.id) },
                    )
                }
            }

            item { SectionHeader("已下载 (${state.downloaded.size})") }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "上传管理",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    FilledTonalButton(onClick = {
                        uploadLauncher.launch(arrayOf("audio/*"))
                    }) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("上传音频")
                    }
                }
            }
            items(uploadTasks, key = { "u-${it.id}" }) { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(task.fileName, fontSize = 14.sp, maxLines = 1)
                        Text(
                            "${task.format.uppercase()} · ${
                                if (task.sizeBytes >= 1024 * 1024)
                                    "%.1f MB".format(task.sizeBytes / 1048576.0)
                                else "${task.sizeBytes / 1024} KB"
                            } · ${
                                when (task.status) {
                                    "done" -> "已完成"
                                    "failed" -> "失败(${task.errorCode ?: "E_NETWORK"})"
                                    else -> "${(task.progress * 100).toInt()}%"
                                }
                            }",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (task.status == "uploading") {
                            LinearProgressIndicator(
                                progress = { task.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                            )
                        }
                    }
                    when (task.status) {
                        "uploading" -> IconButton(onClick = { vm.cancelUpload(task.id) }) {
                            Icon(Icons.Filled.Cancel, "取消", tint = MaterialTheme.colorScheme.error)
                        }
                        "failed" -> IconButton(onClick = { vm.retryUpload(task.id) }) {
                            Icon(Icons.Filled.Refresh, "重试")
                        }
                        else -> IconButton(onClick = { vm.deleteUpload(task.id) }) {
                            Icon(Icons.Filled.Delete, "删除")
                        }
                    }
                }
            }
            if (state.downloaded.isEmpty() && state.activeSongs.isEmpty()) {
                item { EmptyState(text = "还没有下载内容，去歌曲菜单里选择「下载」吧") }
            }
            items(state.downloaded, key = { "d-${it.id}" }) { song ->
                DownloadedRow(
                    song = song,
                    onPlay = {
                        val index = state.downloaded.indexOf(song)
                        PlaybackStarter.play(context, state.downloaded, index)
                    },
                    onDelete = { vm.deleteDownload(song.id) },
                )
            }
        }
    }

    if (showQualityPicker) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showQualityPicker = false },
            title = { Text("下载音质") },
            text = {
                Column {
                    QualityStore.OPTIONS.forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.setQuality(q)
                                    showQualityPicker = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                q,
                                modifier = Modifier.weight(1f),
                                color = if (q == state.quality) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (q == state.quality) FontWeight.Bold else FontWeight.Normal,
                            )
                            if (q == state.quality) {
                                Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityPicker = false }) { Text("关闭") }
            },
        )
    }
}

@Composable
private fun ActiveDownloadRow(song: Song, progress: Float, onCancel: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SongCover(song.coverRes, 44)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, fontSize = 14.sp, maxLines = 1)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            )
            Text(
                "${(progress * 100).toInt()}%",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onCancel) {
            Icon(Icons.Filled.Cancel, contentDescription = "取消下载", tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun DownloadedRow(song: Song, onPlay: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SongCover(song.coverRes, 44)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, fontSize = 14.sp, maxLines = 1)
            Text(
                song.artist,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = "已下载",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "删除下载")
        }
    }
}
