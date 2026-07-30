package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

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
    SELECTION_UNAVAILABLE,
    ARGUMENT_REJECTED,
    TARGET_UNAVAILABLE,
    PROVIDER_FAILURE,
    UNAVAILABLE,
    UNCERTAIN_AFTER_DISPATCH,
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
            require(code == InvocationCode.SELECTION_UNAVAILABLE || code == InvocationCode.ARGUMENT_REJECTED)
        }
    }

    @Serializable
    data class AvailabilityOrPolicy(override val code: InvocationCode) : InvocationOutcome {
        init { require(code == InvocationCode.TARGET_UNAVAILABLE) }
    }

    @Serializable
    data class ProviderFailure(
        override val code: InvocationCode = InvocationCode.PROVIDER_FAILURE,
        val message: String = "The provider rejected the invocation",
    ) : InvocationOutcome {
        init {
            require(code == InvocationCode.PROVIDER_FAILURE)
            requireCatalogMessage(message)
        }
    }

    @Serializable
    data class SystemFailure(
        override val code: InvocationCode = InvocationCode.UNAVAILABLE,
        val message: String = "Invocation is unavailable",
    ) : InvocationOutcome {
        init {
            require(code == InvocationCode.UNAVAILABLE)
            requireCatalogMessage(message)
        }
    }

    @Serializable
    data class UncertainAfterDispatch(
        override val code: InvocationCode = InvocationCode.UNCERTAIN_AFTER_DISPATCH,
    ) : InvocationOutcome {
        init { require(code == InvocationCode.UNCERTAIN_AFTER_DISPATCH) }
    }
}
