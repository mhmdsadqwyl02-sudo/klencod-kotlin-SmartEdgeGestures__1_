package com.smartedge.gestures.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val Accent = Color(0xFF2F7BFF)
val Gold = Color(0xFFE8B849)

private val DarkScheme = darkColorScheme(
    primary = Accent, secondary = Gold,
    background = Color(0xFF050A1A), surface = Color(0xFF0D1730), surfaceVariant = Color(0xFF16254A),
    onBackground = Color(0xFFF4F6FF), onSurface = Color(0xFFF4F6FF), onSurfaceVariant = Color(0xFF9AA7C7),
    outline = Color(0x40FFFFFF),
)
private val LightScheme = lightColorScheme(
    primary = Accent, secondary = Color(0xFFB8860B),
    background = Color(0xFFEEF2FB), surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFE3E8F5),
    onBackground = Color(0xFF0C1224), onSurface = Color(0xFF0C1224), onSurfaceVariant = Color(0xFF5B6685),
    outline = Color(0x1F141E46),
)

val LocalAr = staticCompositionLocalOf { false }

@Composable
fun tr(ar: String, en: String): String = if (LocalAr.current) ar else en

fun isDark(theme: String, system: Boolean) = when (theme) { "dark" -> true; "light" -> false; else -> system }

@Composable
fun SmartEdgeTheme(theme: String, ar: Boolean, content: @Composable () -> Unit) {
    val dark = isDark(theme, isSystemInDarkTheme())
    CompositionLocalProvider(
        LocalAr provides ar,
        LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
    }
}
