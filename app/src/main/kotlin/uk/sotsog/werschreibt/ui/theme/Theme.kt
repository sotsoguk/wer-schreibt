package uk.sotsog.werschreibt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF81C784),
    onPrimary = Color(0xFF06330B),
    primaryContainer = Color(0xFF1B5E20),
    onPrimaryContainer = Color(0xFFD7F0D9),
    secondary = Color(0xFFFFD54F),
    onSecondary = Color(0xFF3B2800),
    secondaryContainer = Color(0xFF5C4000),
    onSecondaryContainer = Color(0xFFFFEAB6),
    tertiary = Color(0xFFBCAAA4),
    background = SurfaceWarmDark,
    surface = SurfaceWarmDark
)

private val LightColorScheme = lightColorScheme(
    primary = FeltGreen,
    onPrimary = Color.White,
    primaryContainer = FeltGreenContainer,
    onPrimaryContainer = OnFeltGreenContainer,
    secondary = OakGold,
    onSecondary = Color.White,
    secondaryContainer = OakGoldContainer,
    onSecondaryContainer = OnOakGoldContainer,
    tertiary = DeepWood,
    tertiaryContainer = DeepWoodContainer,
    background = SurfaceWarmLight,
    surface = SurfaceWarmLight
)

@Composable
fun WerSchreibtTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
