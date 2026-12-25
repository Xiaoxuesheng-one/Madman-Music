package com.yueting.music.download

import android.content.Context

object QualityStore {
    val OPTIONS = listOf("标准", "较高", "极高", "无损")
    const val DEFAULT = "较高"

    fun get(context: Context): String = prefs(context).getString("quality", DEFAULT) ?: DEFAULT

    fun set(context: Context, quality: String) =
        prefs(context).edit().putString("quality", quality).apply()

    fun wifiOnly(context: Context): Boolean =
        prefs(context).getBoolean("wifi_only", true)

    fun setWifiOnly(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("wifi_only", value).apply()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("download_settings", Context.MODE_PRIVATE)
}
