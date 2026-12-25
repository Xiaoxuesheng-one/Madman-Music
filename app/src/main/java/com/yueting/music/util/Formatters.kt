package com.yueting.music.util

import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = TimeUnit.MILLISECONDS.toSeconds(ms)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.CHINA, "%02d:%02d", min, sec)
}
