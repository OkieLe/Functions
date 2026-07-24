package io.github.ole.funcexplorer.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogReducerTest {
    @Test
    fun literalFilteringCoversBlankEdgesCaseMetacharactersWhitespaceAndEveryField() {
        val snapshot = snapshot(
            application(
                label = "Calendar [Tools]",
                packageName = "dev.example.calendar",
                function("create.event", "Create  event"),
                function("delete.event", "Remove an entry"),
            ),
            application(
                label = "Notes",
                packageName = "dev.example.notes",
                function("archive.note", "Store for later"),
            ),
        )
        val cases = listOf(
            "" to setOf("create.event", "delete.event", "archive.note"),
            "   " to setOf("create.event", "delete.event", "archive.note"),
            "  CALENDAR  " to setOf("create.event", "delete.event"),
            "[Tools]" to setOf("create.event", "delete.event"),
            "dev.example.notes" to setOf("archive.note"),
            "CREATE.EVENT" to setOf("create.event"),
            "Remove an" to setOf("delete.event"),
            "Create  event" to setOf("create.event"),
            "Create event" to emptySet(),
            ".*" to emptySet(),
        )

        cases.forEach { (query, expectedIds) ->
            assertEquals(query, expectedIds, CatalogReducer.project(snapshot, query).functionIds())
        }
    }

    @Test
    fun filteringHidesEmptyGroupsForcesMatchesExpandedAndClearingRestoresCollapse() {
        val snapshot = snapshot(
            application("Calendar", "dev.calendar", function("create", "Create event")),
            application("Notes", "dev.notes", function("archive", "Archive note")),
        )

        val filtered = CatalogReducer.project(
            snapshot = snapshot,
            query = "archive",
            collapsedPackages = setOf("dev.notes"),
        )

        assertEquals(listOf("dev.notes"), filtered.packageNames())
        assertTrue(filtered.applications.single().isExpanded)
        assertEquals("archive", filtered.query)
        assertEquals(2, filtered.totalFunctionCount)

        val cleared = CatalogReducer.project(
            snapshot = snapshot,
            query = "",
            collapsedPackages = setOf("dev.notes"),
        )
        assertEquals(listOf("dev.calendar", "dev.notes"), cleared.packageNames())
        assertTrue(cleared.applications.first().isExpanded)
        assertFalse(cleared.applications.last().isExpanded)
    }

    @Test
    fun noMatchAndSuccessfulEmptyRemainDistinct() {
        val populated = CatalogReducer.project(
            snapshot(application("Notes", "dev.notes", function("archive", "Archive"))),
            query = "missing",
        )
        assertTrue(populated.hasNoMatches)
        assertFalse(populated.isEmptyCatalog)
        assertEquals(1, populated.totalFunctionCount)

        val empty = CatalogReducer.project(CatalogSnapshot(emptyList()), query = "missing")
        assertFalse(empty.hasNoMatches)
        assertTrue(empty.isEmptyCatalog)
        assertEquals(0, empty.totalFunctionCount)
    }

    @Test
    fun diffUsesStableKeysAndCompleteNormalizedValues() {
        val base = snapshot(
            application(
                "Calendar",
                "dev.calendar",
                function("keep", "Original"),
                function("remove", "Removed"),
            ),
        )
        val changed = snapshot(
            application(
                "Calendar",
                "dev.calendar",
                function("keep", "Changed"),
                function("add", "Added"),
            ),
        )

        val diff = requireNotNull(CatalogReducer.diff(base, changed))

        assertEquals(setOf(FunctionKey("dev.calendar", "add")), diff.added)
        assertEquals(setOf(FunctionKey("dev.calendar", "remove")), diff.removed)
        assertEquals(setOf(FunctionKey("dev.calendar", "keep")), diff.updated)
    }

    @Test
    fun enabledOnlyAndLabelOnlyChangesAreUpdates() {
        val key = FunctionKey("dev.calendar", "keep")
        val base = snapshot(application("Calendar", key.packageName, function(key, "Keep")))
        val enabledChanged = snapshot(
            application("Calendar", key.packageName, function(key, "Keep", enabled = false)),
        )
        val labelChanged = snapshot(
            application("Agenda", key.packageName, function(key, "Keep", label = "Agenda")),
        )

        assertEquals(setOf(key), requireNotNull(CatalogReducer.diff(base, enabledChanged)).updated)
        assertEquals(setOf(key), requireNotNull(CatalogReducer.diff(base, labelChanged)).updated)
    }

    @Test
    fun successToEmptyRemovesEveryKeyAndNoChangeHasNoSummary() {
        val populated = snapshot(
            application(
                "Calendar",
                "dev.calendar",
                function("one", "One"),
                function("two", "Two"),
            ),
        )

        val difference = requireNotNull(
            CatalogReducer.diff(populated, CatalogSnapshot(emptyList())),
        )
        assertEquals(
            setOf(
                FunctionKey("dev.calendar", "one"),
                FunctionKey("dev.calendar", "two"),
            ),
            difference.removed,
        )
        assertTrue(difference.added.isEmpty())
        assertTrue(difference.updated.isEmpty())
        assertNull(CatalogReducer.diff(populated, populated))
    }

    private fun CatalogProjection.functionIds(): Set<String> =
        applications
            .flatMap { it.application.functions }
            .mapTo(linkedSetOf()) { it.key.functionId }

    private fun CatalogProjection.packageNames(): List<String> =
        applications.map { it.application.packageName }

    private fun snapshot(vararg applications: CatalogApplication): CatalogSnapshot =
        CatalogSnapshot(applications.toList())

    private fun application(
        label: String,
        packageName: String,
        vararg functions: CatalogFunction,
    ): CatalogApplication = CatalogApplication(
        label = label,
        packageName = packageName,
        functions = functions.map { function ->
            function.copy(
                key = function.key.copy(packageName = packageName),
                metadata = function.metadata.copy(applicationLabel = label),
            )
        },
    )

    private fun function(
        id: String,
        description: String,
        enabled: Boolean = true,
    ): CatalogFunction = function(
        key = FunctionKey("dev.calendar", id),
        description = description,
        enabled = enabled,
    )

    private fun function(
        key: FunctionKey,
        description: String,
        enabled: Boolean = true,
        label: String = "Calendar",
    ): CatalogFunction = CatalogFunction(
        key = key,
        metadata = FunctionMetadata(
            applicationLabel = label,
            description = AdvertisedText.Value(description),
            schema = AdvertisedText.NotAdvertised,
            parameters = emptyList(),
            response = emptyList(),
            responseDescription = AdvertisedText.NotAdvertised,
            scope = AdvertisedText.NotAdvertised,
            deprecation = AdvertisedText.NotAdvertised,
            enabled = enabled,
        ),
    )
}
