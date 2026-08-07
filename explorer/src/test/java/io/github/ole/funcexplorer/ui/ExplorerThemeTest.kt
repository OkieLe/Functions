package io.github.ole.funcexplorer.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExplorerThemeTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun lightThemeUsesConfiguredSemanticForegroundAndSurfaceColors() {
        assertTheme(
            darkTheme = false,
            text = "Public SDK workflow in light theme",
            expectedBackground = Color(0xFFF8FAFF),
            expectedOnBackground = Color(0xFF191C20),
        )
    }

    @Test
    fun darkThemeUsesConfiguredSemanticForegroundAndSurfaceColors() {
        assertTheme(
            darkTheme = true,
            text = "Public SDK workflow in dark theme",
            expectedBackground = Color(0xFF111318),
            expectedOnBackground = Color(0xFFE1E2E8),
        )
    }

    private fun assertTheme(
        darkTheme: Boolean,
        text: String,
        expectedBackground: Color,
        expectedOnBackground: Color,
    ) {
        var colorScheme: ColorScheme? = null
        composeRule.setContent {
            ExplorerTheme(darkTheme = darkTheme, dynamicColor = false) {
                colorScheme = MaterialTheme.colorScheme
                Text(text)
            }
        }

        composeRule.onNodeWithText(text).assertIsDisplayed()
        composeRule.runOnIdle {
            val scheme = checkNotNull(colorScheme)
            assertEquals(expectedBackground, scheme.background)
            assertEquals(expectedOnBackground, scheme.onBackground)
            assertNotEquals(scheme.background, scheme.onBackground)
            assertNotEquals(scheme.surface, scheme.onSurface)
            assertNotEquals(scheme.surfaceVariant, scheme.onSurfaceVariant)
            assertNotEquals(scheme.primary, scheme.onPrimary)
            assertNotEquals(scheme.primaryContainer, scheme.onPrimaryContainer)
        }
    }
}
