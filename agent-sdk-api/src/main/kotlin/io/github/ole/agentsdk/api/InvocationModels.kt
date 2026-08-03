package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable
import java.util.UUID

private const val MAX_INVOCATION_MESSAGE_LENGTH = 160

private fun requireCatalogMessage(message: String) {
    require(message.isNotBlank() && message.length <= MAX_INVOCATION_MESSAGE_LENGTH) {
        "Invocation message must be non-blank and bounded"
    }
}

/** Stable, Android-free categories for one explicit invocation attempt. */
@Serializable
enum class InvocationCode {
    SUCCESS,
    PREPARED_CALL_UNAVAILABLE,
    SELECTION_UNAVAILABLE,
    STALE_SELECTION,
    ARGUMENT_REJECTED,
    TARGET_UNAVAILABLE,
    UNSUPPORTED_PLATFORM,
    EXECUTION_NOT_PERMITTED,
    PACKAGE_UNAVAILABLE,
    TARGET_DISABLED,
    PROVIDER_UNKNOWN,
    PROVIDER_PERMISSION_REQUIRED,
    PROVIDER_NOT_SUPPORTED,
    PROVIDER_ERROR_UNKNOWN,
    PRE_DISPATCH_SYSTEM_ERROR,
    POST_DISPATCH_EXCEPTION,
    TERMINAL_TIMEOUT,
    RESPONSE_DECODE_FAILURE,
}

/**
 * Closed terminal result for one host-requested invocation. Values from Android transports and
 * throwables deliberately never cross this boundary.
 */
@Serializable
sealed interface InvocationOutcome {
    val code: InvocationCode

    @Serializable
    data class Success(val result: ResultEnvelope) : InvocationOutcome {
        override val code: InvocationCode = InvocationCode.SUCCESS
    }

    @Serializable
    data class LocalRejection(
        override val code: InvocationCode,
        val diagnostic: ConversionDiagnostic? = null,
    ) : InvocationOutcome {
        init {
            require(code in setOf(
                InvocationCode.PREPARED_CALL_UNAVAILABLE,
                InvocationCode.SELECTION_UNAVAILABLE,
                InvocationCode.STALE_SELECTION,
                InvocationCode.ARGUMENT_REJECTED,
            ))
        }
    }

    @Serializable
    data class AvailabilityOrPolicy(
        override val code: InvocationCode,
        val summary: String = "The target is unavailable",
    ) : InvocationOutcome {
        init {
            require(code in setOf(
                InvocationCode.TARGET_UNAVAILABLE,
                InvocationCode.UNSUPPORTED_PLATFORM,
                InvocationCode.EXECUTION_NOT_PERMITTED,
                InvocationCode.PACKAGE_UNAVAILABLE,
                InvocationCode.TARGET_DISABLED,
            ))
            requireCatalogMessage(summary)
        }
    }

    @Serializable
    data class ProviderFailure(
        override val code: InvocationCode = InvocationCode.PROVIDER_UNKNOWN,
        val message: String = "The provider rejected the invocation",
    ) : InvocationOutcome {
        init {
            require(code in setOf(
                InvocationCode.PROVIDER_UNKNOWN,
                InvocationCode.PROVIDER_PERMISSION_REQUIRED,
                InvocationCode.PROVIDER_NOT_SUPPORTED,
                InvocationCode.PROVIDER_ERROR_UNKNOWN,
            ))
            requireCatalogMessage(message)
        }
    }

    @Serializable
    data class SystemFailure(
        override val code: InvocationCode = InvocationCode.PRE_DISPATCH_SYSTEM_ERROR,
        val message: String = "Invocation is unavailable",
    ) : InvocationOutcome {
        init {
            require(code == InvocationCode.PRE_DISPATCH_SYSTEM_ERROR)
            requireCatalogMessage(message)
        }
    }

    @Serializable
    data class UncertainAfterDispatch(
        override val code: InvocationCode = InvocationCode.POST_DISPATCH_EXCEPTION,
        val reason: String = "The invocation may have reached the provider",
        val diagnosticCorrelationId: String = UUID.randomUUID().toString(),
    ) : InvocationOutcome {
        init {
            require(code in setOf(
                InvocationCode.POST_DISPATCH_EXCEPTION,
                InvocationCode.TERMINAL_TIMEOUT,
                InvocationCode.RESPONSE_DECODE_FAILURE,
            ))
            requireCatalogMessage(reason)
            require(diagnosticCorrelationId.isNotBlank() && diagnosticCorrelationId.length <= MAX_INVOCATION_MESSAGE_LENGTH) {
                "Diagnostic correlation ID must be non-blank and bounded"
            }
        }
    }
}
