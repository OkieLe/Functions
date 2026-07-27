package io.github.ole.funcexplorer.forms

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FormScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun controlsAreDerivedInAdvertisedOrder() {
        val schema = FormSchema.Supported(
            listOf(
                FormFieldSchema("title", FormFieldKind.Scalar(FormScalarKind.STRING), true, false),
                FormFieldSchema("done", FormFieldKind.Scalar(FormScalarKind.BOOLEAN), false, false),
                FormFieldSchema("status", FormFieldKind.StringEnum(listOf("open", "closed")), false, false),
            ),
        )
        composeRule.setContent {
            ExplorerTheme {
                FormScreen(
                    uiState = FormUiState(schema),
                    onBack = {},
                    onSetPresence = { _, _ -> },
                    onSetRaw = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag(FORM_LIST_TAG).assertExists()
        composeRule.onNodeWithTag(formFieldTag("title")).assertExists()
        composeRule.onNodeWithTag(formFieldTag("done")).assertExists()
        composeRule.onNodeWithTag(formFieldTag("status")).assertExists()
        composeRule.onNodeWithText("open").assertDoesNotExist()
    }

    @Test
    fun unsupportedSchemaShowsPathAndReasonWithoutExecutionActions() {
        val schema = FormSchema.Unsupported(UnsupportedSchema("items", "arrays are not supported"))
        composeRule.setContent {
            ExplorerTheme {
                FormScreen(FormUiState(schema), {}, { _, _ -> }, { _, _ -> })
            }
        }
        composeRule.onNodeWithTag(FORM_BLOCKED_TAG).assertExists()
        composeRule.onNodeWithText("items").assertExists()
        composeRule.onNodeWithText("arrays are not supported").assertExists()
        composeRule.onNodeWithText("Execute").assertDoesNotExist()
    }
}
