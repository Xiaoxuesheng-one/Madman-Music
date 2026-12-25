package com.yueting.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** NetEase-cloud style brand red. */
val BrandRed = Color(0xFFEC413D)
val BrandRedDark = Color(0xFF9C1F1C)
val BrandContainer = Color(0xFFFDE7E6)
val PageBackground = Color(0xFFF7F7F7)

private val LightColors = lightColorScheme(
    primary = BrandRed,
    onPrimary = Color.White,
    primaryContainer = BrandContainer,
    onPrimaryContainer = BrandRedDark,
    // NetEase-like: neutral white containers & red selection tint
    secondaryContainer = BrandContainer,
    onSecondaryContainer = BrandRedDark,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    secondary = Color(0xFF777777),
    background = PageBackground,
    surface = Color.White,
    surfaceVariant = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFF757575),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8A80),
    onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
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
