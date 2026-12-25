package com.yueting.music.download

import android.content.Context
import com.yueting.music.data.MusicRepository
import com.yueting.music.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** App-wide download queue with observable progress (demo downloads copy local assets). */
object DownloadQueue {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Long, Job>()

    private val _active = MutableStateFlow<Set<Long>>(emptySet())
    val active: StateFlow<Set<Long>> = _active

    private val _progress = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val progress: StateFlow<Map<Long, Float>> = _progress

    fun start(context: Context, song: Song) {
        if (jobs.containsKey(song.id)) return
        val quality = QualityStore.get(context)
        val job = scope.launch {
            _active.value = _active.value + song.id
            val repo = MusicRepository.getInstance(context)
            repo.downloadSong(song, quality) { p ->
                _progress.value = _progress.value + (song.id to p)
            }
            _active.value = _active.value - song.id
            _progress.value = _progress.value - song.id
            jobs.remove(song.id)
        }
        jobs[song.id] = job
    }

    fun cancel(songId: Long) {
        jobs[songId]?.cancel()
        jobs.remove(songId)
        _active.value = _active.value - songId
        _progress.value = _progress.value - songId
    }

    fun isActive(songId: Long): Boolean = jobs.containsKey(songId)
}
