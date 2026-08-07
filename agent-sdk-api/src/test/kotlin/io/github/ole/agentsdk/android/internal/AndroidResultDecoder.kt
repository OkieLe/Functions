package io.github.ole.agentsdk.android.internal

import android.app.appsearch.GenericDocument
import io.github.ole.agentsdk.api.value.ConversionLimitKind
import io.github.ole.agentsdk.api.value.ConversionLimits
import io.github.ole.agentsdk.api.value.ConversionReason
import io.github.ole.agentsdk.api.schema.JsonPointer
import io.github.ole.agentsdk.api.schema.MetadataNode
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import io.github.ole.agentsdk.api.invocation.ResultValue
import io.github.ole.agentsdk.api.schema.ScalarKind
import io.github.ole.agentsdk.api.value.StructuralType
import io.github.ole.agentsdk.api.value.utf8ByteCount

/** Converts alpha10's physical AppSearch response storage into the portable, bounded result tree. */
internal object AndroidResultDecoder {
    fun decode(document: GenericDocument, response: MetadataNode): ResultEnvelope =
        Decoder().decodeRoot(document, response)

    /** Test-only raw seam for transport shapes that AppSearch cannot construct directly, including nulls. */
    internal fun decodeRaw(value: Any?, response: MetadataNode): ResultEnvelope =
        Decoder().decodeRoot(value, response)

    private class Decoder {
        private val limits = ConversionLimits.V1
        private var nodes = 0
        private var payloadBytes = 0
        private var terminal = false

        fun decodeRoot(value: Any?, response: MetadataNode): ResultEnvelope {
            val rootSchema = resolve(response) as? MetadataNode.Object
            if (!isObject(value) || rootSchema == null) {
                return ResultEnvelope(rootLoss = loss(JsonPointer.root, ConversionReason.ROOT_NOT_OBJECT, typeOf(value)))
            }
            if (!reserveNode(JsonPointer.root)) {
                return ResultEnvelope(rootLoss = loss(JsonPointer.root, ConversionReason.LIMIT_EXCEEDED, StructuralType.OBJECT, ConversionLimitKind.NODES))
            }
            return ResultEnvelope(payload = decodeObject(requireNotNull(value), rootSchema, JsonPointer.root, depth = 0) as? ResultValue.Object
                ?: ResultValue.Object(emptyMap()))
        }

        private fun decode(value: Any?, expected: MetadataNode?, pointer: JsonPointer, depth: Int): ResultValue {
            if (terminal) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.NODES)
            if (depth > limits.maxDepth) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.DEPTH)
            if (value == null) return ResultValue.Null
            val node = resolve(expected) ?: return loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
            if (!reserveNode(pointer)) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.NODES)
            return when (node) {
                is MetadataNode.Scalar -> decodeScalar(value, node.kind, pointer)
                is MetadataNode.Object -> objectValue(value)?.let { decodeObject(it, node, pointer, depth) } ?: mismatch(pointer, value)
                is MetadataNode.Array -> if (isList(value)) decodeList(value, node, pointer, depth) else mismatch(pointer, value)
                else -> loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
            }
        }

        private fun decodeObject(value: Any, expected: MetadataNode.Object, pointer: JsonPointer, depth: Int): ResultValue {
            val names = propertyNames(value).sorted()
            if (names.size > limits.maxEntries) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.OBJECT, ConversionLimitKind.ENTRIES)
            val fields = linkedMapOf<String, ResultValue>()
            for (name in names) {
                if (terminal) break
                val childPointer = pointer.child(name)
                val keyBytes = utf8ByteCount(name)
                if (keyBytes > limits.maxKeyUtf8Bytes) {
                    fields[name] = loss(childPointer, ConversionReason.LIMIT_EXCEEDED, limit = ConversionLimitKind.KEY_UTF8_BYTES)
                    continue
                }
                if (!reservePayload(keyBytes)) {
                    fields[name] = loss(childPointer, ConversionReason.LIMIT_EXCEEDED, limit = ConversionLimitKind.PAYLOAD_BYTES)
                    break
                }
                val child = property(value, name)
                fields[name] = when (val expectedChild = expected.properties[name]) {
                    null -> loss(childPointer, ConversionReason.SCHEMA_MISMATCH, typeOf(child))
                    else -> decode(child, expectedChild, childPointer, depth + 1)
                }
            }
            return ResultValue.Object(fields)
        }

        private fun decodeList(value: Any, expected: MetadataNode.Array, pointer: JsonPointer, depth: Int): ResultValue {
            val items = listValues(value)
            if (items.size > limits.maxEntries) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.LIST, ConversionLimitKind.ENTRIES)
            val decoded = ArrayList<ResultValue>(items.size)
            items.forEachIndexed { index, child ->
                if (!terminal) decoded += decode(child, expected.element, pointer.index(index), depth + 1)
            }
            return ResultValue.ListValue(decoded)
        }

        private fun decodeScalar(value: Any, kind: ScalarKind, pointer: JsonPointer): ResultValue = when (kind) {
            ScalarKind.STRING -> singleString(value)?.let { string ->
                if (utf8ByteCount(string) > limits.maxStringUtf8Bytes) loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.STRING, ConversionLimitKind.STRING_UTF8_BYTES)
                else if (!reservePayload(utf8ByteCount(string))) loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.STRING, ConversionLimitKind.PAYLOAD_BYTES)
                else ResultValue.StringValue(string)
            } ?: mismatch(pointer, value)
            ScalarKind.INTEGER -> singleLong(value)?.let { number ->
                if (number in Int.MIN_VALUE..Int.MAX_VALUE) ResultValue.IntValue(number.toInt()) else mismatch(pointer, value)
            } ?: mismatch(pointer, value)
            ScalarKind.LONG -> singleLong(value)?.let(ResultValue::LongValue) ?: mismatch(pointer, value)
            ScalarKind.FLOAT -> singleDouble(value)?.let { number ->
                when {
                    !number.isFinite() -> loss(pointer, ConversionReason.NON_FINITE_NUMBER, StructuralType.DOUBLE)
                    number < -Float.MAX_VALUE || number > Float.MAX_VALUE -> mismatch(pointer, value)
                    else -> ResultValue.FloatValue(number.toFloat())
                }
            } ?: mismatch(pointer, value)
            ScalarKind.DOUBLE -> singleDouble(value)?.let { number ->
                if (number.isFinite()) ResultValue.DoubleValue(number) else loss(pointer, ConversionReason.NON_FINITE_NUMBER, StructuralType.DOUBLE)
            } ?: mismatch(pointer, value)
            ScalarKind.BOOLEAN -> singleBoolean(value)?.let(ResultValue::BooleanValue) ?: mismatch(pointer, value)
            ScalarKind.BYTES -> singleBytes(value)?.let { bytes ->
                when {
                    bytes.size > limits.maxByteArrayBytes -> loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.BYTES, ConversionLimitKind.BYTE_ARRAY_BYTES)
                    !reservePayload(bytes.size) -> loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.BYTES, ConversionLimitKind.PAYLOAD_BYTES)
                    else -> ResultValue.BytesValue(bytes)
                }
            } ?: mismatch(pointer, value)
            ScalarKind.UNKNOWN -> loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
        }

        private fun resolve(node: MetadataNode?): MetadataNode? = when (node) {
            is MetadataNode.Reference -> node.resolved
            is MetadataNode.AllOf, is MetadataNode.OneOf, is MetadataNode.Parcelable, is MetadataNode.Unit,
            is MetadataNode.Cycle, is MetadataNode.Truncated, is MetadataNode.Unsupported, null -> null
            else -> node
        }

        private fun reserveNode(pointer: JsonPointer): Boolean {
            if (nodes >= limits.maxNodes) {
                terminal = true
                return false
            }
            nodes++
            return true
        }

        private fun reservePayload(bytes: Int): Boolean {
            if (payloadBytes + bytes > limits.maxPayloadBytes) {
                terminal = true
                return false
            }
            payloadBytes += bytes
            return true
        }

        private fun mismatch(pointer: JsonPointer, value: Any?) = loss(pointer, ConversionReason.SCHEMA_MISMATCH, typeOf(value))
        private fun loss(pointer: JsonPointer, reason: ConversionReason, structuralType: StructuralType? = null, limit: ConversionLimitKind? = null) =
            ResultValue.Loss(pointer, reason, structuralType, limit)

        private fun isObject(value: Any?): Boolean = value is GenericDocument || value is Map<*, *>
        private fun objectValue(value: Any): Any? = when (value) {
            is GenericDocument, is Map<*, *> -> value
            is Array<*> -> value.singleOrNull()?.takeIf(::isObject)
            else -> null
        }
        private fun isList(value: Any?): Boolean = value is Array<*> || value is Iterable<*> || value is LongArray || value is DoubleArray || value is BooleanArray
        private fun propertyNames(value: Any): Set<String> = when (value) {
            is GenericDocument -> value.propertyNames
            is Map<*, *> -> value.keys.filterIsInstance<String>().toSet()
            else -> emptySet()
        }
        private fun property(value: Any, name: String): Any? = when (value) {
            is GenericDocument -> value.getProperty(name)
            is Map<*, *> -> value[name]
            else -> null
        }
        private fun listValues(value: Any): List<Any?> = when (value) {
            is Array<*> -> value.toList()
            is Iterable<*> -> value.toList()
            is LongArray -> value.map(Long::toLong)
            is DoubleArray -> value.map(Double::toDouble)
            is BooleanArray -> value.map { it }
            else -> emptyList()
        }
        private fun singleString(value: Any): String? = when (value) { is String -> value; is Array<*> -> value.singleOrNull() as? String; else -> null }
        private fun singleLong(value: Any): Long? = when (value) { is Long -> value; is LongArray -> value.singleOrNull(); else -> null }
        private fun singleDouble(value: Any): Double? = when (value) { is Double -> value; is DoubleArray -> value.singleOrNull(); else -> null }
        private fun singleBoolean(value: Any): Boolean? = when (value) { is Boolean -> value; is BooleanArray -> value.singleOrNull(); else -> null }
        private fun singleBytes(value: Any): ByteArray? = when (value) {
            is ByteArray -> value
            is Array<*> -> value.singleOrNull() as? ByteArray
            else -> null
        }
        private fun typeOf(value: Any?): StructuralType? = when (value) {
            null -> StructuralType.NULL
            is String, is Array<*> -> StructuralType.STRING
            is Long, is LongArray -> StructuralType.LONG
            is Double, is DoubleArray -> StructuralType.DOUBLE
            is Boolean, is BooleanArray -> StructuralType.BOOLEAN
            is ByteArray -> StructuralType.BYTES
            is GenericDocument, is Map<*, *> -> StructuralType.OBJECT
            is Iterable<*> -> StructuralType.LIST
            else -> null
        }
    }
}
