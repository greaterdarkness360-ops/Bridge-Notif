package com.bridgenotif.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TealPrimary = Color(0xFF0F766E)
private val TealOnPrimary = Color(0xFFFFFFFF)
private val TealPrimaryContainer = Color(0xFFCCFBF1)
private val TealOnPrimaryContainer = Color(0xFF042F2E)

private val IndigoSecondary = Color(0xFF1E3A8A)
private val IndigoOnSecondary = Color(0xFFFFFFFF)
private val IndigoSecondaryContainer = Color(0xFFDBEAFE)
private val IndigoOnSecondaryContainer = Color(0xFF172554)

private val LightBackground = Color(0xFFF6F8FA)
private val LightSurface = Color(0xFFFFFFFF)
private val LightSurfaceVariant = Color(0xFFEBF0F4)
private val LightOnSurface = Color(0xFF0F172A)
private val LightOnSurfaceVariant = Color(0xFF475569)
private val LightOutline = Color(0xFFCBD5E1)

private val DarkTealPrimary = Color(0xFF5EEAD4)
private val DarkTealOnPrimary = Color(0xFF042F2E)
private val DarkTealPrimaryContainer = Color(0xFF115E59)
private val DarkTealOnPrimaryContainer = Color(0xFFCCFBF1)

private val DarkIndigoSecondary = Color(0xFF93C5FD)
private val DarkIndigoOnSecondary = Color(0xFF172554)
private val DarkIndigoSecondaryContainer = Color(0xFF1E3A8A)
private val DarkIndigoOnSecondaryContainer = Color(0xFFDBEAFE)

private val DarkBackground = Color(0xFF0B1220)
private val DarkSurface = Color(0xFF111B2E)
private val DarkSurfaceVariant = Color(0xFF1E293B)
private val DarkOnSurface = Color(0xFFF1F5F9)
private val DarkOnSurfaceVariant = Color(0xFF94A3B8)
private val DarkOutline = Color(0xFF334155)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = IndigoSecondary,
    onSecondary = IndigoOnSecondary,
    secondaryContainer = IndigoSecondaryContainer,
    onSecondaryContainer = IndigoOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val DarkColors = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = DarkTealOnPrimary,
    primaryContainer = DarkTealPrimaryContainer,
    onPrimaryContainer = DarkTealOnPrimaryContainer,
    secondary = DarkIndigoSecondary,
    onSecondary = DarkIndigoOnSecondary,
    secondaryContainer = DarkIndigoSecondaryContainer,
    onSecondaryContainer = DarkIndigoOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

@Composable
fun BridgeNotifTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
