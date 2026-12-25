package com.yueting.music.util

import com.yueting.music.data.Song
import kotlin.random.Random
import java.util.Calendar

/** Local heuristics for "personalized" recommendations (demo-grade, no server). */
object Recommendations {

    fun personalized(
        all: List<Song>,
        favorites: List<Song>,
        historyIds: Set<Long>,
        count: Int,
        seed: Long = System.nanoTime(),
        disliked: Set<Long> = emptySet(),
        searchBoost: Set<String> = emptySet(),
    ): List<Song> {
        if (all.isEmpty()) return emptyList()
        val genreWeight = favorites.groupingBy { it.genre }.eachCount()
        val artistWeight = favorites.groupingBy { it.artist }.eachCount()
        return all.map { song ->
            if (disliked.contains(song.id)) return@map null
            var score = 1f +
                (genreWeight[song.genre] ?: 0) * 2f +
                (artistWeight[song.artist] ?: 0) * 1.5f
            if (historyIds.contains(song.id)) score *= 0.25f
            // 搜索信号回灌：近期搜索词命中的曲目加权，形成发现闭环
            if (searchBoost.isNotEmpty() &&
                searchBoost.any { kw ->
                    kw.isNotEmpty() &&
                        (song.title.contains(kw, true) || song.artist.contains(kw, true) ||
                            song.album.contains(kw, true) || song.genre.contains(kw, true))
                }
            ) {
                score += 1.5f
            }
            song to score
        }
            .filterNotNull()
            .shuffled(Random(seed))
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
    }

    /** Deterministic-per-day shuffle so "每日推荐" is stable within a day. */
    fun dailyPicks(all: List<Song>, count: Int): List<Song> {
        if (all.isEmpty()) return emptyList()
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return all.shuffled(Random(year * 376L + dayOfYear)).take(count)
    }
}
