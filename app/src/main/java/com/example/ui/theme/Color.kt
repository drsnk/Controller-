package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Default AMOLED Black ("Ambled Black") Tactile Hardware Chassis Palette
val AmoledBlack = Color(0xFF000000)
val AmoledChassis = Color(0xFF07090D)
val AmoledCard = Color(0xFF0D1017)
val AmoledElevated = Color(0xFF151A24)
val AmoledWell = Color(0xFF040507)
val AmoledDeepWell = Color(0xFF020203)
val AmoledShadowLight = Color(0xFF232B3A)
val AmoledShadowDark = Color(0xFF000000)
val AmoledBorderSubtle = Color(0xFF1E2636)

// Optional Light Ceramic Palette (if user toggles off AMOLED Black)
val CeramicSurface = Color(0xFFEEF1F6)
val CeramicCard = Color(0xFFF3F5F9)
val CeramicWell = Color(0xFFE1E6F0)
val CeramicDeepWell = Color(0xFFD7DFEC)
val ShadowLight = Color(0xFFFFFFFF)
val ShadowDark = Color(0xFFC4CEDC)
val BorderSubtle = Color(0xFFD8E0EC)

// Primary Text & Ink on AMOLED Black (Default)
val InkPrimary = Color(0xFFF3F6FC)
val InkSecondary = Color(0xFF9BA7BD)
val InkMuted = Color(0xFF5D687D)

// Hardware Accent Colorways (including Console Signature Accents)
val CoralAccent = Color(0xFFFF4D4D)
val CoralAccentDark = Color(0xFFD93232)
val CoralGlow = Color(0xFFFF7A6B)

val CobaltAccent = Color(0xFF2962FF)
val CobaltAccentDark = Color(0xFF1545CC)
val CobaltGlow = Color(0xFF6E96FF)

val AmberAccent = Color(0xFFFF9A2E)
val AmberAccentDark = Color(0xFFE37B10)
val AmberGlow = Color(0xFFFFB969)

val XboxEmeraldAccent = Color(0xFF22C55E)
val XboxEmeraldDark = Color(0xFF15803D)
val XboxEmeraldGlow = Color(0xFF4ADE80)

val SteamCyanAccent = Color(0xFF00B4D8)
val SteamCyanDark = Color(0xFF0077B6)
val SteamCyanGlow = Color(0xFF48CAE4)

// Status LEDs
val LedOnlineGreen = Color(0xFF18E08F)
val LedWarningAmber = Color(0xFFF59E0B)

enum class HardwareAccentTheme(
    val displayName: String,
    val primary: Color,
    val primaryDark: Color,
    val glow: Color,
    val softTint: Color
) {
    CORAL_RED(
        displayName = "Coral Anodized",
        primary = CoralAccent,
        primaryDark = CoralAccentDark,
        glow = CoralGlow,
        softTint = Color(0xFF2E1215)
    ),
    XBOX_NEXUS(
        displayName = "Xbox Nexus Green",
        primary = XboxEmeraldAccent,
        primaryDark = XboxEmeraldDark,
        glow = XboxEmeraldGlow,
        softTint = Color(0xFF0E2918)
    ),
    STEAM_DECK_CYAN(
        displayName = "Steam Deck Cyan",
        primary = SteamCyanAccent,
        primaryDark = SteamCyanDark,
        glow = SteamCyanGlow,
        softTint = Color(0xFF0B2530)
    ),
    COBALT_BLUE(
        displayName = "PS5 DualSense Blue",
        primary = CobaltAccent,
        primaryDark = CobaltAccentDark,
        glow = CobaltGlow,
        softTint = Color(0xFF101D3B)
    ),
    AMBER_PULSE(
        displayName = "Amber Tactile",
        primary = AmberAccent,
        primaryDark = AmberAccentDark,
        glow = AmberGlow,
        softTint = Color(0xFF2E1E0C)
    )
}
