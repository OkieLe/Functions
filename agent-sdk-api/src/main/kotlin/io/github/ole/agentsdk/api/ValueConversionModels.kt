package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

/** Immutable, versioned limits governing portable conversion. */
@Serializable
class ConversionLimits private constructor(
    val maxDepth: Int,
    val maxNodes: Int,
    val maxEntries: Int,
    val maxKeyUtf8Bytes: Int,
    val maxStringUtf8Bytes: Int,
    val maxByteArrayBytes: Int,
    val maxPayloadBytes: Int,
) {
    companion object {
        val V1: ConversionLimits = ConversionLimits(
            maxDepth = 16,
            maxNodes = 512,
            maxEntries = 128,
            maxKeyUtf8Bytes = 256,
            maxStringUtf8Bytes = 16 * 1024,
            maxByteArrayBytes = 64 * 1024,
            maxPayloadBytes = 128 * 1024,
        )
    }
}

@Serializable
enum class ConversionReason {
    LIMIT_EXCEEDED,
    SCHEMA_MISMATCH,
    UNSUPPORTED_VALUE,
    NON_FINITE_NUMBER,
    PLATFORM_NULL_UNREPRESENTABLE,
    ROOT_NOT_OBJECT,
}

@Serializable
enum class ConversionLimitKind {
    DEPTH,
    NODES,
    ENTRIES,
    KEY_UTF8_BYTES,
    STRING_UTF8_BYTES,
    BYTE_ARRAY_BYTES,
    PAYLOAD_BYTES,
}

/** Only structural facts may appear in public conversion diagnostics. */
@Serializable
enum class StructuralType {
    NULL,
    STRING,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
    BOOLEAN,
    BYTES,
    LIST,
    OBJECT,
}

@Serializable
data class ConversionDiagnostic(
    val pointer: JsonPointer,
    val reason: ConversionReason,
    val structuralType: StructuralType? = null,
    val limit: ConversionLimitKind? = null,
)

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

        companion object {
            operator fun invoke(value: ByteArray): BytesValue = BytesValue(value.copyOf())
        }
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
