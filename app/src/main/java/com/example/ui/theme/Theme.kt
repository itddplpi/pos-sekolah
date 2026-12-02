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

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = Color(0xFF041D2A),
    primaryContainer = NavyPrimaryContainerDark,
    onPrimaryContainer = Color(0xFFD0E8F5),
    secondary = TealSecondaryDark,
    onSecondary = Color(0xFF032D29),
    secondaryContainer = TealSecondaryContainerDark,
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = AmberTertiaryDark,
    onTertiary = Color(0xFF3E1D00),
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = CanvasDark,
    onBackground = Color(0xFFE6EDF3),
    surface = SurfaceDark,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB0C2D0),
    outline = Color(0xFF3A4E5E)
)

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyPrimaryContainer,
    onPrimaryContainer = OnNavyPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = OnTealSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = OnAmberTertiaryContainer,
    background = CanvasLight,
    onBackground = Color(0xFF0F202D),
    surface = SurfaceWhite,
    onSurface = Color(0xFF0F202D),
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Color(0xFF475B6B),
    outline = OutlineLight
)

val PosShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PosSekolahTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PosShapes,
        content = content
    )
}
