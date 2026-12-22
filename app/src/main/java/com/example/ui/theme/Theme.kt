package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EmeraldLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = Color(0xFF0A4742),
    tertiary = DuesAmber,
    onTertiary = Color.White,
    tertiaryContainer = DuesContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = BackgroundOffWhite,
    onBackground = SlateTextPrimary,
    surface = SurfaceWhite,
    onSurface = SlateTextPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SlateTextSecondary,
    outline = BorderStrong,
    outlineVariant = BorderHairline,
    error = ExpenseRose,
    onError = Color.White,
    errorContainer = ExpenseContainer,
    onErrorContainer = Color(0xFF881337),
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = Color(0xFFFAFBFB),
    surfaceContainer = SurfaceMuted,
    surfaceContainerHigh = Color(0xFFE9EFEC),
    surfaceContainerHighest = Color(0xFFE1E8E4)
)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = EmeraldDeep,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = EmeraldContainer,
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = TealContainer,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = DuesContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF1D3028),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = ExpenseContainer,
    surfaceContainerLowest = Color(0xFF09100D),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF21352C),
    surfaceContainerHighest = Color(0xFF294136)
)

val HisabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HisabBondhuTheme(
    darkTheme: Boolean = false, // Default to crisp white & subtle off-white fintech aesthetic
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EmeraldDarkColorScheme else EmeraldLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HisabTypography,
        shapes = HisabShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    HisabBondhuTheme(darkTheme = false, content = content)
}
