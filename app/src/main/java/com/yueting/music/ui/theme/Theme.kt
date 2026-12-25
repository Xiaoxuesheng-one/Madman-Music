package com.yueting.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 「悦听音乐」独立品牌视觉语言：
 * 极光青（Aurora Teal）为主色、琥珀（Amber）为点缀色，
 * 配合波形母题与青黑播放页，区别于市面红色系音乐产品。
 */
val BrandTeal = Color(0xFF00A896)
val BrandTealDeep = Color(0xFF00695C)
val BrandTealContainer = Color(0xFFD7F2EE)
val BrandAmber = Color(0xFFFFB703)
val BrandAmberContainer = Color(0xFFFFF3D6)
val PageBackground = Color(0xFFF4FAF9)

private val LightColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = BrandTealContainer,
    onPrimaryContainer = BrandTealDeep,
    secondary = Color(0xFF4A6360),
    secondaryContainer = BrandAmberContainer,
    onSecondaryContainer = Color(0xFF5B4300),
    background = PageBackground,
    surface = Color.White,
    surfaceVariant = Color(0xFFE9F1EF),
    onSurfaceVariant = Color(0xFF5F6362),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD8C7),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005147),
    onPrimaryContainer = Color(0xFFB2F0E8),
    secondary = Color(0xFFB1CCC7),
    secondaryContainer = Color(0xFF4A3B00),
    onSecondaryContainer = Color(0xFFFFE9B0),
    background = Color(0xFF0E1615),
    surface = Color(0xFF121B1A),
    surfaceVariant = Color(0xFF3F4947),
    onSurfaceVariant = Color(0xFFBFCBC8),
    error = Color(0xFFF2B8B5),
)

@Composable
fun YueTingTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = darkTheme ?: systemDark
    val colorScheme = if (useDark) DarkColors else LightColors
    MaterialTheme(colorScheme = colorScheme, content = content)
}
