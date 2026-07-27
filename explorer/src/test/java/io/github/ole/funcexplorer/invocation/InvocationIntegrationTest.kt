package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import io.github.ole.funcexplorer.forms.FormValidationError
import io.github.ole.funcexplorer.forms.FormValidationResult
import io.github.ole.funcexplorer.forms.FormSchema
import io.github.ole.funcexplorer.history.HistoryDatabase
import io.github.ole.funcexplorer.history.HistoryRepository
import io.github.ole.funcexplorer.platform.AppFunctionExecutionResult
import io.github.ole.funcexplorer.platform.AppFunctionGateway
import io.github.ole.funcexplorer.platform.CatalogSearchResult
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import android.content.Context
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.runner.RunWith
import io.github.ole.funcexplorer.forms.UnsupportedSchema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvocationIntegrationTest {
    private val key = FunctionKey("provider.example", "create")

    @Test
    fun validCanonicalArgumentsPrepareImmutableReview() {
        val args = CanonicalArguments(
            listOf(CanonicalField("title", ArgumentPresence.Entered("Ship"), CanonicalValue.StringValue("Ship"))),
        )
        val prepared = prepareInvocationReview(key, FormValidationResult.Valid(args), "schema-v1")
        val ready = prepared as InvocationReviewPreparation.Ready
        assertEquals(key, ready.request.functionKey)
        assertEquals(args, ready.request.arguments)
        assertEquals("schema-v1", ready.request.contractFingerprint)
    }

    @Test
    fun invalidAndUnsupportedFormsCannotReachReview() {
        val invalid = prepareInvocationReview(
            key,
            FormValidationResult.Invalid(listOf(FormValidationError("title", "Required value missing"))),
            "schema-v1",
        )
        assertTrue(invalid is InvocationReviewPreparation.Blocked)
        val unsupported = prepareInvocationReview(
            key,
            FormValidationResult.Unsupported(UnsupportedSchema("items", "arrays are unsupported")),
            "schema-v1",
        )
        assertTrue(unsupported is InvocationReviewPreparation.Blocked)
    }

    @Test
    fun confirmedInvocationCreatesOneSanitizedTerminalRecord() = runBlocking {
        val context = RuntimeEnvironment.getApplication() as Context
        val database = HistoryDatabase.open(context, "invocation-${System.nanoTime()}.db")
        val repository = HistoryRepository(database.historyDao())
        val args = CanonicalArguments(
            listOf(CanonicalField("title", ArgumentPresence.Entered("secret"), CanonicalValue.StringValue("secret"))),
        )
        val request = ReviewedInvocation(key, args, AuthorizationToken("confirm"))
        val gateway = object : AppFunctionGateway {
            override fun isSupported() = true
            override suspend fun searchCatalog() = CatalogSearchResult.Success(emptyList())
            override suspend fun hasTargetMetadata(packageName: String, functionIdentifier: String) = true
            override suspend fun isTargetEnabled(packageName: String, functionIdentifier: String) = true
            override suspend fun execute(packageName: String, functionIdentifier: String, schema: FormSchema, arguments: CanonicalArguments) =
                AppFunctionExecutionResult.Success(InvocationResultNode.Scalar("raw-result", "string"))
        }
        val outcome = executeAndRecordInvocation(
            request,
            FormSchema.Supported(emptyList()),
            gateway,
            repository,
        )
        assertTrue(outcome.result != null)
        val record = repository.observeRecords().first().single()
        assertEquals("SUCCEEDED", record.status)
        assertEquals("provider.example", record.packageName)
        assertEquals("text(6 chars)", repository.arguments(record.recordId).single().shape)
        assertEquals("bounded scalar", database.historyDao().results(record.recordId).single().shape)
        database.close()
    }

    @Test
    fun hangingGatewayBecomesTerminalUnknownWithinBound() = runBlocking {
        val context = RuntimeEnvironment.getApplication() as Context
        val database = HistoryDatabase.open(context, "timeout-${System.nanoTime()}.db")
        val repository = HistoryRepository(database.historyDao())
        val request = ReviewedInvocation(key, CanonicalArguments(emptyList()), AuthorizationToken("confirm"))
        val gateway = object : AppFunctionGateway {
            override fun isSupported() = true
            override suspend fun searchCatalog() = CatalogSearchResult.Success(emptyList())
            override suspend fun hasTargetMetadata(packageName: String, functionIdentifier: String) = true
            override suspend fun isTargetEnabled(packageName: String, functionIdentifier: String) = true
            override suspend fun execute(packageName: String, functionIdentifier: String, schema: FormSchema, arguments: CanonicalArguments): AppFunctionExecutionResult {
                delay(10_000)
                return AppFunctionExecutionResult.Failure
            }
        }
        val outcome = executeAndRecordInvocation(request, FormSchema.Supported(emptyList()), gateway, repository, timeoutMillis = 20)
        assertEquals(InvocationFailureCategory.TIMEOUT_OR_UNKNOWN, outcome.failure)
        assertEquals("UNKNOWN", repository.observeRecords().first().single().status)
        database.close()
    }
}
