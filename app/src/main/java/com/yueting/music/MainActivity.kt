package com.yueting.music

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yueting.music.data.MusicRepository
import com.yueting.music.ui.components.MiniPlayer
import com.yueting.music.ui.downloads.DownloadsScreen
import com.yueting.music.ui.home.HomeScreen
import com.yueting.music.ui.library.LibraryScreen
import com.yueting.music.ui.mine.MineScreen
import com.yueting.music.ui.player.PlayerScreen
import com.yueting.music.ui.playlist.PlaylistDetailScreen
import com.yueting.music.ui.queue.QueueScreen
import com.yueting.music.ui.search.SearchScreen
import com.yueting.music.ui.settings.SettingsScreen
import com.yueting.music.ui.theme.YueTingTheme
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val MINE = "mine"
    const val PLAYER = "player"
    const val DOWNLOADS = "downloads"
    const val QUEUE = "queue"
    const val SETTINGS = "settings"
    const val PLAYLIST_DETAIL = "playlist/{playlistId}"
    fun playlistDetail(id: Long) = "playlist/$id"
}

class MainActivity : ComponentActivity() {

    private val requestNotification =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val themePref by MusicRepository.getInstance(this)
                .observePref("theme", "system")
                .collectAsStateWithLifecycle(initialValue = "system")
            val dark = when (themePref) {
                "dark" -> true
                "light" -> false
                else -> null
            }
            YueTingTheme(darkTheme = dark) {
                YueTingRoot()
            }
        }
    }
}

@Composable
fun YueTingRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTabRoute = currentRoute in setOf(
        Routes.HOME, Routes.LIBRARY, Routes.SEARCH, Routes.MINE,
    )
    val context = LocalContext.current
    val repo = remember { MusicRepository.getInstance(context) }
    val onboarded by repo.observePref("onboarded", "no")
        .collectAsStateWithLifecycle(initialValue = "no")
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                if (isTabRoute) {
                    Column {
                        MiniPlayer(onOpen = { navController.navigate(Routes.PLAYER) })
                        NavigationBar {
                            NavigationBarItem(
                                selected = currentRoute == Routes.HOME,
                                onClick = { navController.switchTab(Routes.HOME) },
                                icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                label = { Text("首页") },
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.LIBRARY,
                                onClick = { navController.switchTab(Routes.LIBRARY) },
                                icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
                                label = { Text("音乐库") },
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.SEARCH,
                                onClick = { navController.switchTab(Routes.SEARCH) },
                                icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                label = { Text("搜索") },
                            )
                            NavigationBarItem(
                                selected = currentRoute == Routes.MINE,
                                onClick = { navController.switchTab(Routes.MINE) },
                                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                label = { Text("我的") },
                            )
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.HOME) { HomeScreen(navController) }
                composable(Routes.LIBRARY) { LibraryScreen(navController) }
                composable(Routes.SEARCH) { SearchScreen(navController) }
                composable(Routes.MINE) { MineScreen(navController) }
                composable(Routes.DOWNLOADS) { DownloadsScreen(navController) }
                composable(Routes.PLAYER) { PlayerScreen(navController) }
                composable(Routes.QUEUE) { QueueScreen(navController) }
                composable(Routes.SETTINGS) { SettingsScreen(navController) }
                composable(Routes.PLAYLIST_DETAIL) { entry ->
                    val id = entry.arguments?.getString("playlistId")?.toLongOrNull() ?: 0L
                    PlaylistDetailScreen(navController, id)
                }
            }
        }
        // P01 首次启动引导（权限说明与隐私提示）
        if (onboarded != "yes") {
            OnboardingOverlay(
                onDone = { scope.launch { repo.setPref("onboarded", "yes") } },
            )
        }
    }
}

@Composable
private fun OnboardingOverlay(onDone: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "悦听音乐",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                "发现 → 播放 → 收藏 → 离线收听 的完整闭环",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.size(32.dp))
            listOf(
                "通知权限：用于播放控制与下载进度通知，拒绝后仍可在前台使用",
                "离线缓存：下载内容仅存于应用缓存目录，可随时一键清理",
                "隐私说明：播放/搜索历史仅存储在本设备，不上传服务器",
            ).forEach { line ->
                Text(
                    "· $line",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            Spacer(Modifier.size(40.dp))
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("开始使用", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
