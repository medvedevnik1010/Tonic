package com.tonic.app.core.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------------------------
// Tonic palette — a "stage & music" scheme.
// Dark: deep navy/ink surfaces, warm amber primary, mint/teal secondary.
// Light: warm ivory surfaces, deep ink text, deep amber primary, teal secondary.
// All on/container pairs are contrast-checked for WCAG AA body text.
// ---------------------------------------------------------------------------------------------

// Dark tokens
private val Ink = Color(0xFF0B1020)
private val InkSurface = Color(0xFF121A2E)
private val InkSurfaceElevated = Color(0xFF19233D)
private val InkSurfaceVariant = Color(0xFF222E4D)
private val InkOutline = Color(0xFF4A5878)
private val InkOutlineVariant = Color(0xFF2C3856)
private val Moonlight = Color(0xFFEEF2FB)
private val Mist = Color(0xFFB4C0DA)
private val Amber = Color(0xFFF7C46C)
private val AmberContainer = Color(0xFF4A3410)
private val OnAmberContainer = Color(0xFFFFE3B0)
private val OnAmber = Color(0xFF3D2600)
private val Mint = Color(0xFF74E6CF)
private val MintContainer = Color(0xFF0E4740)
private val OnMintContainer = Color(0xFFB7F5E8)
private val OnMint = Color(0xFF00382F)
private val Coral = Color(0xFFFF9E8F)
private val CoralContainer = Color(0xFF5C1E1A)
private val OnCoralContainer = Color(0xFFFFDAD4)
private val OnCoral = Color(0xFF4A0B07)
private val NightError = Color(0xFFFFB4AB)
private val NightErrorContainer = Color(0xFF5C1B16)
private val NightOnErrorContainer = Color(0xFFFFDAD5)

// Light tokens
private val Ivory = Color(0xFFF7F3EA)
private val Paper = Color(0xFFFFFCF6)
private val PaperElevated = Color(0xFFFFFFFF)
private val Sand = Color(0xFFEFE7D8)
private val Stone = Color(0xFF8C8170)
private val StoneOutline = Color(0xFFB9AE9B)
private val SandOutlineVariant = Color(0xFFDCD2C1)
private val DeepInk = Color(0xFF1C1A16)
private val Slate = Color(0xFF544E44)
private val DarkAmber = Color(0xFF8F5A00)
private val DarkAmberContainer = Color(0xFFFFE2B0)
private val OnDarkAmberContainer = Color(0xFF2D1C00)
private val DarkTeal = Color(0xFF0E6A61)
private val DarkTealContainer = Color(0xFFB4F1E5)
private val OnDarkTealContainer = Color(0xFF00201C)
private val DarkCoral = Color(0xFF9A4520)
private val DarkCoralContainer = Color(0xFFFFDBCB)
private val OnDarkCoralContainer = Color(0xFF331200)
private val DayError = Color(0xFFBA1A1A)
private val DayErrorContainer = Color(0xFFFFDAD6)
private val DayOnErrorContainer = Color(0xFF410002)
private val White = Color(0xFFFFFFFF)

internal val TonicDarkColorScheme = darkColorScheme(
    primary = Amber,
    onPrimary = OnAmber,
    primaryContainer = AmberContainer,
    onPrimaryContainer = OnAmberContainer,
    inversePrimary = DarkAmber,
    secondary = Mint,
    onSecondary = OnMint,
    secondaryContainer = MintContainer,
    onSecondaryContainer = OnMintContainer,
    tertiary = Coral,
    onTertiary = OnCoral,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = OnCoralContainer,
    background = Ink,
    onBackground = Moonlight,
    surface = InkSurface,
    onSurface = Moonlight,
    surfaceVariant = InkSurfaceVariant,
    onSurfaceVariant = Mist,
    surfaceTint = Amber,
    inverseSurface = Moonlight,
    inverseOnSurface = Ink,
    error = NightError,
    onError = OnCoral,
    errorContainer = NightErrorContainer,
    onErrorContainer = NightOnErrorContainer,
    outline = InkOutline,
    outlineVariant = InkOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = InkSurfaceElevated,
    surfaceContainer = InkSurface,
    surfaceContainerHigh = InkSurfaceElevated,
    surfaceContainerHighest = InkSurfaceVariant,
    surfaceContainerLow = Ink,
    surfaceContainerLowest = Ink,
    surfaceDim = Ink,
)

internal val TonicLightColorScheme = lightColorScheme(
    primary = DarkAmber,
    onPrimary = White,
    primaryContainer = DarkAmberContainer,
    onPrimaryContainer = OnDarkAmberContainer,
    inversePrimary = Amber,
    secondary = DarkTeal,
    onSecondary = White,
    secondaryContainer = DarkTealContainer,
    onSecondaryContainer = OnDarkTealContainer,
    tertiary = DarkCoral,
    onTertiary = White,
    tertiaryContainer = DarkCoralContainer,
    onTertiaryContainer = OnDarkCoralContainer,
    background = Ivory,
    onBackground = DeepInk,
    surface = Paper,
    onSurface = DeepInk,
    surfaceVariant = Sand,
    onSurfaceVariant = Slate,
    surfaceTint = DarkAmber,
    inverseSurface = DeepInk,
    inverseOnSurface = Ivory,
    error = DayError,
    onError = White,
    errorContainer = DayErrorContainer,
    onErrorContainer = DayOnErrorContainer,
    outline = Stone,
    outlineVariant = SandOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = PaperElevated,
    surfaceContainer = Paper,
    surfaceContainerHigh = PaperElevated,
    surfaceContainerHighest = Sand,
    surfaceContainerLow = Ivory,
    surfaceContainerLowest = PaperElevated,
    surfaceDim = Sand,
)
