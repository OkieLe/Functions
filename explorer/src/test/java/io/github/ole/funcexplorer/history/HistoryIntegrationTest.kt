package io.github.ole.funcexplorer.history

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import io.github.ole.funcexplorer.invocation.InvocationResultNode
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryIntegrationTest {
    @Test
    fun adversarialSecretsDoNotReachPersistedRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = HistoryDatabase.open(context, "secret-${System.nanoTime()}.db")
        val repository = HistoryRepository(database.historyDao())
        val recordId = "secret-record"
        val secretArgument = "argument-secret-7f3d"
        val secretResult = "provider-secret-9a21"
        repository.record(
            SanitizedHistoryRecord(
                recordId = recordId,
                packageName = "provider.example",
                functionId = "createTodo",
                capturedAtMillis = 1,
                status = "FAILED",
                outcomeCategory = "PROVIDER_ERROR",
                arguments = HistorySanitizer.arguments(
                    recordId,
                    CanonicalArguments(
                        listOf(
                            CanonicalField(
                                "description",
                                ArgumentPresence.Entered(secretArgument),
                                CanonicalValue.StringValue(secretArgument),
                            ),
                        ),
                    ),
                ),
                results = HistorySanitizer.results(
                    recordId,
                    InvocationResultNode.Scalar(secretResult, "string"),
                ),
            ),
        )

        val persisted = buildString {
            append(repository.observeRecords().first())
            append(repository.arguments(recordId))
            append(database.historyDao().results(recordId))
        }
        assertTrue(!persisted.contains(secretArgument))
        assertTrue(!persisted.contains(secretResult))
        assertTrue(persisted.contains("text(${secretArgument.length} chars)"))
        assertTrue(persisted.contains("bounded scalar"))
        database.close()
    }

    @Test
    fun repositoryPersistsSanitizedRecordAndEnforcesRetentionAndClear() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = HistoryDatabase.open(context, "integration-${System.nanoTime()}.db")
        val repository = HistoryRepository(database.historyDao())
        repository.record(
            SanitizedHistoryRecord(
                recordId = "history-1",
                packageName = "provider.example",
                functionId = "createTodo",
                capturedAtMillis = 1,
                status = "SUCCEEDED",
                outcomeCategory = null,
                arguments = listOf(
                    HistoryArgumentSummaryEntity("history-1", 0, "title", "entered", "string", "text(5 chars)"),
                ),
            ),
        )
        repository.enforceRetention(1)
        assertEquals("history-1", repository.observeRecords().first().single().recordId)
        assertEquals("text(5 chars)", repository.arguments("history-1").single().shape)
        repository.clear()
        assertTrue(repository.observeRecords().first().isEmpty())
        database.close()
    }

    @Test
    fun backupRulesExcludeHistoryDatabaseAndProductionHistoryCodeHasNoLogCalls() {
        val moduleRoot = repositoryRoot().resolve("explorer")
        val backup = moduleRoot.resolve("src/main/res/xml/backup_rules.xml").toFile().readText()
        val extraction = moduleRoot.resolve("src/main/res/xml/data_extraction_rules.xml").toFile().readText()
        assertTrue(backup.contains("explorer-history.db"))
        assertTrue(extraction.contains("explorer-history.db"))
        val historySource = moduleRoot.resolve("src/main/java/io/github/ole/funcexplorer/history").toFile()
            .walkTopDown()
            .filter { it.extension == "kt" }
            .joinToString("\n") { it.readText() }
        assertTrue(Regex("\\bLog\\s*\\.").find(historySource) == null)
        assertTrue(Regex("println\\s*\\(").find(historySource) == null)
    }

    private fun repositoryRoot(): Path {
        var candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize()
        while (candidate.parent != null) {
            if (Files.exists(candidate.resolve("settings.gradle.kts"))) return candidate
            candidate = candidate.parent
        }
        error("Unable to locate repository root")
    }
}
