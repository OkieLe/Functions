package io.github.ole.funcexplorer.catalog

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun constructionLoadsOnceAndLocalEventsNeverLoad() = runTest(dispatcher) {
        var loads = 0
        val viewModel = CatalogViewModel(
            loadCatalog = {
                loads += 1
                success(snapshot(function("one", "First"), function("two", "Second")))
            },
            workerDispatcher = dispatcher,
        )

        assertSame(CatalogContent.Loading, viewModel.uiState.value.content)
        testScheduler.runCurrent()
        assertEquals(1, loads)

        viewModel.updateQuery("second")
        viewModel.toggleApplication(PACKAGE)
        assertTrue(viewModel.detail(FunctionKey(PACKAGE, "two")) is CatalogDetailLookup.Present)
        assertEquals(1, loads)
        assertEquals(setOf("two"), viewModel.uiState.value.projection!!.functionIds())

        viewModel.clearFilter()
        assertEquals(setOf("one", "two"), viewModel.uiState.value.projection!!.functionIds())
        assertEquals(1, loads)
    }

    @Test
    fun successfulEmptyNoMatchAndAllInitialFailureCategoriesRemainDistinct() =
        runTest(dispatcher) {
            val empty = CatalogViewModel(
                loadCatalog = { success(CatalogSnapshot(emptyList())) },
                workerDispatcher = dispatcher,
            )
            testScheduler.runCurrent()
            assertTrue(empty.uiState.value.projection!!.isEmptyCatalog)
            assertFalse(empty.uiState.value.projection!!.hasNoMatches)

            val noMatch = CatalogViewModel(
                loadCatalog = { success(snapshot(function("one", "First"))) },
                workerDispatcher = dispatcher,
            )
            testScheduler.runCurrent()
            noMatch.updateQuery("missing")
            assertFalse(noMatch.uiState.value.projection!!.isEmptyCatalog)
            assertTrue(noMatch.uiState.value.projection!!.hasNoMatches)

            CatalogFailure.entries.forEach { category ->
                val failed = CatalogViewModel(
                    loadCatalog = { CatalogLoadResult.Failure(failure(category)) },
                    workerDispatcher = dispatcher,
                )
                testScheduler.runCurrent()
                assertEquals(
                    CatalogContent.Failed(failure(category)),
                    failed.uiState.value.content,
                )
            }
        }

    @Test
    fun explicitRefreshPreservesRowsAndQueryThenAtomicallyPublishesSnapshotAndDiff() =
        runTest(dispatcher) {
            val first = snapshot(function("keep", "Original"), function("remove", "Remove"))
            val second = snapshot(function("keep", "Changed"), function("add", "Added"))
            val results = ArrayDeque(listOf(success(first), success(second)))
            var loads = 0
            val viewModel = CatalogViewModel(
                loadCatalog = {
                    loads += 1
                    results.removeFirst()
                },
                workerDispatcher = dispatcher,
            )
            testScheduler.runCurrent()
            viewModel.updateQuery("keep")
            val before = ready(viewModel)

            viewModel.refresh()

            val refreshing = ready(viewModel)
            assertTrue(refreshing.isRefreshing)
            assertEquals(before.snapshot, refreshing.snapshot)
            assertEquals("keep", refreshing.query)
            assertEquals(setOf("keep"), viewModel.uiState.value.projection!!.functionIds())
            testScheduler.runCurrent()

            val replaced = ready(viewModel)
            assertFalse(replaced.isRefreshing)
            assertEquals(second, replaced.snapshot)
            assertEquals("keep", replaced.query)
            assertEquals(
                CatalogDiff(
                    added = setOf(FunctionKey(PACKAGE, "add")),
                    removed = setOf(FunctionKey(PACKAGE, "remove")),
                    updated = setOf(FunctionKey(PACKAGE, "keep")),
                ),
                replaced.changeSummary,
            )
            assertEquals(2, loads)
        }

    @Test
    fun refreshFailureRetainsBrowsableStaleRowsAndRetryIsExplicit() = runTest(dispatcher) {
        val first = snapshot(function("keep", "Original"))
        val staleFailure = failure(CatalogFailure.STALE_METADATA)
        val results = ArrayDeque<CatalogLoadResult>(
            listOf(success(first), CatalogLoadResult.Failure(staleFailure), success(first)),
        )
        var loads = 0
        val viewModel = CatalogViewModel(
            loadCatalog = {
                loads += 1
                results.removeFirst()
            },
            workerDispatcher = dispatcher,
        )
        testScheduler.runCurrent()
        viewModel.updateQuery("keep")

        viewModel.refresh()
        testScheduler.runCurrent()

        val stale = ready(viewModel)
        assertEquals(first, stale.snapshot)
        assertEquals("keep", stale.query)
        assertEquals(staleFailure, stale.staleFailure)
        assertFalse(stale.isRefreshing)
        assertTrue(viewModel.detail(FunctionKey(PACKAGE, "keep")) is CatalogDetailLookup.Present)
        assertEquals(setOf("keep"), viewModel.uiState.value.projection!!.functionIds())
        assertEquals(2, loads)

        viewModel.retry()
        testScheduler.runCurrent()
        assertEquals(3, loads)
        assertEquals(null, ready(viewModel).staleFailure)
    }

    @Test
    fun detailLookupUsesOnlyTheCurrentAuthoritativeSnapshot() = runTest(dispatcher) {
        val key = FunctionKey(PACKAGE, "removed")
        val results = ArrayDeque(
            listOf(
                success(snapshot(function(key.functionId, "Present"))),
                success(CatalogSnapshot(emptyList())),
            ),
        )
        val viewModel = CatalogViewModel(
            loadCatalog = { results.removeFirst() },
            workerDispatcher = dispatcher,
        )
        testScheduler.runCurrent()
        assertTrue(viewModel.detail(key) is CatalogDetailLookup.Present)

        viewModel.refresh()
        testScheduler.runCurrent()

        assertSame(CatalogDetailLookup.NotPresent, viewModel.detail(key))
        assertTrue(viewModel.uiState.value.projection!!.isEmptyCatalog)
    }

    @Test
    fun supersededLoadCannotPublishEvenIfItSuppressesCancellation() = runTest(dispatcher) {
        val firstStarted = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        var calls = 0
        var cancellationObserved = false
        val newer = snapshot(function("new", "New"))
        val viewModel = CatalogViewModel(
            loadCatalog = {
                calls += 1
                if (calls == 1) {
                    firstStarted.complete(Unit)
                    try {
                        releaseFirst.await()
                    } catch (_: CancellationException) {
                        cancellationObserved = true
                    }
                    success(snapshot(function("old", "Old")))
                } else {
                    success(newer)
                }
            },
            workerDispatcher = dispatcher,
        )
        testScheduler.runCurrent()
        assertTrue(firstStarted.isCompleted)

        viewModel.refresh()
        testScheduler.runCurrent()

        assertTrue(cancellationObserved)
        assertEquals(newer, ready(viewModel).snapshot)
        assertEquals(2, calls)
        releaseFirst.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(newer, ready(viewModel).snapshot)
    }

    @Test
    fun cancellationIsRethrownInsteadOfBecomingAFailure() = runTest(dispatcher) {
        val started = CompletableDeferred<Unit>()
        var cancellationObserved = false
        val viewModel = CatalogViewModel(
            loadCatalog = {
                started.complete(Unit)
                try {
                    CompletableDeferred<Unit>().await()
                    error("unreachable")
                } catch (cancelled: CancellationException) {
                    cancellationObserved = true
                    throw cancelled
                }
            },
            workerDispatcher = dispatcher,
        )
        testScheduler.runCurrent()
        assertTrue(started.isCompleted)

        viewModel.refresh()
        testScheduler.runCurrent()

        assertTrue(cancellationObserved)
        assertTrue(viewModel.uiState.value.content is CatalogContent.Loading)
        assertFalse(viewModel.uiState.value.content is CatalogContent.Failed)
    }

    private fun ready(viewModel: CatalogViewModel): CatalogContent.Ready =
        viewModel.uiState.value.content as CatalogContent.Ready

    private fun CatalogProjection.functionIds(): Set<String> =
        applications
            .flatMap { it.application.functions }
            .mapTo(linkedSetOf()) { it.key.functionId }

    private fun success(snapshot: CatalogSnapshot): CatalogLoadResult.Success =
        CatalogLoadResult.Success(snapshot)

    private fun failure(category: CatalogFailure): CatalogLoadFailure =
        CatalogLoadFailure(category, "Remediate $category.")

    private fun snapshot(vararg functions: CatalogFunction): CatalogSnapshot =
        CatalogSnapshot(
            listOf(
                CatalogApplication(
                    label = "Example",
                    packageName = PACKAGE,
                    functions = functions.toList(),
                ),
            ),
        )

    private fun function(id: String, description: String): CatalogFunction =
        CatalogFunction(
            key = FunctionKey(PACKAGE, id),
            metadata = FunctionMetadata(
                applicationLabel = "Example",
                description = AdvertisedText.Value(description),
                schema = AdvertisedText.NotAdvertised,
                parameters = emptyList(),
                response = emptyList(),
                responseDescription = AdvertisedText.NotAdvertised,
                scope = AdvertisedText.NotAdvertised,
                deprecation = AdvertisedText.NotAdvertised,
                enabled = true,
            ),
        )

    private companion object {
        const val PACKAGE = "dev.example"
    }
}
