package io.github.ole.funcexplorer.catalog

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FunctionDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sectionsExposeSummaryFirstOrderAndCompleteIdentity() {
        setContent(CatalogDetailLookup.Present(advertisedFunction()))

        listOf(
            DETAIL_SUMMARY_TAG to "Detail section 1: Summary",
            DETAIL_IDENTITY_TAG to "Detail section 2: Identity and current status",
            DETAIL_PARAMETERS_TAG to "Detail section 3: Parameters",
            DETAIL_RESPONSE_TAG to "Detail section 4: Response schema",
            DETAIL_SCOPE_TAG to "Detail section 5: Scope and deprecation",
        ).forEach { (tag, description) ->
            composeRule.onNodeWithTag(DETAIL_LIST_TAG)
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag)
                .assertContentDescriptionEquals(description)
        }
        composeRule.onNodeWithTag(DETAIL_LIST_TAG)
            .performScrollToNode(hasTestTag(DETAIL_IDENTITY_TAG))
        composeRule.onNodeWithText("Todo Provider").assertExists()
        composeRule.onNodeWithText("com.example.todo").assertExists()
        composeRule.onNodeWithText("createTodo").assertExists()
        composeRule.onNodeWithText("Enabled").assertExists()
    }

    @Test
    fun hierarchicalSchemaRowsExposeEveryNormalizedField() {
        setContent(CatalogDetailLookup.Present(advertisedFunction()))

        composeRule.onNodeWithTag(DETAIL_LIST_TAG)
            .performScrollToNode(hasTestTag(parameterRowTag(1)))
        composeRule.onNodeWithTag(parameterRowTag(1)).assertIsDisplayed()
        listOf(
            "request.title",
            "String",
            "Optional",
            "Nullable",
            "1",
            "0 children",
            "Title to create",
        ).forEach { value ->
            composeRule.onNodeWithText(value).assertExists()
        }

        composeRule.onNodeWithTag(DETAIL_LIST_TAG)
            .performScrollToNode(hasTestTag(responseRowTag(0)))
        composeRule.onNodeWithText("response.id").assertExists()
        composeRule.onNodeWithText("Stable ID").assertExists()
    }

    @Test
    fun absentMetadataKeepsEverySectionVisibleAsNotAdvertised() {
        setContent(CatalogDetailLookup.Present(absentFunction()))

        listOf(
            DETAIL_SUMMARY_TAG,
            DETAIL_PARAMETERS_TAG,
            DETAIL_RESPONSE_TAG,
            DETAIL_SCOPE_TAG,
            DETAIL_DEPRECATION_TAG,
        ).forEach { tag ->
            composeRule.onNodeWithTag(DETAIL_LIST_TAG)
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertExists()
        }
        composeRule.onNodeWithTag(DETAIL_DEPRECATION_TAG)
            .assert(hasStateDescription("Deprecation not advertised"))
        composeRule.onAllNodes(hasTestTag(DETAIL_DEPRECATION_TAG)).fetchSemanticsNodes()
            .also { assertEquals(1, it.size) }
        assertTrue(
            composeRule.onAllNodesWithText("Not advertised").fetchSemanticsNodes().size >= 5,
        )
    }

    @Test
    fun advertisedDeprecationHasProminentSeparateSemanticsAndNoExecutionActions() {
        setContent(CatalogDetailLookup.Present(advertisedFunction()))

        composeRule.onNodeWithTag(DETAIL_LIST_TAG)
            .performScrollToNode(hasTestTag(DETAIL_DEPRECATION_TAG))
        composeRule.onNodeWithTag(DETAIL_DEPRECATION_TAG)
            .assertIsDisplayed()
            .assert(hasStateDescription("Deprecation advertised"))
        composeRule.onNodeWithText("Deprecated").assertExists()
        composeRule.onNodeWithText("Use createTodoV2.").assertExists()
        listOf("Invoke", "Execute", "Review", "Authorize", "Submit").forEach { forbidden ->
            composeRule.onNodeWithText(forbidden).assertDoesNotExist()
        }
    }

    @Test
    fun appBarAndSystemBackUseTheSameCallback() {
        var backs = 0
        lateinit var activity: ComponentActivity
        composeRule.setContent {
            activity = LocalContext.current as ComponentActivity
            ExplorerTheme(dynamicColor = false) {
                FunctionDetailScreen(
                    detail = CatalogDetailLookup.Present(advertisedFunction()),
                    onBack = { backs++ },
                )
            }
        }

        composeRule.onNodeWithTag(DETAIL_BACK_TAG).performClick()
        composeRule.runOnUiThread {
            activity.onBackPressedDispatcher.onBackPressed()
        }
        assertEquals(2, backs)
    }

    @Test
    fun removedSelectionIsBoundedAndBackOnly() {
        setContent(CatalogDetailLookup.NotPresent)

        composeRule.onNodeWithTag(DETAIL_NOT_PRESENT_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(
            "Function no longer present in the current snapshot",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(DETAIL_LIST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(DETAIL_BACK_TAG).assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "land")
    fun largeFontLandscapeCanReachDeprecationWithoutClippingBackOrSideInset() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f),
            ) {
                ExplorerTheme(dynamicColor = false) {
                    FunctionDetailScreen(
                        detail = CatalogDetailLookup.Present(advertisedFunction()),
                        onBack = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag(DETAIL_LIST_TAG)
            .performScrollToNode(hasTestTag(DETAIL_DEPRECATION_TAG))
        composeRule.onNodeWithTag(DETAIL_DEPRECATION_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(DETAIL_BACK_TAG).assertIsDisplayed()
    }

    private fun setContent(detail: CatalogDetailLookup) {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                FunctionDetailScreen(detail = detail, onBack = {})
            }
        }
    }

    private fun advertisedFunction(): CatalogFunction = CatalogFunction(
        key = FunctionKey("com.example.todo", "createTodo"),
        metadata = FunctionMetadata(
            applicationLabel = "Todo Provider",
            description = AdvertisedText.Value("Create one todo item."),
            schema = AdvertisedText.Value("Object response"),
            parameters = listOf(
                SchemaRow(
                    path = "request",
                    type = "Object",
                    required = true,
                    nullable = false,
                    description = AdvertisedText.Value("Creation request"),
                    depth = 0,
                    note = "1 child",
                ),
                SchemaRow(
                    path = "request.title",
                    type = "String",
                    required = false,
                    nullable = true,
                    description = AdvertisedText.Value("Title to create"),
                    depth = 1,
                    note = "0 children",
                ),
            ),
            response = listOf(
                SchemaRow(
                    path = "response.id",
                    type = "String",
                    required = true,
                    nullable = false,
                    description = AdvertisedText.Value("Stable ID"),
                    depth = 1,
                    note = "0 children",
                ),
            ),
            responseDescription = AdvertisedText.Value("Created todo result."),
            scope = AdvertisedText.Value("Global"),
            deprecation = AdvertisedText.Value("Use createTodoV2."),
            enabled = true,
        ),
    )

    private fun absentFunction(): CatalogFunction = CatalogFunction(
        key = FunctionKey("com.example.todo", "minimal"),
        metadata = FunctionMetadata(
            applicationLabel = "Todo Provider",
            description = AdvertisedText.NotAdvertised,
            schema = AdvertisedText.NotAdvertised,
            parameters = emptyList(),
            response = emptyList(),
            responseDescription = AdvertisedText.NotAdvertised,
            scope = AdvertisedText.NotAdvertised,
            deprecation = AdvertisedText.NotAdvertised,
            enabled = false,
        ),
    )
}
