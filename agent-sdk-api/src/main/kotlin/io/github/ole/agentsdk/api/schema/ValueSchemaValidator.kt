package io.github.ole.agentsdk.api.schema

import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import io.github.ole.agentsdk.api.value.ConversionLimitKind
import io.github.ole.agentsdk.api.value.ConversionLimits
import io.github.ole.agentsdk.api.value.ConversionReason
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.value.StructuralType
import io.github.ole.agentsdk.api.value.utf8ByteCount
import kotlinx.serialization.Serializable

/** Closed, transport-free outcome of validating canonical arguments against callable metadata. */
@Serializable
sealed interface ArgumentPreflightResult {
    @Serializable data object Accepted : ArgumentPreflightResult
    @Serializable data class Rejected(val diagnostic: ConversionDiagnostic) : ArgumentPreflightResult

    /** The client cannot associate this public selection with descriptor metadata. */
    @Serializable data object Unavailable : ArgumentPreflightResult
}

/**
 * Deterministic request gate shared by hosts and Android adapters. It deliberately returns no
 * transport object: a successful preflight is only a statement about the portable contract.
 */
object ValueSchemaValidator {
    fun validate(
        metadata: CallableMetadata,
        arguments: PortableValue.Object,
        limits: ConversionLimits = ConversionLimits.V1,
    ): ArgumentPreflightResult {
        if (metadata.parametersTruncation != null || metadata.componentsTruncation != null) {
            return rejected(JsonPointer.root, ConversionReason.UNSUPPORTED_VALUE)
        }
        val budget = Budget(limits)
        budget.reserveNode(JsonPointer.root, StructuralType.OBJECT, 0)?.let { return it }
        return validateObject(
            properties = metadata.parameters.associateBy(ParameterNode::name) { it.node },
            required = metadata.parameters.filter(ParameterNode::required).map(ParameterNode::name).toSet(),
            fields = arguments.fields,
            pointer = JsonPointer.root,
            budget = budget,
            components = metadata.components,
            depth = 0,
            references = emptySet(),
        ) ?: ArgumentPreflightResult.Accepted
    }

    private fun validateNode(
        node: MetadataNode,
        value: PortableValue,
        pointer: JsonPointer,
        budget: Budget,
        components: Map<String, MetadataNode>,
        depth: Int,
        references: Set<String>,
    ): ArgumentPreflightResult.Rejected? {
        budget.reserveNode(pointer, value.structuralType(), depth)?.let { return it }
        when (node) {
            is MetadataNode.Reference -> {
                if (value == PortableValue.Null && node.nullable) return null
                if (node.name in references) return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, value.structuralType())
                val target = components[node.name] ?: return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, value.structuralType())
                return validateNode(target, value, pointer, budget, components, depth, references + node.name)
            }
            is MetadataNode.AllOf,
            is MetadataNode.OneOf,
            is MetadataNode.Parcelable,
            MetadataNode.Unit,
            is MetadataNode.Cycle,
            is MetadataNode.Truncated,
            is MetadataNode.Unsupported -> return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, value.structuralType())
            is MetadataNode.Scalar -> {
                if (value == PortableValue.Null) {
                    return if (node.nullable) null else rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.NULL)
                }
                return validateScalar(node, value, pointer, budget)
            }
            is MetadataNode.Array -> {
                if (value == PortableValue.Null) {
                    return if (node.nullable) null else rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.NULL)
                }
                if (value !is PortableValue.ListValue) return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, value.structuralType())
                if (!validRange(node.minItems, node.maxItems) ||
                    (node.minItems != null && value.values.size < node.minItems) ||
                    (node.maxItems != null && value.values.size > node.maxItems)
                ) return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.LIST)
                value.values.forEachIndexed { index, child ->
                    budget.reserveEntry(pointer.index(index), child.structuralType())?.let { return it }
                    validateNode(node.element, child, pointer.index(index), budget, components, depth + 1, references)?.let { return it }
                }
                return null
            }
            is MetadataNode.Object -> {
                if (value == PortableValue.Null) {
                    return if (node.nullable) null else rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.NULL)
                }
                if (value !is PortableValue.Object) return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, value.structuralType())
                if (node.propertiesTruncation != null) return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, StructuralType.OBJECT)
                return validateObject(node.properties, node.requiredNames, value.fields, pointer, budget, components, depth, references)
            }
        }
    }

    private fun validateObject(
        properties: Map<String, MetadataNode>,
        required: Set<String>,
        fields: Map<String, PortableValue>,
        pointer: JsonPointer,
        budget: Budget,
        components: Map<String, MetadataNode>,
        depth: Int,
        references: Set<String>,
    ): ArgumentPreflightResult.Rejected? {
        if (required.any { it !in properties }) return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, StructuralType.OBJECT)
        (properties.keys + fields.keys).sorted().forEach { key ->
            val childPointer = pointer.child(key)
            val schema = properties[key]
            val value = fields[key]
            if (value != null) {
                if (utf8ByteCount(key) > budget.limits.maxKeyUtf8Bytes) {
                    return rejected(childPointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.OBJECT, ConversionLimitKind.KEY_UTF8_BYTES)
                }
                budget.reservePayload(utf8ByteCount(key), childPointer, StructuralType.OBJECT)?.let { return it }
            }
            if (schema == null) return rejected(childPointer, ConversionReason.SCHEMA_MISMATCH, value?.structuralType())
            if (value == null) {
                if (key in required) return rejected(childPointer, ConversionReason.SCHEMA_MISMATCH)
            } else {
                budget.reserveEntry(childPointer, value.structuralType())?.let { return it }
                validateNode(schema, value, childPointer, budget, components, depth + 1, references)?.let { return it }
            }
        }
        return null
    }

    private fun validateScalar(
        node: MetadataNode.Scalar,
        value: PortableValue,
        pointer: JsonPointer,
        budget: Budget,
    ): ArgumentPreflightResult.Rejected? {
        if (!node.matches(value)) return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, value.structuralType())
        if ((value is PortableValue.FloatValue && !value.value.isFinite()) ||
            (value is PortableValue.DoubleValue && !value.value.isFinite())
        ) return rejected(pointer, ConversionReason.NON_FINITE_NUMBER, value.structuralType())
        if (!validConstraints(node)) return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, value.structuralType())
        when (numericBounds(node, value)) {
            NumericBounds.INVALID -> return rejected(pointer, ConversionReason.UNSUPPORTED_VALUE, value.structuralType())
            NumericBounds.OUTSIDE -> return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, value.structuralType())
            NumericBounds.NOT_APPLICABLE,
            NumericBounds.WITHIN -> Unit
        }
        when (value) {
            is PortableValue.StringValue -> {
                val bytes = utf8ByteCount(value.value)
                if (bytes > budget.limits.maxStringUtf8Bytes) return rejected(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.STRING, ConversionLimitKind.STRING_UTF8_BYTES)
                budget.reservePayload(bytes, pointer, StructuralType.STRING)?.let { return it }
                if ((node.minLength != null && value.value.length < node.minLength) ||
                    (node.maxLength != null && value.value.length > node.maxLength) ||
                    (node.pattern != null && !Regex(node.pattern).matches(value.value))
                ) return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.STRING)
                val completeEnumValues = node.enumValues.filterIsInstance<EnumValue.Complete>()
                if (node.enumValues.isNotEmpty() &&
                    (completeEnumValues.size != node.enumValues.size || completeEnumValues.none { it.value == value.value })
                ) {
                    return rejected(pointer, ConversionReason.SCHEMA_MISMATCH, StructuralType.STRING)
                }
            }
            is PortableValue.BytesValue -> {
                val bytes = value.value.size
                if (bytes > budget.limits.maxByteArrayBytes) return rejected(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.BYTES, ConversionLimitKind.BYTE_ARRAY_BYTES)
                budget.reservePayload(bytes, pointer, StructuralType.BYTES)?.let { return it }
            }
            else -> Unit
        }
        return null
    }

    private fun MetadataNode.Scalar.matches(value: PortableValue): Boolean = when (kind) {
        ScalarKind.STRING -> value is PortableValue.StringValue
        ScalarKind.INTEGER -> value is PortableValue.IntValue
        ScalarKind.LONG -> value is PortableValue.LongValue
        ScalarKind.FLOAT -> value is PortableValue.FloatValue
        ScalarKind.DOUBLE -> value is PortableValue.DoubleValue
        ScalarKind.BOOLEAN -> value is PortableValue.BooleanValue
        ScalarKind.BYTES -> value is PortableValue.BytesValue
        ScalarKind.UNKNOWN -> false
    }

    private fun validConstraints(node: MetadataNode.Scalar): Boolean {
        if (!validRange(node.minLength, node.maxLength)) return false
        if (node.pattern != null && runCatching { Regex(node.pattern) }.isFailure) return false
        val min = node.minimum?.toDoubleOrNull()
        val max = node.maximum?.toDoubleOrNull()
        return !(node.minimum != null && min == null) && !(node.maximum != null && max == null) &&
            !(min != null && max != null && min > max)
    }

    private fun numericBounds(node: MetadataNode.Scalar, value: PortableValue): NumericBounds {
        if (node.minimum == null && node.maximum == null) return NumericBounds.NOT_APPLICABLE
        return when (value) {
            is PortableValue.IntValue -> boundsForLong(value.value.toLong(), node)
            is PortableValue.LongValue -> boundsForLong(value.value, node)
            is PortableValue.FloatValue -> boundsForDouble(value.value.toDouble(), node)
            is PortableValue.DoubleValue -> boundsForDouble(value.value, node)
            else -> NumericBounds.INVALID
        }
    }

    private fun boundsForLong(value: Long, node: MetadataNode.Scalar): NumericBounds {
        val minimum = node.minimum?.toLongOrNull() ?: if (node.minimum == null) null else return NumericBounds.INVALID
        val maximum = node.maximum?.toLongOrNull() ?: if (node.maximum == null) null else return NumericBounds.INVALID
        return when {
        minimum != null && value < minimum -> NumericBounds.OUTSIDE
        maximum != null && value > maximum -> NumericBounds.OUTSIDE
        else -> NumericBounds.WITHIN
        }
    }

    private fun boundsForDouble(value: Double, node: MetadataNode.Scalar): NumericBounds {
        val minimum = node.minimum?.toDoubleOrNull() ?: if (node.minimum == null) null else return NumericBounds.INVALID
        val maximum = node.maximum?.toDoubleOrNull() ?: if (node.maximum == null) null else return NumericBounds.INVALID
        return when {
        minimum != null && value < minimum -> NumericBounds.OUTSIDE
        maximum != null && value > maximum -> NumericBounds.OUTSIDE
        else -> NumericBounds.WITHIN
        }
    }

    private fun validRange(minimum: Int?, maximum: Int?): Boolean =
        (minimum == null || minimum >= 0) && (maximum == null || maximum >= 0) &&
            (minimum == null || maximum == null || minimum <= maximum)

    private fun rejected(
        pointer: JsonPointer,
        reason: ConversionReason,
        type: StructuralType? = null,
        limit: ConversionLimitKind? = null,
    ) = ArgumentPreflightResult.Rejected(ConversionDiagnostic(pointer, reason, type, limit))

    private class Budget(val limits: ConversionLimits) {
        private var nodes = 0
        private var entries = 0
        private var payload = 0

        fun reserveNode(pointer: JsonPointer, type: StructuralType, depth: Int): ArgumentPreflightResult.Rejected? {
            if (depth > limits.maxDepth) return rejected(pointer, ConversionReason.LIMIT_EXCEEDED, type, ConversionLimitKind.DEPTH)
            if (++nodes > limits.maxNodes) return rejected(pointer, ConversionReason.LIMIT_EXCEEDED, type, ConversionLimitKind.NODES)
            return null
        }

        fun reserveEntry(pointer: JsonPointer, type: StructuralType): ArgumentPreflightResult.Rejected? =
            if (++entries > limits.maxEntries) rejected(pointer, ConversionReason.LIMIT_EXCEEDED, type, ConversionLimitKind.ENTRIES) else null

        fun reservePayload(bytes: Int, pointer: JsonPointer, type: StructuralType): ArgumentPreflightResult.Rejected? {
            if (payload + bytes > limits.maxPayloadBytes) return rejected(pointer, ConversionReason.LIMIT_EXCEEDED, type, ConversionLimitKind.PAYLOAD_BYTES)
            payload += bytes
            return null
        }
    }

    private enum class NumericBounds { NOT_APPLICABLE, WITHIN, OUTSIDE, INVALID }
}

private fun PortableValue.structuralType(): StructuralType = when (this) {
    PortableValue.Null -> StructuralType.NULL
    is PortableValue.StringValue -> StructuralType.STRING
    is PortableValue.IntValue -> StructuralType.INT
    is PortableValue.LongValue -> StructuralType.LONG
    is PortableValue.FloatValue -> StructuralType.FLOAT
    is PortableValue.DoubleValue -> StructuralType.DOUBLE
    is PortableValue.BooleanValue -> StructuralType.BOOLEAN
    is PortableValue.BytesValue -> StructuralType.BYTES
    is PortableValue.ListValue -> StructuralType.LIST
    is PortableValue.Object -> StructuralType.OBJECT
}
