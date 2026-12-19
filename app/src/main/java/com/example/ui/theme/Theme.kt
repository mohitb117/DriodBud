package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BuddyDarkColorScheme = darkColorScheme(
    primary = BuddyMint,
    onPrimary = Color(0xFF042218),
    primaryContainer = BuddyMintContainer,
    onPrimaryContainer = BuddyMint,
    secondary = BuddyCyan,
    onSecondary = Color(0xFF052226),
    secondaryContainer = BuddyCyanContainer,
    onSecondaryContainer = BuddyCyan,
    tertiary = BuddyCoral,
    onTertiary = Color(0xFF330617),
    tertiaryContainer = BuddyCoralContainer,
    onTertiaryContainer = BuddyCoral,
    background = ObsidianBase,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B344A),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = BuddyError,
    onError = Color(0xFF30080B),
    errorContainer = BuddyErrorContainer,
    onErrorContainer = BuddyError
)

val BuddyShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AndroidBuddyTheme(
    accentColor: Color = BuddyMint,
    accentContainer: Color = BuddyMintContainer,
    content: @Composable () -> Unit
) {
    val dynamicScheme = BuddyDarkColorScheme.copy(
        primary = accentColor,
        primaryContainer = accentContainer,
        onPrimaryContainer = accentColor
    )
    MaterialTheme(
        colorScheme = dynamicScheme,
        typography = AppTypography,
        shapes = BuddyShapes,
        content = content
    )
}
