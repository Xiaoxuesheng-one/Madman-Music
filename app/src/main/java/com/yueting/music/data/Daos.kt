package com.yueting.music.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY id")
    fun observeAll(): Flow<List<Song>>

    @Query(
        "SELECT songs.* FROM songs INNER JOIN favorites " +
            "ON songs.id = favorites.trackId WHERE favorites.userId = :userId " +
            "ORDER BY favorites.createdAt DESC",
    )
    fun observeFavorites(userId: String): Flow<List<Song>>

    @Query("SELECT trackId FROM favorites WHERE userId = :userId")
    fun observeFavoriteIds(userId: String): Flow<List<Long>>

    @Query("SELECT * FROM songs WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<Song>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getById(id: Long): Song?

    @Query("SELECT COUNT(*) FROM songs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(songs: List<Song>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: Song): Long

    @Query(
        "SELECT songs.* FROM songs " +
            "INNER JOIN playlist_songs ps ON songs.id = ps.songId " +
            "WHERE ps.playlistId = :playlistId ORDER BY ps.addedAt",
    )
    fun observeInPlaylist(playlistId: Long): Flow<List<Song>>

    @Query("SELECT DISTINCT artist FROM songs ORDER BY artist")
    fun observeArtists(): Flow<List<String>>

    @Query("SELECT DISTINCT album FROM songs ORDER BY album")
    fun observeAlbums(): Flow<List<String>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getByIdSync(id: Long): Song?
}

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE userId = :userId AND trackId = :trackId")
    suspend fun remove(userId: String, trackId: Long)

    @Query("SELECT COUNT(*) FROM favorites WHERE userId = :userId AND trackId = :trackId")
    suspend fun contains(userId: String, trackId: Long): Int
}

private const val SUMMARY_COLS =
    "SELECT p.id AS id, p.name AS name, p.description AS description, " +
        "p.coverRes AS coverRes, p.isSystem AS isSystem, p.isFavorited AS isFavorited, " +
        "p.createdAt AS createdAt, " +
        "(SELECT COUNT(*) FROM playlist_songs WHERE playlistId = p.id) AS songCount "

@Dao
interface PlaylistDao {
    data class PlaylistSummary(
        val id: Long,
        val name: String,
        val description: String,
        val coverRes: String,
        val isSystem: Boolean,
        val isFavorited: Boolean,
        val createdAt: Long,
        val songCount: Int,
    )

    @Query("SELECT * FROM playlists WHERE isSystem = 0 ORDER BY createdAt DESC")
    fun observeUserPlaylists(): Flow<List<Playlist>>

    @Query("$SUMMARY_COLS FROM playlists p WHERE p.isSystem = 0 ORDER BY p.createdAt DESC")
    fun observeSummaries(): Flow<List<PlaylistSummary>>

    @Query("$SUMMARY_COLS FROM playlists p WHERE p.isSystem = 0 AND p.isFavorited = 1 ORDER BY p.createdAt DESC")
    fun observeFavoritedSummaries(): Flow<List<PlaylistSummary>>

    @Query("$SUMMARY_COLS FROM playlists p WHERE p.isSystem = 1 ORDER BY p.createdAt DESC")
    fun observeChartSummaries(): Flow<List<PlaylistSummary>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<Playlist?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getById(id: Long): Playlist?

    @Insert
    suspend fun insert(playlist: Playlist): Long

    @androidx.room.Update
    suspend fun update(playlist: Playlist)

    @Delete
    suspend fun delete(playlist: Playlist)

    @Query("UPDATE playlists SET isFavorited = :fav WHERE id = :id")
    suspend fun setFavorited(id: Long, fav: Boolean)
}

@Dao
interface CrossRefDao {
    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY addedAt")
    fun observeSongIds(playlistId: Long): Flow<List<Long>>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY addedAt")
    suspend fun getSongIds(playlistId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(refs: List<PlaylistSongCrossRef>)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun remove(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun deleteForPlaylist(playlistId: Long)

    @Query("SELECT COUNT(*) FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun contains(playlistId: Long, songId: Long): Int

    @Query("SELECT playlistId FROM playlist_songs WHERE songId = :songId")
    suspend fun playlistIdsForSong(songId: Long): List<Long>
}

@Dao
interface HistoryDao {
    @Insert
    suspend fun insert(history: PlayHistory)

    @Query("SELECT songId FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecentIds(limit: Int): Flow<List<Long>>

    @Query("DELETE FROM play_history")
    suspend fun clear()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloaded_songs ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadedSong>>

    @Query("SELECT songId FROM downloaded_songs")
    fun observeIds(): Flow<List<Long>>

    @Query("SELECT SUM(sizeBytes) FROM downloaded_songs")
    fun observeUsage(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(downloaded: DownloadedSong)

    @Query("DELETE FROM downloaded_songs WHERE songId = :songId")
    suspend fun delete(songId: Long)

    @Query("DELETE FROM downloaded_songs")
    suspend fun deleteAll()

    @Query("UPDATE downloaded_songs SET lastAccessed = :ts WHERE songId = :songId")
    suspend fun touch(songId: Long, ts: Long)

    @Query(
        "UPDATE downloaded_songs SET status = :status, progress = :progress " +
            "WHERE songId = :songId",
    )
    suspend fun updateStatus(songId: Long, status: String, progress: Float)

    @Query("SELECT * FROM downloaded_songs WHERE songId = :songId")
    suspend fun getBySongId(songId: Long): DownloadedSong?

    @Query("SELECT * FROM downloaded_songs ORDER BY lastAccessed ASC")
    suspend fun getAllByLru(): List<DownloadedSong>
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20")
    fun observeAll(): Flow<List<SearchHistoryRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: SearchHistoryRow)

    @Query("DELETE FROM search_history WHERE keyword = :keyword")
    suspend fun deleteOne(keyword: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM preferences WHERE key = :key")
    suspend fun get(key: String): PreferenceRow?

    @Query("SELECT * FROM preferences ORDER BY key")
    fun observeAll(): Flow<List<PreferenceRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(row: PreferenceRow)

    @Query("DELETE FROM preferences WHERE key = :key")
    suspend fun delete(key: String)
}

@Dao
interface UploadDao {
    @Query("SELECT * FROM upload_tasks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UploadTaskRow>>

    @Insert
    suspend fun insert(task: UploadTaskRow): Long

    @androidx.room.Update
    suspend fun update(task: UploadTaskRow)

    @Query("DELETE FROM upload_tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface FeedbackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: FeedbackRow)

    @Query("SELECT trackId FROM feedback WHERE action = 'dislike'")
    fun observeDislikedIds(): Flow<List<Long>>
}

@Dao
interface PlaybackStateDao {
    @Query("SELECT * FROM playback_state WHERE id = 1")
    suspend fun get(): PlaybackStateRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(row: PlaybackStateRow)
}
