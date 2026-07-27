package io.github.ole.funcexplorer.catalog

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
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
class CatalogScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun applicationsStartExpandedCollapseManuallyAndFilterForcesExpansion() {
        var selected: FunctionKey? = null
        setInteractiveContent(onDetail = { selected = it })

        composeRule.onNodeWithTag(applicationGroupTag("pkg.alpha"))
            .assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithTag(functionRowTag(FunctionKey("pkg.alpha", "createTodo")))
            .assertExists()
            .assert(hasClickAction())
            .performClick()
        assertEquals(FunctionKey("pkg.alpha", "createTodo"), selected)

        composeRule.onNodeWithTag(applicationGroupTag("pkg.alpha")).performClick()
        composeRule.onNodeWithTag(functionRowTag(FunctionKey("pkg.alpha", "createTodo")))
            .assertDoesNotExist()

        composeRule.onNodeWithTag(CATALOG_QUERY_TAG).performTextInput("create")
        composeRule.onNodeWithTag(applicationGroupTag("pkg.alpha"))
            .assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithTag(functionRowTag(FunctionKey("pkg.alpha", "createTodo")))
            .assertExists()
    }

    @Test
    fun localFilterMatchesLabelPackageIdentifierAndDescription() {
        setInteractiveContent()
        listOf(
            "Alpha App" to FunctionKey("pkg.alpha", "createTodo"),
            "pkg.beta" to FunctionKey("pkg.beta", "archiveTodo"),
            "createTodo" to FunctionKey("pkg.alpha", "createTodo"),
            "archive completed" to FunctionKey("pkg.beta", "archiveTodo"),
        ).forEach { (query, expected) ->
            composeRule.onNodeWithTag(CATALOG_QUERY_TAG).performTextClearance()
            composeRule.onNodeWithTag(CATALOG_QUERY_TAG).performTextInput(query)
            composeRule.onNodeWithTag(CATALOG_LIST_TAG)
                .performScrollToNode(hasTestTag(functionRowTag(expected)))
            composeRule.onNodeWithTag(functionRowTag(expected)).assertExists()
        }
    }

    @Test
    fun noMatchShowsQueryCountAndClearSeparatelyFromTrueEmpty() {
        setInteractiveContent()
        composeRule.onNodeWithTag(CATALOG_QUERY_TAG).performTextInput("missing")
        composeRule.onNodeWithTag(CATALOG_LIST_TAG)
            .performScrollToNode(hasTestTag(CATALOG_NO_MATCH_TAG))
        composeRule.onNodeWithTag(CATALOG_NO_MATCH_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Query: missing", substring = true).assertExists()
        composeRule.onNodeWithText(
            "2 functions in the full catalog.",
            substring = true,
        ).assertExists()
        composeRule.onNodeWithTag(CATALOG_CLEAR_TAG).performClick()
        composeRule.onNodeWithTag(CATALOG_NO_MATCH_TAG).assertDoesNotExist()
    }

    @Test
    fun everyInitialFailureHasUniqueSurfaceAndRetryAction() {
        var retries = 0
        val renderedState = mutableStateOf(
            CatalogUiState(
                CatalogContent.Failed(
                    CatalogLoadFailure(CatalogFailure.PERMISSION, "Initial."),
                ),
            ),
        )
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                CatalogScreen(
                    uiState = renderedState.value,
                    onQueryChange = {},
                    onClearFilter = {},
                    onToggleApplication = {},
                    onOpenDetail = {},
                    onRefresh = {},
                    onRetry = { retries++ },
                )
            }
        }
        CatalogFailure.entries.forEach { category ->
            renderedState.value = CatalogUiState(
                CatalogContent.Failed(
                    CatalogLoadFailure(category, "Remediate $category."),
                ),
            )
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(catalogFailureTag(category)).assertExists()
            composeRule.onNodeWithTag(CATALOG_RETRY_TAG).performClick()
        }
        assertEquals(CatalogFailure.entries.size, retries)
    }

    @Test
    fun refreshingStaleAndDiffRetainRowsWithDistinctActions() {
        var refreshes = 0
        var retries = 0
        val ready = CatalogContent.Ready(
            snapshot = snapshot(),
            isRefreshing = true,
            staleFailure = CatalogLoadFailure(
                CatalogFailure.STALE_METADATA,
                "Wait for indexing.",
            ),
            changeSummary = CatalogDiff(
                added = setOf(FunctionKey("pkg.alpha", "new")),
                removed = setOf(FunctionKey("pkg.alpha", "old")),
                updated = setOf(FunctionKey("pkg.beta", "archiveTodo")),
            ),
        )
        setContent(
            CatalogUiState(ready),
            onRefresh = { refreshes++ },
            onRetry = { retries++ },
        )

        composeRule.onNodeWithTag(CATALOG_REFRESHING_TAG).assertExists()
        composeRule.onNodeWithTag(CATALOG_STALE_TAG).assertExists()
        composeRule.onNodeWithTag(CATALOG_LIST_TAG)
            .performScrollToNode(hasTestTag(CATALOG_DIFF_TAG))
        composeRule.onNodeWithTag(CATALOG_DIFF_TAG).assertExists()
        composeRule.onNodeWithText("1 added, 1 removed, 1 updated").assertExists()
        composeRule.onNodeWithTag(CATALOG_LIST_TAG).performScrollToNode(
            hasTestTag(functionRowTag(FunctionKey("pkg.beta", "archiveTodo"))),
        )
        composeRule.onNodeWithTag(functionRowTag(FunctionKey("pkg.beta", "archiveTodo")))
            .assertExists()
        composeRule.onNodeWithTag(CATALOG_LIST_TAG)
            .performScrollToNode(hasTestTag(CATALOG_STALE_TAG))
        composeRule.onNodeWithTag(CATALOG_RETRY_TAG).performClick()
        assertEquals(1, retries)
        assertEquals(0, refreshes)
    }

    @Test
    fun duplicateLabelsKeepAuthoritativePackagesAndUniqueGroupKeys() {
        val duplicate = snapshot().copy(
            applications = snapshot().applications.map { it.copy(label = "Same label") },
        )
        setContent(CatalogUiState(CatalogContent.Ready(duplicate)))

        composeRule.onNodeWithTag(applicationGroupTag("pkg.alpha")).assertExists()
        composeRule.onNodeWithTag(CATALOG_LIST_TAG)
            .performScrollToNode(hasTestTag(applicationGroupTag("pkg.beta")))
        composeRule.onNodeWithTag(applicationGroupTag("pkg.beta")).assertExists()
        composeRule.onNodeWithText("pkg.beta").assertExists()
    }

    @Test
    fun loadingAndSuccessfulEmptyRemainDistinctAndRefreshable() {
        var refreshed = false
        val renderedState = mutableStateOf(CatalogUiState(CatalogContent.Loading))
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                CatalogScreen(
                    uiState = renderedState.value,
                    onQueryChange = {},
                    onClearFilter = {},
                    onToggleApplication = {},
                    onOpenDetail = {},
                    onRefresh = { refreshed = true },
                    onRetry = {},
                )
            }
        }
        composeRule.onNodeWithTag(CATALOG_LOADING_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(CATALOG_EMPTY_TAG).assertDoesNotExist()

        renderedState.value = CatalogUiState(
            CatalogContent.Ready(CatalogSnapshot(emptyList())),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(CATALOG_LIST_TAG)
            .performScrollToNode(hasTestTag(CATALOG_EMPTY_TAG))
        composeRule.onNodeWithTag(CATALOG_EMPTY_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(CATALOG_EMPTY_REFRESH_TAG).performClick()
        assertTrue(refreshed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "land")
    fun landscapeLargeFontCanScrollToLastFunctionWithoutClippingActionOrSideInset() {
        val manyFunctions = (1..12).map { index ->
            function("pkg.alpha", "function$index", "Description $index")
        }
        val state = CatalogUiState(
            CatalogContent.Ready(
                CatalogSnapshot(
                    listOf(CatalogApplication("Alpha", "pkg.alpha", manyFunctions)),
                ),
            ),
        )
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f),
            ) {
                ExplorerTheme(dynamicColor = false) {
                    CatalogScreen(
                        uiState = state,
                        onQueryChange = {},
                        onClearFilter = {},
                        onToggleApplication = {},
                        onOpenDetail = {},
                        onRefresh = {},
                        onRetry = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag(CATALOG_LIST_TAG).performScrollToNode(
            hasTestTag(functionRowTag(FunctionKey("pkg.alpha", "function12"))),
        )
        composeRule.onNodeWithTag(functionRowTag(FunctionKey("pkg.alpha", "function12")))
            .assertIsDisplayed()
            .assert(hasClickAction())
    }

    private fun setInteractiveContent(onDetail: (FunctionKey) -> Unit = {}) {
        val base = snapshot()
        composeRule.setContent {
            var ready by mutableStateOf(CatalogContent.Ready(base))
            ExplorerTheme(dynamicColor = false) {
                CatalogScreen(
                    uiState = CatalogUiState(ready),
                    onQueryChange = { ready = ready.copy(query = it) },
                    onClearFilter = { ready = ready.copy(query = "") },
                    onToggleApplication = { packageName ->
                        val collapsed = ready.collapsedPackages.toMutableSet()
                        if (!collapsed.add(packageName)) collapsed.remove(packageName)
                        ready = ready.copy(collapsedPackages = collapsed)
                    },
                    onOpenDetail = onDetail,
                    onRefresh = {},
                    onRetry = {},
                )
            }
        }
    }

    private fun setContent(
        state: CatalogUiState,
        onRefresh: () -> Unit = {},
        onRetry: () -> Unit = {},
    ) {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                CatalogScreen(
                    uiState = state,
                    onQueryChange = {},
                    onClearFilter = {},
                    onToggleApplication = {},
                    onOpenDetail = {},
                    onRefresh = onRefresh,
                    onRetry = onRetry,
                )
            }
        }
    }

    private fun snapshot(): CatalogSnapshot = CatalogSnapshot(
        applications = listOf(
            CatalogApplication(
                label = "Alpha App",
                packageName = "pkg.alpha",
                functions = listOf(function("pkg.alpha", "createTodo", "Create a task")),
            ),
            CatalogApplication(
                label = "Beta App",
                packageName = "pkg.beta",
                functions = listOf(
                    function("pkg.beta", "archiveTodo", "Archive completed tasks"),
                ),
            ),
        ),
    )

    private fun function(packageName: String, id: String, description: String) =
        CatalogFunction(
            key = FunctionKey(packageName, id),
            metadata = FunctionMetadata(
                applicationLabel = packageName,
                description = AdvertisedText.Value(description),
                schema = AdvertisedText.NotAdvertised,
                parameters = emptyList(),
                response = emptyList(),
                responseDescription = AdvertisedText.NotAdvertised,
                scope = AdvertisedText.NotAdvertised,
                deprecation = AdvertisedText.NotAdvertised,
                enabled = id != "archiveTodo",
            ),
        )
}
