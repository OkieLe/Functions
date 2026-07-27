package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.FormValidationResult
import io.github.ole.funcexplorer.forms.FormSchema
import io.github.ole.funcexplorer.history.HistoryRepository
import io.github.ole.funcexplorer.history.HistorySanitizer
import io.github.ole.funcexplorer.history.SanitizedHistoryRecord
import io.github.ole.funcexplorer.platform.AppFunctionExecutionResult
import io.github.ole.funcexplorer.platform.AppFunctionGateway
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

sealed interface InvocationReviewPreparation {
    data class Ready(val request: ReviewedInvocation) : InvocationReviewPreparation

    data class Blocked(val reason: String) : InvocationReviewPreparation
}

/** Closed integration seam from Phase 8 validation into the Phase 9 review state. */
fun prepareInvocationReview(
    functionKey: FunctionKey,
    validation: FormValidationResult,
    contractFingerprint: String,
): InvocationReviewPreparation = when (validation) {
    is FormValidationResult.Valid -> InvocationReviewPreparation.Ready(
        ReviewedInvocation(
            functionKey = functionKey,
            arguments = validation.arguments,
            token = AuthorizationToken("pending-review"),
            contractFingerprint = contractFingerprint,
        ),
    )
    is FormValidationResult.Invalid -> InvocationReviewPreparation.Blocked(
        "Correct ${validation.errors.size} validation error(s) before review",
    )
    is FormValidationResult.Unsupported -> InvocationReviewPreparation.Blocked(
        "Unsupported schema at ${validation.issue.path}: ${validation.issue.reason}",
    )
}

data class RecordedInvocationOutcome(
    val recordId: String,
    val result: InvocationResultNode? = null,
    val failure: InvocationFailureCategory? = null,
)

suspend fun executeAndRecordInvocation(
    request: ReviewedInvocation,
    schema: FormSchema,
    gateway: AppFunctionGateway,
    history: HistoryRepository,
    timeoutMillis: Long = DISPATCH_TIMEOUT_MILLIS,
): RecordedInvocationOutcome {
    val recordId = UUID.randomUUID().toString()
    history.record(
        SanitizedHistoryRecord(
            recordId = recordId,
            packageName = request.functionKey.packageName,
            functionId = request.functionKey.functionId,
            capturedAtMillis = System.currentTimeMillis(),
            status = "DISPATCHING",
            outcomeCategory = null,
            arguments = HistorySanitizer.arguments(recordId, request.arguments),
        ),
    )
    return try {
        when (val outcome = withTimeout(timeoutMillis) {
            gateway.execute(
                request.functionKey.packageName,
                request.functionKey.functionId,
                schema,
                request.arguments,
            )
        }) {
            is AppFunctionExecutionResult.Success -> {
                history.complete(
                    recordId,
                    "SUCCEEDED",
                    null,
                    HistorySanitizer.results(recordId, outcome.result),
                )
                RecordedInvocationOutcome(recordId, outcome.result)
            }
            AppFunctionExecutionResult.Failure -> {
                history.complete(recordId, "FAILED", InvocationFailureCategory.PROVIDER_ERROR.name)
                RecordedInvocationOutcome(recordId, failure = InvocationFailureCategory.PROVIDER_ERROR)
            }
        }
    } catch (_: TimeoutCancellationException) {
        history.complete(recordId, "UNKNOWN", InvocationFailureCategory.TIMEOUT_OR_UNKNOWN.name)
        RecordedInvocationOutcome(recordId, failure = InvocationFailureCategory.TIMEOUT_OR_UNKNOWN)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: SecurityException) {
        history.complete(recordId, "FAILED", InvocationFailureCategory.PERMISSION_DENIED.name)
        RecordedInvocationOutcome(recordId, failure = InvocationFailureCategory.PERMISSION_DENIED)
    } catch (_: Exception) {
        history.complete(recordId, "FAILED", InvocationFailureCategory.PLATFORM_ERROR.name)
        RecordedInvocationOutcome(recordId, failure = InvocationFailureCategory.PLATFORM_ERROR)
    }
}

/** Bounds a platform call so interrupted evidence cannot remain DISPATCHING forever. */
private const val DISPATCH_TIMEOUT_MILLIS = 15_000L
