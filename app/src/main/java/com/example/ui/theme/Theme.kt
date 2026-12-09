package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SkyLight,
    onPrimary = Color(0xFF04224A),
    primaryContainer = Color(0xFF0E3A78),
    onPrimaryContainer = SkyContainer,
    secondary = AmberLight,
    onSecondary = Color(0xFF422006),
    secondaryContainer = Color(0xFF6B3A09),
    onSecondaryContainer = AmberContainer,
    tertiary = SkyBright,
    background = TwilightNavyBackground,
    onBackground = StarlightWhite,
    surface = TwilightCardSurface,
    onSurface = StarlightWhite,
    surfaceVariant = TwilightSurfaceVariant,
    onSurfaceVariant = StarlightMuted,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyContainer,
    onPrimaryContainer = OnSkyContainer,
    secondary = AmberAccent,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = SkyBright,
    tertiaryContainer = SkySoftBg,
    background = WebPageBackground,
    onBackground = Slate900,
    surface = CrispWhiteSurface,
    onSurface = Slate900,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = Slate500,
    outline = SkyContainer
)

@Composable
fun AshitaTenkiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
