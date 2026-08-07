package io.github.ole.agentsdk.api.invocation

import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import io.github.ole.agentsdk.api.schema.JsonPointer
import io.github.ole.agentsdk.api.value.ConversionLimitKind
import io.github.ole.agentsdk.api.value.ConversionReason
import io.github.ole.agentsdk.api.value.StructuralType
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
    CANCELLED_BEFORE_DISPATCH,
    CANCELLED_AFTER_DISPATCH,
}

/**
 * Closed terminal result for one host-requested invocation. Values from Android transports and
 * throwables deliberately never cross this boundary.
 */
@Serializable
sealed interface InvocationOutcome {
    val code: InvocationCode

    @Serializable
    data class Success(
        val result: ResultEnvelope,
        val diagnosticCorrelationId: String = UUID.randomUUID().toString(),
    ) : InvocationOutcome {
        override val code: InvocationCode = InvocationCode.SUCCESS

        init { requireDiagnosticCorrelationId(diagnosticCorrelationId) }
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
        val diagnosticCorrelationId: String = UUID.randomUUID().toString(),
    ) : InvocationOutcome {
        init {
            require(code in setOf(
                InvocationCode.PROVIDER_UNKNOWN,
                InvocationCode.PROVIDER_PERMISSION_REQUIRED,
                InvocationCode.PROVIDER_NOT_SUPPORTED,
                InvocationCode.PROVIDER_ERROR_UNKNOWN,
            ))
            requireCatalogMessage(message)
            requireDiagnosticCorrelationId(diagnosticCorrelationId)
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
            requireDiagnosticCorrelationId(diagnosticCorrelationId)
        }
    }

    /** A consumed call was cancelled before its irreversible platform-dispatch boundary. */
    @Serializable
    data class CancelledBeforeDispatch(
        val recovery: String = "Prepare a new invocation before trying again",
    ) : InvocationOutcome {
        override val code: InvocationCode = InvocationCode.CANCELLED_BEFORE_DISPATCH

        init { requireCatalogMessage(recovery) }
    }

    /** A dispatched call was cancelled; the selected target may already have run. */
    @Serializable
    data class CancelledAfterDispatch(
        val recovery: String = "Check the target before preparing a new invocation",
        val diagnosticCorrelationId: String = UUID.randomUUID().toString(),
    ) : InvocationOutcome {
        override val code: InvocationCode = InvocationCode.CANCELLED_AFTER_DISPATCH

        init {
            requireCatalogMessage(recovery)
            requireDiagnosticCorrelationId(diagnosticCorrelationId)
        }
    }
}

private fun requireDiagnosticCorrelationId(diagnosticCorrelationId: String) {
    require(diagnosticCorrelationId.isNotBlank() && diagnosticCorrelationId.length <= MAX_INVOCATION_MESSAGE_LENGTH) {
        "Diagnostic correlation ID must be non-blank and bounded"
    }
}

/** Android-free, loss-aware platform result tree. */
@Serializable
sealed interface ResultValue {
    @Serializable data object Null : ResultValue
    @Serializable data class StringValue(val value: String) : ResultValue
    @Serializable data class IntValue(val value: Int) : ResultValue
    @Serializable data class LongValue(val value: Long) : ResultValue
    @Serializable data class FloatValue(val value: Float) : ResultValue
    @Serializable data class DoubleValue(val value: Double) : ResultValue
    @Serializable data class BooleanValue(val value: Boolean) : ResultValue

    @Serializable
    class BytesValue private constructor(private val bytes: ByteArray) : ResultValue {
        val value: ByteArray get() = bytes.copyOf()
        override fun equals(other: Any?): Boolean = other is BytesValue && bytes.contentEquals(other.bytes)
        override fun hashCode(): Int = bytes.contentHashCode()
        override fun toString(): String = "BytesValue(size=${bytes.size})"
        companion object { operator fun invoke(value: ByteArray): BytesValue = BytesValue(value.copyOf()) }
    }

    @Serializable data class ListValue(val values: List<ResultValue>) : ResultValue
    @Serializable
    class Object private constructor(val fields: Map<String, ResultValue>) : ResultValue {
        override fun equals(other: Any?): Boolean = other is Object && fields == other.fields
        override fun hashCode(): Int = fields.hashCode()
        override fun toString(): String = "Object(fields=$fields)"
        companion object {
            operator fun invoke(fields: Map<String, ResultValue>): Object {
                require(fields.keys.all(String::isNotBlank)) { "Result object keys must be nonblank" }
                return Object(fields.toSortedMap())
            }
        }
    }

    @Serializable
    data class Loss(
        val pointer: JsonPointer,
        val reason: ConversionReason,
        val structuralType: StructuralType? = null,
        val limit: ConversionLimitKind? = null,
    ) : ResultValue
}

/** A result always retains an object-shaped payload; a root failure is stored separately. */
@Serializable
data class ResultEnvelope(
    val payload: ResultValue.Object = ResultValue.Object(emptyMap()),
    val rootLoss: ResultValue.Loss? = null,
) {
    init {
        if (rootLoss != null) {
            require(rootLoss.pointer == JsonPointer.root) { "Root loss must use the JSON Pointer root" }
            require(payload.fields.isEmpty()) { "Root loss requires an empty payload object" }
        }
    }
}
