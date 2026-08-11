package io.github.ole.functions.api.value

import io.github.ole.functions.api.internal.immutableList
import io.github.ole.functions.api.internal.immutableSortedMap
import java.nio.charset.StandardCharsets
import kotlinx.serialization.Serializable

/** Android-free canonical request-value tree. Map membership represents field presence. */
@Serializable
sealed interface PortableValue {
    @Serializable data object Null : PortableValue
    @Serializable data class StringValue(val value: String) : PortableValue
    @Serializable data class IntValue(val value: Int) : PortableValue
    @Serializable data class LongValue(val value: Long) : PortableValue
    @Serializable data class FloatValue(val value: Float) : PortableValue
    @Serializable data class DoubleValue(val value: Double) : PortableValue
    @Serializable data class BooleanValue(val value: Boolean) : PortableValue

    @Serializable
    class BytesValue private constructor(private val bytes: ByteArray) : PortableValue {
        val value: ByteArray get() = bytes.copyOf()

        override fun equals(other: Any?): Boolean = other is BytesValue && bytes.contentEquals(other.bytes)
        override fun hashCode(): Int = bytes.contentHashCode()
        override fun toString(): String = "BytesValue(size=${bytes.size})"

        companion object {
            operator fun invoke(value: ByteArray): BytesValue = BytesValue(value.copyOf())
        }
    }

    @Serializable
    class ListValue private constructor(private val items: List<PortableValue>) : PortableValue {
        val values: List<PortableValue> get() = items

        override fun equals(other: Any?): Boolean = other is ListValue && items == other.items
        override fun hashCode(): Int = items.hashCode()
        override fun toString(): String = "ListValue(values=$items)"

        companion object {
            operator fun invoke(values: List<PortableValue>): ListValue = ListValue(immutableList(values))
        }
    }

    @Serializable
    class Object private constructor(val fields: Map<String, PortableValue>) : PortableValue {
        override fun equals(other: Any?): Boolean = other is Object && fields == other.fields
        override fun hashCode(): Int = fields.hashCode()
        override fun toString(): String = "Object(fields=$fields)"

        companion object {
            operator fun invoke(fields: Map<String, PortableValue>): Object {
                require(fields.keys.all(String::isNotBlank)) { "Portable object keys must be nonblank" }
                return Object(immutableSortedMap(fields))
            }
        }
    }
}

/** UTF-8 byte count used by the fixed V1 conversion budget. */
fun utf8ByteCount(value: String): Int = value.toByteArray(StandardCharsets.UTF_8).size

/** Number of canonical nodes in a request value; byte arrays count as exactly one node. */
fun conversionNodeCount(value: PortableValue): Int = when (value) {
    PortableValue.Null -> 1
    is PortableValue.StringValue,
    is PortableValue.IntValue,
    is PortableValue.LongValue,
    is PortableValue.FloatValue,
    is PortableValue.DoubleValue,
    is PortableValue.BooleanValue,
    is PortableValue.BytesValue -> 1
    is PortableValue.ListValue -> 1 + value.values.sumOf(::conversionNodeCount)
    is PortableValue.Object -> 1 + value.fields.values.sumOf(::conversionNodeCount)
}

/** UTF-8 and raw-byte payload size of a request value, including object keys. */
fun conversionPayloadByteCount(value: PortableValue): Int = when (value) {
    PortableValue.Null,
    is PortableValue.IntValue,
    is PortableValue.LongValue,
    is PortableValue.FloatValue,
    is PortableValue.DoubleValue,
    is PortableValue.BooleanValue -> 0
    is PortableValue.StringValue -> utf8ByteCount(value.value)
    is PortableValue.BytesValue -> value.value.size
    is PortableValue.ListValue -> value.values.sumOf(::conversionPayloadByteCount)
    is PortableValue.Object -> value.fields.entries.sumOf { (key, child) ->
        utf8ByteCount(key) + conversionPayloadByteCount(child)
    }
}
