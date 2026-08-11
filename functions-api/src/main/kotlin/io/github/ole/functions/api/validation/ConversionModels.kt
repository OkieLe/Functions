package io.github.ole.functions.api.validation

import io.github.ole.functions.api.value.JsonPointer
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
        val V1: ConversionLimits = ConversionLimits(16, 512, 128, 256, 16 * 1024, 64 * 1024, 128 * 1024)
    }
}

@Serializable
enum class ConversionReason { LIMIT_EXCEEDED, SCHEMA_MISMATCH, UNSUPPORTED_VALUE, NON_FINITE_NUMBER, PLATFORM_NULL_UNREPRESENTABLE, ROOT_NOT_OBJECT }

@Serializable
enum class ConversionLimitKind { DEPTH, NODES, ENTRIES, KEY_UTF8_BYTES, STRING_UTF8_BYTES, BYTE_ARRAY_BYTES, PAYLOAD_BYTES }

/** Only structural facts may appear in public conversion diagnostics. */
@Serializable
enum class StructuralType { NULL, STRING, INT, LONG, FLOAT, DOUBLE, BOOLEAN, BYTES, LIST, OBJECT }

@Serializable
data class ConversionDiagnostic(
    val pointer: JsonPointer,
    val reason: ConversionReason,
    val structuralType: StructuralType? = null,
    val limit: ConversionLimitKind? = null,
)
