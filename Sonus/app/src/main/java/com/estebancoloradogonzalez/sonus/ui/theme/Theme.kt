package com.estebancoloradogonzalez.sonus.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Sonus wears the red of its launcher icon in every theme: the primary role is the Roman red of the
 * logo, the gold keystone is the tertiary role. The palette is fixed on purpose and never follows the
 * wallpaper, so the app keeps its identity on every device.
 */
private val DarkColorScheme =
    darkColorScheme(
        primary = RomanRed80,
        onPrimary = RomanRed20,
        primaryContainer = RomanRed30,
        onPrimaryContainer = RomanRed90,
        secondary = RomanRed40,
        onSecondary = Ivory,
        secondaryContainer = RomanRed30,
        onSecondaryContainer = Ivory,
        tertiary = KeystoneGold80,
        onTertiary = RomanRed10,
        tertiaryContainer = RomanRed30,
        onTertiaryContainer = KeystoneGold80,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = SurfaceDark,
        onBackground = OnSurfaceDark,
        surface = SurfaceDark,
        onSurface = OnSurfaceDark,
        surfaceVariant = RomanRed20,
        onSurfaceVariant = Ivory,
        outline = Color(0xFF9C8B86),
    )

private val LightColorScheme =
    lightColorScheme(
        primary = RomanRed40,
        onPrimary = Ivory,
        primaryContainer = Color(0xFFFFDAD8),
        onPrimaryContainer = RomanRed10,
        secondary = RomanRed30,
        onSecondary = Ivory,
        secondaryContainer = Color(0xFFFFDAD8),
        onSecondaryContainer = RomanRed10,
        tertiary = KeystoneGold40,
        onTertiary = RomanRed10,
        tertiaryContainer = Color(0xFFFFEFCF),
        onTertiaryContainer = RomanRed10,
        error = Color(0xFFBA1A1A),
        onError = Ivory,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = SurfaceLight,
        onBackground = OnSurfaceLight,
        surface = SurfaceLight,
        onSurface = OnSurfaceLight,
        surfaceVariant = Color(0xFFF3DDDB),
        onSurfaceVariant = Color(0xFF514341),
        outline = Color(0xFF837371),
    )

@Composable
fun SonusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
