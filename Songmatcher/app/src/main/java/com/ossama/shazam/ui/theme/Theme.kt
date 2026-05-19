package com.ossama.shazam.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * ═══════════════════════════════════════════════════════════════════
 * ShazamTheme — Material 3 Dark Color Scheme
 * ═══════════════════════════════════════════════════════════════════
 *
 * Forces a dark-only theme to match the Shazam aesthetic. The app is
 * designed around dark backgrounds with electric blue accents, so we
 * intentionally skip light theme support.
 */

private val ShazamDarkColorScheme = darkColorScheme(
    primary = ShazamBlue,
    onPrimary = OnDarkPrimary,
    primaryContainer = ShazamBlueDark,
    secondary = ShazamCyan,
    onSecondary = OnDarkPrimary,
    secondaryContainer = ShazamCyanDark,
    background = DarkBackground,
    onBackground = OnDarkPrimary,
    surface = DarkSurface,
    onSurface = OnDarkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OnDarkSecondary,
    error = ErrorRed,
    onError = OnDarkPrimary,
)

private val HighContrastDarkColorScheme = darkColorScheme(
    primary = Color(0xFF00FFFF),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF00B3B3),
    secondary = Color(0xFFFFFF00),
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF222222),
    onSurfaceVariant = Color.White,
    error = Color(0xFFFF0000),
    onError = Color.White,
)

@Composable
fun ShazamTheme(
    forceHighContrast: Boolean = false,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isHighContrast = forceHighContrast || Settings.Secure.getInt(
        context.contentResolver,
        "high_text_contrast_enabled",
        0
    ) == 1

    val colorScheme = when {
        isHighContrast -> HighContrastDarkColorScheme
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicDarkColorScheme(context)
        else -> ShazamDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
