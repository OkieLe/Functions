package io.github.ole.funcexplorer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import io.github.ole.funcexplorer.R

@Composable
fun ExplorerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colorResource(R.color.explorer_primary_dark),
            onPrimary = colorResource(R.color.explorer_on_primary_dark),
            primaryContainer = colorResource(R.color.explorer_primary_container_dark),
            onPrimaryContainer = colorResource(R.color.explorer_on_primary_container_dark),
            secondary = colorResource(R.color.explorer_secondary_dark),
            onSecondary = colorResource(R.color.explorer_on_secondary_dark),
            secondaryContainer = colorResource(R.color.explorer_secondary_container_dark),
            onSecondaryContainer = colorResource(R.color.explorer_on_secondary_container_dark),
            tertiary = colorResource(R.color.explorer_tertiary_dark),
            onTertiary = colorResource(R.color.explorer_on_tertiary_dark),
            tertiaryContainer = colorResource(R.color.explorer_tertiary_container_dark),
            onTertiaryContainer = colorResource(R.color.explorer_on_tertiary_container_dark),
            background = colorResource(R.color.explorer_background_dark),
            onBackground = colorResource(R.color.explorer_on_background_dark),
            surface = colorResource(R.color.explorer_surface_dark),
            onSurface = colorResource(R.color.explorer_on_surface_dark),
            surfaceVariant = colorResource(R.color.explorer_surface_variant_dark),
            onSurfaceVariant = colorResource(R.color.explorer_on_surface_variant_dark),
            inverseSurface = colorResource(R.color.explorer_inverse_surface_dark),
            inverseOnSurface = colorResource(R.color.explorer_inverse_on_surface_dark),
        )
    } else {
        lightColorScheme(
            primary = colorResource(R.color.explorer_primary),
            onPrimary = colorResource(R.color.explorer_on_primary),
            primaryContainer = colorResource(R.color.explorer_primary_container),
            onPrimaryContainer = colorResource(R.color.explorer_on_primary_container),
            secondary = colorResource(R.color.explorer_secondary),
            onSecondary = colorResource(R.color.explorer_on_secondary),
            secondaryContainer = colorResource(R.color.explorer_secondary_container),
            onSecondaryContainer = colorResource(R.color.explorer_on_secondary_container),
            tertiary = colorResource(R.color.explorer_tertiary),
            onTertiary = colorResource(R.color.explorer_on_tertiary),
            tertiaryContainer = colorResource(R.color.explorer_tertiary_container),
            onTertiaryContainer = colorResource(R.color.explorer_on_tertiary_container),
            background = colorResource(R.color.explorer_background),
            onBackground = colorResource(R.color.explorer_on_background),
            surface = colorResource(R.color.explorer_surface),
            onSurface = colorResource(R.color.explorer_on_surface),
            surfaceVariant = colorResource(R.color.explorer_surface_variant),
            onSurfaceVariant = colorResource(R.color.explorer_on_surface_variant),
            inverseSurface = colorResource(R.color.explorer_inverse_surface),
            inverseOnSurface = colorResource(R.color.explorer_inverse_on_surface),
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
