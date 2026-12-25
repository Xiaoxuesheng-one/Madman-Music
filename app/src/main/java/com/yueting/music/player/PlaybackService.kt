package com.yueting.music.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.yueting.music.MainActivity
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import com.yueting.music.util.CoverCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class PlaybackService : MediaSessionService() {

    companion object {
        const val EXTRA_SONG_IDS = "extra_song_ids"
        const val EXTRA_START_INDEX = "extra_start_index"
        const val EXTRA_SHUFFLE = "extra_shuffle"

        @Volatile
        var instance: PlaybackService? = null
            private set
    }

    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var coverBySongId: Map<Long, String> = emptyMap()

    override fun onCreate() {
        super.onCreate()
        instance = this
        player = ExoPlayer.Builder(this).build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val songId = mediaItem?.mediaId?.toLongOrNull()
                songId?.let { id ->
                    coverBySongId[id]?.let { PlaybackUiState.coverRes.value = it }
                }
                songId?.let { id ->
                    serviceScope.launch {
                        MusicRepository.getInstance(this@PlaybackService).recordPlay(id)
                    }
                }
                PlaybackUiState.queueIndex.value = player.currentMediaItemIndex
                persistState()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) persistState()
            }
        })
        val sessionIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionIntent)
            .build()
        restorePersistedQueue()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val ids = intent?.getLongArrayExtra(EXTRA_SONG_IDS)
        if (ids != null && ids.isNotEmpty()) {
            val startIndex = intent.getIntExtra(EXTRA_START_INDEX, 0)
                .coerceIn(0, ids.size - 1)
            val shuffle = intent.getBooleanExtra(EXTRA_SHUFFLE, false)
            serviceScope.launch {
                loadAndPlay(ids.toList(), startIndex, shuffle)
            }
        }
        return START_STICKY
    }

    private suspend fun loadAndPlay(songIds: List<Long>, startIndex: Int, shuffle: Boolean) {
        val repository = MusicRepository.getInstance(this)
        val songs = repository.getSongsByIds(songIds)
        if (songs.isEmpty()) return
        val online = com.yueting.music.data.NetworkMonitor.isOnline.value
        val items = songs.mapNotNull { song ->
            val downloaded = repository.downloadedFileFor(song.id)
            if (!online && downloaded == null && song.localPath == null) {
                // 离线时仅播放已缓存或本地/上传曲目
                return@mapNotNull null
            }
            mediaItemFor(song, downloaded)
        }
        if (items.isEmpty()) {
            Toast.makeText(this, "离线状态下暂无已下载的歌曲可播放", Toast.LENGTH_SHORT).show()
            return
        }
        coverBySongId = songs.associate { it.id to it.coverRes }
        val playableIds = songs.filter { song ->
            online || repository.downloadedFileFor(song.id) != null || song.localPath != null
        }.map { it.id }
        player.setMediaItems(items)
        player.shuffleModeEnabled = shuffle || PlaybackUiState.playMode.value == PlayMode.SHUFFLE
        PlaybackUiState.playMode.value.applyTo(player)
        val targetIndex = playableIds.indexOf(songIds[startIndex]).coerceAtLeast(0)
        PlaybackUiState.queueIds.value = playableIds
        PlaybackUiState.queueIndex.value = targetIndex
        player.seekToDefaultPosition(targetIndex)
        player.prepare()
        player.play()
    }

    /** 音源 URI 解析：本地/上传文件 → 离线缓存 → 内置资产。 */
    private fun mediaItemFor(song: Song, downloaded: File?): MediaItem {
        val local = song.localPath?.let { File(it) }?.takeIf { it.exists() }
        val uri = when {
            local != null -> Uri.fromFile(local)
            downloaded != null -> Uri.fromFile(downloaded)
            else -> Uri.parse("asset:///${song.assetPath}")
        }
        return MediaItem.Builder()
            .setUri(uri)
            .setMediaId(song.id.toString())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkData(artworkData(song))
                    .build(),
            )
            .build()
    }

    /** 持久化播放状态（开发文档 5.2 PlaybackState / 7.4 进程重建恢复）。 */
    private fun persistState() {
        serviceScope.launch {
            MusicRepository.getInstance(this@PlaybackService).savePlaybackState(
                status = PlaybackUiState.status.value.name,
                currentTrackId = PlaybackUiState.currentSongId.value,
                positionMs = player.currentPosition.coerceAtLeast(0),
                queueIds = PlaybackUiState.queueIds.value,
            )
        }
    }

    /** 进程/服务重建时恢复上次队列（暂停态，不自动播放）。 */
    private fun restorePersistedQueue() {
        serviceScope.launch {
            val repo = MusicRepository.getInstance(this@PlaybackService)
            val st = repo.getPlaybackState() ?: return@launch
            val queue = st.queue?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()
            if (queue.isEmpty()) return@launch
            val songs = repo.getSongsByIds(queue)
            if (songs.isEmpty()) return@launch
            coverBySongId = songs.associate { it.id to it.coverRes }
            val items = songs.map { mediaItemFor(it, repo.downloadedFileFor(it.id)) }
            player.setMediaItems(items)
            val idx = st.currentTrackId?.let { cid ->
                songs.indexOfFirst { it.id == cid }
            }?.coerceAtLeast(0) ?: 0
            player.seekTo(idx, st.positionMs.coerceAtLeast(0))
            player.prepare()
            PlaybackUiState.queueIds.value = songs.map { it.id }
            PlaybackUiState.queueIndex.value = idx
            PlaybackUiState.coverRes.value = songs.getOrNull(idx)?.coverRes
        }
    }

    private fun artworkData(song: Song): ByteArray? {
        val bmp = CoverCache.get(this, song) ?: return null
        val stream = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, stream)
        return stream.toByteArray()
    }

    /** Cycle playback mode; callable from the UI while the service is alive. */
    fun cyclePlayMode() {
        val next = PlaybackUiState.playMode.value.next()
        PlaybackUiState.playMode.value = next
        next.applyTo(player)
        serviceScope.launch {
            MusicRepository.getInstance(this@PlaybackService)
                .setPref("repeat_mode", next.name)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession =
        mediaSession

    override fun onDestroy() {
        persistState()
        mediaSession.release()
        player.release()
        instance = null
        super.onDestroy()
    }
}
