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
            secondary = colorResource(R.color.explorer_secondary_dark),
            tertiary = colorResource(R.color.explorer_tertiary_dark),
        )
    } else {
        lightColorScheme(
            primary = colorResource(R.color.explorer_primary),
            secondary = colorResource(R.color.explorer_secondary),
            tertiary = colorResource(R.color.explorer_tertiary),
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
