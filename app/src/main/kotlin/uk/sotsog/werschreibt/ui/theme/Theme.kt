package uk.sotsog.werschreibt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import uk.sotsog.werschreibt.domain.AccentTheme
import uk.sotsog.werschreibt.domain.ThemeMode

val LocalAppDarkTheme = compositionLocalOf { false }

fun AccentTheme.previewColor(): Color = when (this) {
    AccentTheme.SALBEI -> Color(0xFF526E50)
    AccentTheme.WALDGRUEN -> Color(0xFF265D3B)
    AccentTheme.BAYERNBLAU -> Color(0xFF1E5B8F)
    AccentTheme.HERZROT -> Color(0xFF8C2D39)
    AccentTheme.SCHIEFER -> Color(0xFF455A64)
}

private fun lightSchemeFor(accent: AccentTheme): ColorScheme = when (accent) {
    AccentTheme.SALBEI -> lightColorScheme(
        primary = Color(0xFF4B6649),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCEAD9),
        onPrimaryContainer = Color(0xFF132612),
        secondary = Color(0xFF5E6F5C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE6ECE4),
        onSecondaryContainer = Color(0xFF1C271B),
        tertiary = Color(0xFF6B6559),
        tertiaryContainer = Color(0xFFEDE8DF),
        background = Color(0xFFF8F9F6),
        surface = Color(0xFFF8F9F6)
    )
    AccentTheme.WALDGRUEN -> lightColorScheme(
        primary = Color(0xFF265D3B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1EAD9),
        onPrimaryContainer = Color(0xFF0A2916),
        secondary = Color(0xFF5A6B5C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE1EAE2),
        onSecondaryContainer = Color(0xFF18241A),
        tertiary = Color(0xFF6D5847),
        tertiaryContainer = Color(0xFFF0E4DA),
        background = Color(0xFFF7F9F7),
        surface = Color(0xFFF7F9F7)
    )
    AccentTheme.BAYERNBLAU -> lightColorScheme(
        primary = Color(0xFF1E5B8F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD3E6F8),
        onPrimaryContainer = Color(0xFF09243D),
        secondary = Color(0xFF4F667A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E9F1),
        onSecondaryContainer = Color(0xFF162430),
        tertiary = Color(0xFF5A5D7A),
        tertiaryContainer = Color(0xFFE6E7F4),
        background = Color(0xFFF7F9FB),
        surface = Color(0xFFF7F9FB)
    )
    AccentTheme.HERZROT -> lightColorScheme(
        primary = Color(0xFF8C2D39),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF7DADF),
        onPrimaryContainer = Color(0xFF3A0B12),
        secondary = Color(0xFF77565A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF2E2E4),
        onSecondaryContainer = Color(0xFF2B171A),
        tertiary = Color(0xFF705D4B),
        tertiaryContainer = Color(0xFFF2E6DA),
        background = Color(0xFFFAF8F8),
        surface = Color(0xFFFAF8F8)
    )
    AccentTheme.SCHIEFER -> lightColorScheme(
        primary = Color(0xFF455A64),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCE5EA),
        onPrimaryContainer = Color(0xFF142026),
        secondary = Color(0xFF5D6B73),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE5EBEE),
        onSecondaryContainer = Color(0xFF1D262B),
        tertiary = Color(0xFF646170),
        tertiaryContainer = Color(0xFFEAE8F0),
        background = Color(0xFFF8F9FA),
        surface = Color(0xFFF8F9FA)
    )
}

private fun darkSchemeFor(accent: AccentTheme): ColorScheme = when (accent) {
    AccentTheme.SALBEI -> darkColorScheme(
        primary = Color(0xFFA7C7A3),
        onPrimary = Color(0xFF162D15),
        primaryContainer = Color(0xFF344C33),
        onPrimaryContainer = Color(0xFFDCEAD9),
        secondary = Color(0xFFB8C7B5),
        onSecondary = Color(0xFF233022),
        secondaryContainer = Color(0xFF3B4739),
        onSecondaryContainer = Color(0xFFE2ECE0),
        background = Color(0xFF121512),
        surface = Color(0xFF121512)
    )
    AccentTheme.WALDGRUEN -> darkColorScheme(
        primary = Color(0xFF8FD0A4),
        onPrimary = Color(0xFF0A301A),
        primaryContainer = Color(0xFF1D472D),
        onPrimaryContainer = Color(0xFFD1EAD9),
        secondary = Color(0xFFB3C7B6),
        onSecondary = Color(0xFF1F2E21),
        secondaryContainer = Color(0xFF364538),
        onSecondaryContainer = Color(0xFFDFEAE0),
        background = Color(0xFF111512),
        surface = Color(0xFF111512)
    )
    AccentTheme.BAYERNBLAU -> darkColorScheme(
        primary = Color(0xFF9AC8F2),
        onPrimary = Color(0xFF0A2B47),
        primaryContainer = Color(0xFF1B456B),
        onPrimaryContainer = Color(0xFFD3E6F8),
        secondary = Color(0xFFB5C7D9),
        onSecondary = Color(0xFF1E2D3B),
        secondaryContainer = Color(0xFF344452),
        onSecondaryContainer = Color(0xFFE0E9F1),
        background = Color(0xFF111417),
        surface = Color(0xFF111417)
    )
    AccentTheme.HERZROT -> darkColorScheme(
        primary = Color(0xFFEBAAB2),
        onPrimary = Color(0xFF47121A),
        primaryContainer = Color(0xFF6B222C),
        onPrimaryContainer = Color(0xFFF7DADF),
        secondary = Color(0xFFD9B8BC),
        onSecondary = Color(0xFF382023),
        secondaryContainer = Color(0xFF52373B),
        onSecondaryContainer = Color(0xFFF2E2E4),
        background = Color(0xFF161213),
        surface = Color(0xFF161213)
    )
    AccentTheme.SCHIEFER -> darkColorScheme(
        primary = Color(0xFFAEC4CF),
        onPrimary = Color(0xFF1A282F),
        primaryContainer = Color(0xFF33454E),
        onPrimaryContainer = Color(0xFFDCE5EA),
        secondary = Color(0xFFBCC7CD),
        onSecondary = Color(0xFF253036),
        secondaryContainer = Color(0xFF3B464C),
        onSecondaryContainer = Color(0xFFE5EBEE),
        background = Color(0xFF121416),
        surface = Color(0xFF121416)
    )
}

@Composable
fun WerSchreibtTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentTheme: AccentTheme = AccentTheme.SALBEI,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) darkSchemeFor(accentTheme) else lightSchemeFor(accentTheme)

    CompositionLocalProvider(LocalAppDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
