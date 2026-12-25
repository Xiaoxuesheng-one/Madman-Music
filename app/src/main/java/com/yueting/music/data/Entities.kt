package com.yueting.music.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Track（曲目）——对齐开发文档 5.2：含 format / bitrate / local_path。 */
@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    /** 在线音源定位或内置资产路径 */
    val assetPath: String,
    val coverRes: String,
    val format: String = "wav",
    val bitrate: Int? = null,
    /** 用户自有/上传音频的本地路径（对应 Track.local_path） */
    val localPath: String? = null,
)

/** Favorite（收藏）——独立收藏关系实体，避免与歌单语义混淆。 */
@Entity(tableName = "favorites", primaryKeys = ["userId", "trackId"])
data class Favorite(
    val userId: String,
    val trackId: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverRes: String = "",
    val isSystem: Boolean = false,
    val isFavorited: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "songId"])
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

data class PlaylistWithSongs(
    val playlist: Playlist,
    val songs: List<Song>,
)

/** PlayHistory——增 duration_played_ms / source。 */
@Entity(tableName = "play_history")
data class PlayHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val playedAt: Long = System.currentTimeMillis(),
    val durationPlayedMs: Long = 0,
    val source: String = "local",
)

/** CacheEntry（离线缓存条目）——增容量/LRU/过期/状态字段。 */
@Entity(tableName = "downloaded_songs")
data class DownloadedSong(
    @PrimaryKey val songId: Long,
    val filePath: String,
    val quality: String,
    val downloadedAt: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0,
    val lastAccessed: Long = 0,
    val expiresAt: Long? = null,
    val status: String = "done",
    val progress: Float = 1f,
)

/** SearchHistory——历史实体化，支持单条删除。 */
@Entity(tableName = "search_history")
data class SearchHistoryRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val searchedAt: Long = System.currentTimeMillis(),
)

/** Preference（偏好）——M8 统一偏好读写。 */
@Entity(tableName = "preferences")
data class PreferenceRow(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** UploadTask（上传任务）——M5。 */
@Entity(tableName = "upload_tasks")
data class UploadTaskRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val localPath: String,
    val fileName: String,
    val sizeBytes: Long,
    val format: String,
    val status: String,
    val progress: Float = 0f,
    val errorCode: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Feedback（不感兴趣等反馈）——M9。 */
@Entity(tableName = "feedback")
data class FeedbackRow(
    @PrimaryKey val trackId: Long,
    val action: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** PlaybackState（播放状态持久化，用于进程重建续播）。 */
@Entity(tableName = "playback_state")
data class PlaybackStateRow(
    @PrimaryKey val id: Int = 1,
    val status: String? = null,
    val currentTrackId: Long? = null,
    val positionMs: Long = 0,
    val queue: String? = null,
)
