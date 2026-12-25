package com.yueting.music.ui.downloads

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import com.yueting.music.data.UploadTaskRow
import com.yueting.music.download.DownloadQueue
import com.yueting.music.download.QualityStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class DownloadsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MusicRepository.getInstance(app)

    data class DownloadsUiState(
        val loading: Boolean = true,
        val downloaded: List<Song> = emptyList(),
        val activeIds: Set<Long> = emptySet(),
        val progress: Map<Long, Float> = emptyMap(),
        val activeSongs: List<Song> = emptyList(),
        val quality: String = QualityStore.DEFAULT,
        val wifiOnly: Boolean = true,
    )

    val allSongs: StateFlow<List<Song>> = repo.allSongs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<DownloadsUiState> = combine(
        repo.downloadedSongs,
        allSongs,
        DownloadQueue.active,
        DownloadQueue.progress,
    ) { downloadedRows, songs, active, progress ->
        val byId = songs.associateBy { it.id }
        DownloadsUiState(
            loading = false,
            downloaded = downloadedRows.mapNotNull { byId[it.songId] },
            activeIds = active,
            progress = progress,
            activeSongs = active.mapNotNull { byId[it] },
            quality = QualityStore.get(getApplication()),
            wifiOnly = QualityStore.wifiOnly(getApplication()),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DownloadsUiState())

    fun setQuality(quality: String) {
        QualityStore.set(getApplication(), quality)
    }

    fun setWifiOnly(value: Boolean) {
        QualityStore.setWifiOnly(getApplication(), value)
    }

    fun cancelDownload(songId: Long) = DownloadQueue.cancel(songId)

    fun deleteDownload(songId: Long) {
        viewModelScope.launch { repo.deleteDownload(songId) }
    }

    // ---------- 上传（M5） ----------
    val uploadTasks: StateFlow<List<UploadTaskRow>> = repo.uploadTasks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val uploadJobs = ConcurrentHashMap<Long, Job>()

    /** 校验并启动上传任务：白名单格式 + 200MB 上限 + 复制进度 + 取消/重试。 */
    fun startUpload(context: Context, uri: Uri) {
        viewModelScope.launch {
            val resolver = context.contentResolver
            var displayName = "unknown"
            var size = 0L
            resolver.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) displayName = c.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                }
            }
            val ext = displayName.substringAfterLast('.', "").lowercase()
            if (ext !in MusicRepository.UPLOAD_FORMATS) {
                toastShort(context, "不支持的格式：$ext（仅 mp3/m4a/flac/wav）")
                return@launch
            }
            if (size <= 0) size = 1024 * 1024
            if (size > MusicRepository.UPLOAD_MAX_BYTES) {
                toastShort(context, "文件超过 200MB 上限")
                return@launch
            }
            val uploadsDir = File(context.filesDir, "uploads").apply { mkdirs() }
            val target = File(uploadsDir, "upload_${System.currentTimeMillis()}.$ext")
            val taskId = repo.createUploadTask(target.absolutePath, displayName, size, ext)
            runUpload(context, uri, target, taskId, size)
        }
    }

    private fun runUpload(context: Context, uri: Uri, target: File, taskId: Long, size: Long) {
        uploadJobs[taskId]?.cancel()
        val job = viewModelScope.launch(Dispatchers.IO) {
            var progress = 0f
            try {
                val resolver = context.contentResolver
                val total = maxOf(1L, size)
                target.outputStream().use { out ->
                    resolver.openInputStream(uri)?.use { input ->
                        val buf = ByteArray(64 * 1024)
                        var written = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            written += n
                            val p = (written.toFloat() / total).coerceIn(0f, 1f)
                            if (p - progress >= 0.05f || p == 1f) {
                                progress = p
                                val tasks = repo.uploadTasks.first { true }
                                val row = tasks.firstOrNull { it.id == taskId }
                                if (row != null) {
                                    repo.updateUploadTask(row.copy(progress = p, status = "uploading"))
                                }
                            }
                            delay(20)
                        }
                    } ?: throw IllegalStateException("无法读取文件")
                }
                repo.registerUploadedSong(target.absolutePath, target.name, target.extension)
                val tasks = repo.uploadTasks.first { true }
                val row = tasks.firstOrNull { it.id == taskId }
                if (row != null) {
                    repo.updateUploadTask(row.copy(progress = 1f, status = "done"))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                runCatching { target.delete() }
                throw e
            } catch (e: Exception) {
                val tasks = repo.uploadTasks.first { true }
                val row = tasks.firstOrNull { it.id == taskId }
                if (row != null) {
                    repo.updateUploadTask(
                        row.copy(status = "failed", errorCode = "E_NETWORK"),
                    )
                }
            } finally {
                uploadJobs.remove(taskId)
            }
        }
        uploadJobs[taskId] = job
    }

    fun cancelUpload(taskId: Long) {
        uploadJobs[taskId]?.cancel()
        viewModelScope.launch {
            val row = repo.uploadTasks.first { true }.firstOrNull { it.id == taskId }
            if (row != null && row.status != "done") repo.deleteUploadTask(taskId)
        }
    }

    /** 失败任务重试：清除失败记录，引导重新选择文件（系统 URI 不可长期持有）。 */
    fun retryUpload(taskId: Long) {
        viewModelScope.launch { repo.deleteUploadTask(taskId) }
        toastShort(getApplication(), "请重新选择文件以上传")
    }

    fun deleteUpload(taskId: Long) {
        uploadJobs[taskId]?.cancel()
        viewModelScope.launch { repo.deleteUploadTask(taskId) }
    }

    private fun toastShort(context: Context, msg: String) {
        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
    }
}
