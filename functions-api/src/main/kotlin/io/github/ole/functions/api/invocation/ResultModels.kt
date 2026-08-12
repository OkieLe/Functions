package io.github.ole.functions.api.invocation

import io.github.ole.functions.api.validation.ConversionLimitKind
import io.github.ole.functions.api.validation.ConversionReason
import io.github.ole.functions.api.validation.StructuralType
import io.github.ole.functions.api.value.JsonPointer
import kotlinx.serialization.Serializable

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

/** A decoded result value; a failure that prevents decoding the root is stored separately. */
@Serializable
data class ResultEnvelope(
    val payload: ResultValue = ResultValue.Object(emptyMap()),
    val rootLoss: ResultValue.Loss? = null,
) {
    init {
        if (rootLoss != null) {
            require(rootLoss.pointer == JsonPointer.root) { "Root loss must use the JSON Pointer root" }
            require(payload == ResultValue.Object(emptyMap())) { "Root loss requires an empty payload object" }
        }
    }
}
