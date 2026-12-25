package com.yueting.music.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.yueting.music.data.Song
import java.util.Collections

/** Decodes and caches song cover bitmaps (for notification artwork). */
object CoverCache {
    private val cache: MutableMap<Long, Bitmap> = Collections.synchronizedMap(mutableMapOf())

    fun get(context: Context, song: Song, size: Int = 512): Bitmap? {
        cache[song.id]?.let { return it }
        val resId = context.resources.getIdentifier(song.coverRes, "drawable", context.packageName)
        if (resId == 0) return null
        val drawable: Drawable = context.resources.getDrawable(resId, null) ?: return null
        val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            Bitmap.createScaledBitmap(drawable.bitmap, size, size, true)
        } else {
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { b ->
                val canvas = Canvas(b)
                drawable.setBounds(0, 0, size, size)
                drawable.draw(canvas)
            }
        }
        cache[song.id] = bitmap
        return bitmap
    }
}
