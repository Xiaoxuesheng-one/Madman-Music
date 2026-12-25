package com.yueting.music.data

/** Demo catalog: 20 songs across 8 bundled sample tracks. */
object SeedData {

    private data class Track(val file: String, val seconds: Int)

    private val tracks = listOf(
        Track("music/track01.wav", 14), Track("music/track02.wav", 12),
        Track("music/track03.wav", 16), Track("music/track04.wav", 11),
        Track("music/track05.wav", 13), Track("music/track06.wav", 15),
        Track("music/track07.wav", 12), Track("music/track08.wav", 17),
    )

    private data class SeedSong(
        val title: String, val artist: String, val album: String, val genre: String,
    )

    private val seeds = listOf(
        SeedSong("晨光序曲", "林小满", "晨间集", "纯音乐"),
        SeedSong("城市漫游", "林小满", "晨间集", "流行"),
        SeedSong("海盐汽水", "陈屿", "气泡夏天", "流行"),
        SeedSong("晚风信笺", "陈屿", "气泡夏天", "民谣"),
        SeedSong("星轨漫游", "NovaBand", "星际信号", "电子"),
        SeedSong("霓虹脉冲", "NovaBand", "星际信号", "电子"),
        SeedSong("山野来信", "苏叶", "山谷回声", "民谣"),
        SeedSong("雨后青苔", "苏叶", "山谷回声", "民谣"),
        SeedSong("午夜放映厅", "赵拾光", "胶片时代", "爵士"),
        SeedSong("蓝调地铁", "赵拾光", "胶片时代", "爵士"),
        SeedSong("云端漫步", "林小满", "晨间集", "纯音乐"),
        SeedSong("纸飞机", "陈屿", "气泡夏天", "流行"),
        SeedSong("逆光飞行", "白昼合唱团", "白昼时刻", "摇滚"),
        SeedSong("荒原之火", "白昼合唱团", "白昼时刻", "摇滚"),
        SeedSong("月光邮差", "苏叶", "山谷回声", "民谣"),
        SeedSong("电子羊之梦", "NovaBand", "星际信号", "电子"),
        SeedSong("琥珀色的下午", "赵拾光", "胶片时代", "爵士"),
        SeedSong("春风十里", "顾南衣", "南山南", "古风"),
        SeedSong("长安雨", "顾南衣", "南山南", "古风"),
        SeedSong("静谧森林", "林小满", "晨间集", "纯音乐"),
    )

    fun songs(): List<Song> = seeds.mapIndexed { i, s ->
        val track = tracks[i % tracks.size]
        Song(
            title = s.title,
            artist = s.artist,
            album = s.album,
            genre = s.genre,
            durationMs = track.seconds * 1000L,
            assetPath = track.file,
            coverRes = "cover%02d".format(i + 1),
        )
    }

    /** Seed playlist song indexes (0-based) */
    fun seedPlaylists(): List<Pair<Playlist, List<Int>>> = listOf(
        Playlist(name = "通勤路上", description = "路上听的轻快节奏", coverRes = "cover02")
            to listOf(1, 9, 11, 17),
        Playlist(name = "深度专注", description = "无人声纯音乐，进入心流", coverRes = "cover11")
            to listOf(0, 10, 19, 6, 14),
        Playlist(name = "周末放松", description = "周五晚上，把自己交给音乐", coverRes = "cover03")
            to listOf(2, 3, 8, 16, 12),
        // 系统榜单歌单（首页「榜单」区展示，不出现在音乐库我的歌单中）
        Playlist(
            name = "新歌榜",
            description = "本周最新上架作品",
            coverRes = "cover05",
            isSystem = true,
        ) to listOf(4, 5, 15, 16),
        Playlist(
            name = "飙升榜",
            description = "热度上升最快的作品",
            coverRes = "cover13",
            isSystem = true,
        ) to listOf(12, 13, 1, 9),
        Playlist(
            name = "民谣榜",
            description = "本周民谣热度精选",
            coverRes = "cover07",
            isSystem = true,
        ) to listOf(6, 7, 14, 17),
    )
}
