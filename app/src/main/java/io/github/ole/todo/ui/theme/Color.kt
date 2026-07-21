package io.github.ole.todo.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val IndigoLightColors = lightColorScheme(
    primary = Color(0xFF3F51B5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0FF),
    onPrimaryContainer = Color(0xFF00105C),
    surface = Color(0xFFFFFBFE),
    surfaceContainerLow = Color(0xFFF7F2FA),
    error = Color(0xFFB3261E),
)

internal val IndigoDarkColors = darkColorScheme(
    primary = Color(0xFFBEC2FF),
    onPrimary = Color(0xFF17236E),
    primaryContainer = Color(0xFF303B85),
    onPrimaryContainer = Color(0xFFE0E0FF),
    error = Color(0xFFFFB4AB),
)
