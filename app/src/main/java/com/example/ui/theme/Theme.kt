package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalHardwareAccent = staticCompositionLocalOf { HardwareAccentTheme.CORAL_RED }
val LocalAmoledBlackMode = staticCompositionLocalOf { true }

@Composable
fun TactilePadTheme(
    accentTheme: HardwareAccentTheme = HardwareAccentTheme.CORAL_RED,
    amoledBlackMode: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (amoledBlackMode) {
        darkColorScheme(
            primary = accentTheme.primary,
            onPrimary = Color.White,
            primaryContainer = accentTheme.softTint,
            onPrimaryContainer = accentTheme.glow,
            secondary = accentTheme.primaryDark,
            onSecondary = Color.White,
            secondaryContainer = AmoledCard,
            onSecondaryContainer = InkPrimary,
            background = AmoledBlack,
            onBackground = InkPrimary,
            surface = AmoledCard,
            onSurface = InkPrimary,
            surfaceVariant = AmoledElevated,
            onSurfaceVariant = InkSecondary,
            outline = AmoledBorderSubtle
        )
    } else {
        lightColorScheme(
            primary = accentTheme.primary,
            onPrimary = ShadowLight,
            primaryContainer = accentTheme.softTint,
            onPrimaryContainer = accentTheme.primaryDark,
            secondary = accentTheme.primaryDark,
            onSecondary = ShadowLight,
            secondaryContainer = CeramicWell,
            onSecondaryContainer = Color(0xFF2B3240),
            background = CeramicSurface,
            onBackground = Color(0xFF2B3240),
            surface = CeramicCard,
            onSurface = Color(0xFF2B3240),
            surfaceVariant = CeramicWell,
            onSurfaceVariant = Color(0xFF636E82),
            outline = BorderSubtle
        )
    }

    CompositionLocalProvider(
        LocalHardwareAccent provides accentTheme,
        LocalAmoledBlackMode provides amoledBlackMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
