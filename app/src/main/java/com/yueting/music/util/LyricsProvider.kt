package com.yueting.music.util

import kotlin.random.Random

/** Demo synced lyrics generated deterministically per song. */
object LyricsProvider {

    private val corpus = listOf(
        "风把云吹得很慢", "光线落在旧琴键上", "我们把夜晚调成静音", "城市在窗外倒带",
        "你说.listen to the rain", "心跳是唯一的节拍器", "时间在副歌里停了一秒", "影子跟着旋律摇晃",
        "把烦恼折成纸飞机", "月亮 climbed over the hill", "晚风邮差了今天的思念", "海浪替我们数着拍子",
        "霓虹在雨里晕开", "星轨画出温柔的弧线", "此刻只需要安静地听", "下一个音符是回答",
    )

    fun lyricsFor(songId: Long, durationMs: Long): List<Pair<Long, String>> {
        if (durationMs <= 0) return emptyList()
        val rnd = Random(songId)
        val picked = corpus.shuffled(rnd).take(10)
        val gap = durationMs / (picked.size + 1)
        return picked.mapIndexed { i, line -> (gap * (i + 1)) to line }
    }
}
