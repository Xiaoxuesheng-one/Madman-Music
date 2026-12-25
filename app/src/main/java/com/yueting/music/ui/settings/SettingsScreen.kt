package com.yueting.music.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.yueting.music.download.QualityStore
import com.yueting.music.ui.components.SectionHeader
import com.yueting.music.ui.components.toast
import java.util.Locale

/** P10 设置与缓存管理。 */
@Composable
fun SettingsScreen(
    navController: NavHostController,
    vm: SettingsViewModel = viewModel(),
) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val personalization by vm.personalization.collectAsStateWithLifecycle()
    val cacheUsage by vm.cacheUsage.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf(QualityStore.get(context)) }
    var wifiOnly by remember { mutableStateOf(QualityStore.wifiOnly(context)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
            Text("设置", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("主题", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.size(8.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色")
                    options.forEachIndexed { i, (value, label) ->
                        SegmentedButton(
                            selected = theme == value,
                            onClick = { vm.setTheme(value) },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                        ) { Text(label, fontSize = 12.sp) }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("播放与下载", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("下载音质", fontSize = 14.sp, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            val idx = QualityStore.OPTIONS.indexOf(quality)
                            val next = QualityStore.OPTIONS[(idx + 1) % QualityStore.OPTIONS.size]
                            QualityStore.set(context, next)
                            quality = next
                            toast(context, "下载音质：$next")
                        },
                    ) { Text(quality) }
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
                        checked = wifiOnly,
                        onCheckedChange = {
                            QualityStore.setWifiOnly(context, it)
                            wifiOnly = it
                        },
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("推荐与隐私", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("个性化推荐", fontSize = 14.sp)
                        Text(
                            "关闭后仅展示编辑位与榜单兜底内容",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = personalization == "on",
                        onCheckedChange = { vm.setPersonalization(it) },
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.clearSearchHistory() }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("清除搜索历史", fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(
                        "›",
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("缓存占用", fontSize = 14.sp)
                        Text(
                            formatSize(cacheUsage) + "（仅清理缓存目录，不影响本地/上传文件）",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { showClearCacheConfirm = true }) { Text("清理缓存") }
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAbout = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("关于悦听音乐与版权声明", fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("›", color = MaterialTheme.colorScheme.outline)
                }
            }
        }
        Spacer(Modifier.padding(16.dp))
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            title = { Text("清理缓存") },
            text = {
                Text("将删除全部离线缓存音频（${formatSize(cacheUsage)}），不影响本地上传文件与歌单数据。是否继续？")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.clearCache()
                        showClearCacheConfirm = false
                        toast(context, "缓存已清理")
                    },
                ) { Text("清理", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) { Text("取消") }
            },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于悦听音乐") },
            text = {
                Text(
                    "悦听音乐 v1.3.0\n\n" +
                        "本应用仅处理合法授权音源与用户自有/上传音频，" +
                        "不含 DRM 绕过与盗版分发。播放历史、搜索历史等个人数据仅存储于本设备，" +
                        "可在设置中清除。"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("关闭") }
            },
        )
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> String.format(Locale.CHINA, "%.2f GB", bytes.toDouble() / (1024.0.pow(3)))
    bytes >= 1L shl 20 -> String.format(Locale.CHINA, "%.1f MB", bytes.toDouble() / (1024.0.pow(2)))
    bytes >= 1024 -> String.format(Locale.CHINA, "%.0f KB", bytes.toDouble() / 1024.0)
    else -> "$bytes B"
}

private fun Double.pow(d: Int): Double {
    var result = 1.0
    repeat(d) { result *= this }
    return result
}
