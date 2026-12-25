package com.yueting.music.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Song::class,
        Favorite::class,
        Playlist::class,
        PlaylistSongCrossRef::class,
        PlayHistory::class,
        DownloadedSong::class,
        SearchHistoryRow::class,
        PreferenceRow::class,
        UploadTaskRow::class,
        FeedbackRow::class,
        PlaybackStateRow::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun crossRefDao(): CrossRefDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun preferenceDao(): PreferenceDao
    abstract fun uploadDao(): UploadDao
    abstract fun feedbackDao(): FeedbackDao
    abstract fun playbackStateDao(): PlaybackStateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * v1 → v2：对齐开发文档 5.2 数据模型。
         * songs 重建以移除 isFavorite（收藏迁移到 favorites 表）；
         * playlist_songs 先无外键重建、再带外键重建，规避 DROP TABLE 级联。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS favorites (" +
                        "userId TEXT NOT NULL, trackId INTEGER NOT NULL, " +
                        "createdAt INTEGER NOT NULL, PRIMARY KEY(userId, trackId))",
                )
                db.execSQL(
                    "INSERT OR IGNORE INTO favorites (userId, trackId, createdAt) " +
                        "SELECT 'local', id, CAST(strftime('%s','now') AS INTEGER) * 1000 " +
                        "FROM songs WHERE isFavorite = 1",
                )
                // playlist_songs → 无外键中间表
                db.execSQL(
                    "CREATE TABLE playlist_songs_mid (" +
                        "playlistId INTEGER NOT NULL, songId INTEGER NOT NULL, " +
                        "addedAt INTEGER NOT NULL, PRIMARY KEY(playlistId, songId))",
                )
                db.execSQL(
                    "INSERT INTO playlist_songs_mid SELECT playlistId, songId, addedAt FROM playlist_songs",
                )
                db.execSQL("DROP TABLE playlist_songs")
                // songs 重建（无 isFavorite，含 format/bitrate/localPath）
                db.execSQL(
                    "CREATE TABLE songs_new (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "title TEXT NOT NULL, artist TEXT NOT NULL, album TEXT NOT NULL, " +
                        "genre TEXT NOT NULL, durationMs INTEGER NOT NULL, " +
                        "assetPath TEXT NOT NULL, coverRes TEXT NOT NULL, " +
                        "format TEXT NOT NULL DEFAULT 'wav', bitrate INTEGER, localPath TEXT)",
                )
                db.execSQL(
                    "INSERT INTO songs_new (id, title, artist, album, genre, durationMs, assetPath, coverRes) " +
                        "SELECT id, title, artist, album, genre, durationMs, assetPath, coverRes FROM songs",
                )
                db.execSQL("DROP TABLE songs")
                db.execSQL("ALTER TABLE songs_new RENAME TO songs")
                // playlist_songs → 带外键终表
                db.execSQL(
                    "CREATE TABLE playlist_songs (" +
                        "playlistId INTEGER NOT NULL, songId INTEGER NOT NULL, " +
                        "addedAt INTEGER NOT NULL, PRIMARY KEY(playlistId, songId), " +
                        "FOREIGN KEY(playlistId) REFERENCES playlists(id) ON DELETE CASCADE, " +
                        "FOREIGN KEY(songId) REFERENCES songs(id) ON DELETE CASCADE)",
                )
                db.execSQL(
                    "INSERT INTO playlist_songs SELECT playlistId, songId, addedAt FROM playlist_songs_mid",
                )
                db.execSQL("DROP TABLE playlist_songs_mid")
                // 既有表增列
                db.execSQL("ALTER TABLE play_history ADD COLUMN durationPlayedMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE play_history ADD COLUMN source TEXT NOT NULL DEFAULT 'local'")
                db.execSQL("ALTER TABLE downloaded_songs ADD COLUMN sizeBytes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloaded_songs ADD COLUMN lastAccessed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloaded_songs ADD COLUMN expiresAt INTEGER")
                db.execSQL("ALTER TABLE downloaded_songs ADD COLUMN status TEXT NOT NULL DEFAULT 'done'")
                db.execSQL("ALTER TABLE downloaded_songs ADD COLUMN progress REAL NOT NULL DEFAULT 1.0")
                // 新表
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS search_history (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "keyword TEXT NOT NULL, searchedAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS preferences (" +
                        "key TEXT NOT NULL, value TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(key))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS upload_tasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "localPath TEXT NOT NULL, fileName TEXT NOT NULL, " +
                        "sizeBytes INTEGER NOT NULL, format TEXT NOT NULL, " +
                        "status TEXT NOT NULL, progress REAL NOT NULL, " +
                        "errorCode TEXT, createdAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS feedback (" +
                        "trackId INTEGER PRIMARY KEY NOT NULL, action TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS playback_state (" +
                        "id INTEGER PRIMARY KEY NOT NULL, status TEXT, " +
                        "currentTrackId INTEGER, positionMs INTEGER NOT NULL, queue TEXT)",
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yueting.db",
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}
