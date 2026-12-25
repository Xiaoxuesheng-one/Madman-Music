package com.yueting.music.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

/**
 * 领域能力层唯一数据入口（M2/M3/M6/M8/M9 的数据侧），
 * 对齐《移动端音乐APP开发文档》5.2/5.3 的数据模型与同步策略。
 */
class MusicRepository private constructor(
    private val context: Context,
    private val db: AppDatabase,
) {
    private val songDao = db.songDao()
    private val favoriteDao = db.favoriteDao()
    private val playlistDao = db.playlistDao()
    private val crossRefDao = db.crossRefDao()
    private val historyDao = db.historyDao()
    private val downloadDao = db.downloadDao()
    private val searchHistoryDao = db.searchHistoryDao()
    private val preferenceDao = db.preferenceDao()
    private val uploadDao = db.uploadDao()
    private val feedbackDao = db.feedbackDao()
    private val playbackStateDao = db.playbackStateDao()

    companion object {
        const val USER_LOCAL = "local"
        const val CACHE_CAPACITY_BYTES = 200L * 1024 * 1024
        const val UPLOAD_MAX_BYTES = 200L * 1024 * 1024
        val UPLOAD_FORMATS = listOf("mp3", "m4a", "flac", "wav")

        @Volatile
        private var INSTANCE: MusicRepository? = null

        fun getInstance(context: Context): MusicRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: MusicRepository(
                    context.applicationContext,
                    AppDatabase.getInstance(context),
                ).also { INSTANCE = it }
            }
    }

    // ---------- 曲库 ----------
    val allSongs: Flow<List<Song>> = songDao.observeAll()
    val favoriteSongs: Flow<List<Song>> = songDao.observeFavorites(USER_LOCAL)
    val favoriteIds: Flow<Set<Long>> =
        songDao.observeFavoriteIds(USER_LOCAL).map { it.toSet() }

    val playlistSummaries: Flow<List<PlaylistDao.PlaylistSummary>> = playlistDao.observeSummaries()
    val favoritedSummaries: Flow<List<PlaylistDao.PlaylistSummary>> =
        playlistDao.observeFavoritedSummaries()
    val chartSummaries: Flow<List<PlaylistDao.PlaylistSummary>> =
        playlistDao.observeChartSummaries()
    val userPlaylists: Flow<List<Playlist>> = playlistDao.observeUserPlaylists()
    val downloadedSongs: Flow<List<DownloadedSong>> = downloadDao.observeAll()
    val recentHistory: Flow<List<Long>> = historyDao.observeRecentIds(30)
    val cacheUsage: Flow<Long> = downloadDao.observeUsage().map { it ?: 0L }

    private val downloadedIds = MutableStateFlow<Set<Long>>(emptySet())
    val downloadedIdsFlow: Flow<Set<Long>> = downloadDao.observeIds()
        .map { it.toSet() }
        .onEach { downloadedIds.value = it }

    suspend fun refreshDownloadedIds() {
        downloadedIds.value = downloadDao.observeIds().first().toSet()
    }

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        try {
            if (songDao.count() > 0) return@withContext
            val seeds = SeedData.songs()
            val insertedIds = songDao.insertAll(seeds)
            SeedData.seedPlaylists().forEach { (playlist, indexes) ->
                val pid = playlistDao.insert(playlist)
                val refs = indexes.mapNotNull { idx ->
                    insertedIds.getOrNull(idx)?.let { PlaylistSongCrossRef(pid, it) }
                }
                if (refs.isNotEmpty()) crossRefDao.insertAll(refs)
            }
            refreshDownloadedIds()
        } catch (e: Exception) {
            Log.e("YueTing", "seed failed", e)
        }
    }

    suspend fun getSongsByIds(ids: List<Long>): List<Song> = withContext(Dispatchers.IO) {
        val byId = songDao.getByIds(ids).associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }

    suspend fun getSong(id: Long): Song? = withContext(Dispatchers.IO) { songDao.getById(id) }

    // ---------- 收藏（Favorite 实体） ----------
    suspend fun toggleFavoriteSong(songId: Long): Boolean = withContext(Dispatchers.IO) {
        val has = favoriteDao.contains(USER_LOCAL, songId) > 0
        if (has) {
            favoriteDao.remove(USER_LOCAL, songId)
        } else {
            favoriteDao.add(Favorite(USER_LOCAL, songId))
        }
        !has
    }

    suspend fun toggleFavoritePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        val currentlyFav = playlistDao.observeFavoritedSummaries().first()
            .any { it.id == playlistId }
        playlistDao.setFavorited(playlistId, !currentlyFav)
    }

    // ---------- 歌单 ----------
    suspend fun createPlaylist(name: String, description: String): Long =
        withContext(Dispatchers.IO) {
            playlistDao.insert(
                Playlist(name = name.trim(), description = description.trim(), coverRes = "cover01"),
            )
        }

    suspend fun updatePlaylist(playlist: Playlist) = withContext(Dispatchers.IO) {
        playlistDao.update(playlist)
    }

    suspend fun deletePlaylist(playlist: Playlist) = withContext(Dispatchers.IO) {
        crossRefDao.deleteForPlaylist(playlist.id)
        playlistDao.delete(playlist)
    }

    fun playlistSongs(playlistId: Long): Flow<PlaylistWithSongs?> =
        kotlinx.coroutines.flow.combine(
            playlistDao.observePlaylist(playlistId),
            songDao.observeInPlaylist(playlistId),
        ) { pl, songs -> pl?.let { PlaylistWithSongs(it, songs) } }

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) =
        withContext(Dispatchers.IO) {
            crossRefDao.insertAll(songIds.map { PlaylistSongCrossRef(playlistId, it) })
        }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) =
        withContext(Dispatchers.IO) { crossRefDao.remove(playlistId, songId) }

    /** 歌单内曲目上移/下移：重写 addedAt 顺序（开发文档 4.3.4 排序持久化）。 */
    suspend fun reorderPlaylistSong(playlistId: Long, songId: Long, delta: Int) =
        withContext(Dispatchers.IO) {
            val ids = crossRefDao.getSongIds(playlistId).toMutableList()
            val from = ids.indexOf(songId)
            val to = from + delta
            if (from < 0 || to < 0 || to >= ids.size) return@withContext
            ids.removeAt(from)
            ids.add(to, songId)
            crossRefDao.deleteForPlaylist(playlistId)
            crossRefDao.insertAll(
                ids.mapIndexed { i, id -> PlaylistSongCrossRef(playlistId, id, addedAt = i.toLong()) },
            )
        }

    suspend fun isInPlaylist(playlistId: Long, songId: Long): Boolean =
        withContext(Dispatchers.IO) { crossRefDao.contains(playlistId, songId) > 0 }

    suspend fun playlistsForSong(songId: Long): List<Playlist> = withContext(Dispatchers.IO) {
        crossRefDao.playlistIdsForSong(songId).mapNotNull { id ->
            playlistDao.observePlaylist(id).first()
        }
    }

    suspend fun getPlaylist(id: Long): Playlist? = withContext(Dispatchers.IO) {
        playlistDao.getById(id)
    }

    // ---------- 播放历史 ----------
    suspend fun recordPlay(songId: Long, source: String = "local") = withContext(Dispatchers.IO) {
        historyDao.insert(PlayHistory(songId = songId, source = source))
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) { historyDao.clear() }

    // ---------- 搜索历史（实体化，支持单条删除） ----------
    val searchHistory: Flow<List<SearchHistoryRow>> = searchHistoryDao.observeAll()

    suspend fun addSearchHistory(keyword: String) = withContext(Dispatchers.IO) {
        val q = keyword.trim()
        if (q.isEmpty()) return@withContext
        searchHistoryDao.deleteOne(q)
        searchHistoryDao.insert(SearchHistoryRow(keyword = q))
    }

    suspend fun deleteSearchHistoryOne(keyword: String) =
        withContext(Dispatchers.IO) { searchHistoryDao.deleteOne(keyword) }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) { searchHistoryDao.clear() }

    // ---------- 偏好（M8） ----------
    suspend fun getPref(key: String, default: String = ""): String =
        withContext(Dispatchers.IO) { preferenceDao.get(key)?.value ?: default }

    suspend fun setPref(key: String, value: String) = withContext(Dispatchers.IO) {
        preferenceDao.set(PreferenceRow(key, value))
    }

    fun observePref(key: String, default: String = ""): Flow<String> =
        preferenceDao.observeAll().map { rows ->
            rows.firstOrNull { it.key == key }?.value ?: default
        }

    // ---------- 反馈（M9） ----------
    val dislikedIds: Flow<Set<Long>> =
        feedbackDao.observeDislikedIds().map { it.toSet() }

    suspend fun addDislike(trackId: Long) = withContext(Dispatchers.IO) {
        feedbackDao.insert(FeedbackRow(trackId, "dislike"))
    }

    // ---------- 搜索（含歌词维度） ----------
    data class SearchResults(
        val songs: List<Song>,
        val artists: List<String>,
        val albums: List<String>,
        val playlists: List<Playlist>,
    )

    suspend fun search(
        query: String,
        localOnly: Boolean = false,
        downloadedIdsSnapshot: Set<Long> = emptySet(),
    ): SearchResults = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            return@withContext SearchResults(emptyList(), emptyList(), emptyList(), emptyList())
        }
        val songsAll = songDao.observeAll().first()
            .let { all ->
                if (localOnly) {
                    val cached = downloadDao.observeIds().first().toSet()
                    all.filter { cached.contains(it.id) || it.localPath != null }
                } else all
            }
        val matched = songsAll.filter { song ->
            song.title.lowercase().contains(q) ||
                song.artist.lowercase().contains(q) ||
                song.album.lowercase().contains(q) ||
                song.genre.lowercase().contains(q) ||
                com.yueting.music.util.LyricsProvider
                    .lyricsFor(song.id, song.durationMs)
                    .any { it.second.lowercase().contains(q) }
        }
        val artists = songsAll.map { it.artist }.distinct().filter { it.lowercase().contains(q) }
        val albums = songsAll.map { it.album }.distinct().filter { it.lowercase().contains(q) }
        val playlists = playlistDao.observeUserPlaylists().first()
            .filter { it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
        SearchResults(matched, artists, albums, playlists)
    }

    // ---------- 离线缓存（M6：容量/LRU/清理） ----------
    private fun cacheDir(): File = File(context.filesDir, "music").apply { mkdirs() }

    private fun uploadsDir(): File = File(context.filesDir, "uploads").apply { mkdirs() }

    suspend fun downloadSong(
        song: Song,
        quality: String,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val (input, totalRaw) = openSourceStream(song)
                ?: return@withContext Result.failure(IllegalStateException("音源不可用"))
            if (totalRaw > CACHE_CAPACITY_BYTES) {
                return@withContext Result.failure(QuotaExceededException())
            }
            evictIfNeeded(totalRaw)
            val target = File(cacheDir(), "song_${song.id}.bin")
            downloadDao.insert(
                DownloadedSong(
                    songId = song.id,
                    filePath = target.absolutePath,
                    quality = quality,
                    status = "downloading",
                    progress = 0f,
                ),
            )
            val total = maxOf(1L, totalRaw)
            var lastReported = -1f
            target.outputStream().use { out ->
                input.use { sin ->
                    val buf = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        val n = sin.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        written += n
                        val p = min(1f, written.toFloat() / total)
                        if (p - lastReported >= 0.05f || p == 1f) {
                            lastReported = p
                            onProgress(p)
                            downloadDao.updateStatus(song.id, "downloading", p)
                        }
                        delay(18)
                    }
                }
            }
            val now = System.currentTimeMillis()
            downloadDao.insert(
                DownloadedSong(
                    songId = song.id,
                    filePath = target.absolutePath,
                    quality = quality,
                    downloadedAt = now,
                    sizeBytes = target.length(),
                    lastAccessed = now,
                    status = "done",
                    progress = 1f,
                ),
            )
            refreshDownloadedIds()
            Result.success(target)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            downloadDao.updateStatus(song.id, "failed", 0f)
            Result.failure(e)
        }
    }

    class QuotaExceededException : Exception("E_QUOTA")

    /** LRU 淘汰：超出容量时删除最久未访问的缓存（仅缓存目录，不碰用户文件）。 */
    private suspend fun evictIfNeeded(incomingBytes: Long = 0) {
        var usage = downloadDao.observeUsage().first() ?: 0L
        while (usage + incomingBytes > CACHE_CAPACITY_BYTES) {
            val oldest = downloadDao.getAllByLru().firstOrNull() ?: break
            runCatching { File(oldest.filePath).delete() }
            downloadDao.delete(oldest.songId)
            usage -= oldest.sizeBytes
        }
    }

    suspend fun cacheUsageBytes(): Long = downloadDao.observeUsage().first() ?: 0L

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        downloadDao.getAllByLru().forEach { runCatching { File(it.filePath).delete() } }
        downloadDao.deleteAll()
        refreshDownloadedIds()
    }

    suspend fun deleteDownload(songId: Long) = withContext(Dispatchers.IO) {
        val d = downloadDao.getBySongId(songId)
        if (d != null) {
            runCatching { File(d.filePath).delete() }
            downloadDao.delete(songId)
            refreshDownloadedIds()
        }
    }

    suspend fun downloadedFileFor(songId: Long): File? = withContext(Dispatchers.IO) {
        downloadDao.getBySongId(songId)?.let { f ->
            File(f.filePath).takeIf { it.exists() && it.length() > 0 }
        }
    }

    /** 播放时刷新 LRU 访问时间。 */
    suspend fun touchCache(songId: Long) = withContext(Dispatchers.IO) {
        if (downloadDao.getBySongId(songId) != null) {
            downloadDao.touch(songId, System.currentTimeMillis())
        }
    }

    suspend fun isDownloaded(songId: Long): Boolean =
        withContext(Dispatchers.IO) { downloadDao.getBySongId(songId) != null }

    /** 打开音源流并返回总字节数：本地/上传文件 → 内置资产。 */
    private fun openSourceStream(song: Song): Pair<java.io.InputStream, Long>? {
        song.localPath?.let { p ->
            val f = File(p)
            if (f.exists()) return Pair(f.inputStream(), f.length())
        }
        if (song.assetPath.isNotBlank()) {
            return runCatching {
                val stream = context.assets.open(song.assetPath)
                Pair(stream, stream.available().toLong())
            }.getOrNull()
        }
        return null
    }

    // ---------- 上传（M5） ----------
    val uploadTasks: Flow<List<UploadTaskRow>> = uploadDao.observeAll()

    suspend fun createUploadTask(path: String, name: String, size: Long, format: String): Long =
        withContext(Dispatchers.IO) {
            uploadDao.insert(
                UploadTaskRow(
                    localPath = path, fileName = name, sizeBytes = size,
                    format = format, status = "uploading", progress = 0f,
                ),
            )
        }

    suspend fun updateUploadTask(task: UploadTaskRow) = withContext(Dispatchers.IO) {
        uploadDao.update(task)
    }

    suspend fun deleteUploadTask(id: Long) = withContext(Dispatchers.IO) {
        val task = uploadDao.observeAll().first().firstOrNull { it.id == id }
        if (task != null && task.status != "done") {
            runCatching { File(task.localPath).delete() }
        }
        uploadDao.delete(id)
    }

    /** 上传完成后登记为本地曲目（local_path），可离线播放。 */
    suspend fun registerUploadedSong(path: String, fileName: String, format: String): Song =
        withContext(Dispatchers.IO) {
            val title = fileName.substringBeforeLast('.')
            val id = songDao.insert(
                Song(
                    title = title,
                    artist = "本地上传",
                    album = "本地上传",
                    genre = "本地",
                    durationMs = 0,
                    assetPath = "",
                    coverRes = "cover01",
                    format = format,
                    localPath = path,
                ),
            )
            songDao.getById(id) ?: throw IllegalStateException("insert failed")
        }

    // ---------- 播放状态持久化（续播） ----------
    suspend fun savePlaybackState(
        status: String?,
        currentTrackId: Long?,
        positionMs: Long,
        queueIds: List<Long>,
    ) = withContext(Dispatchers.IO) {
        playbackStateDao.save(
            PlaybackStateRow(
                id = 1, status = status, currentTrackId = currentTrackId,
                positionMs = positionMs, queue = queueIds.joinToString(","),
            ),
        )
    }

    suspend fun getPlaybackState(): PlaybackStateRow? =
        withContext(Dispatchers.IO) { playbackStateDao.get() }

    // ---------- 推荐辅助 ----------
    suspend fun dislikedSnapshot(): Set<Long> = feedbackDao.observeDislikedIds().first().toSet()
}
