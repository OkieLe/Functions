package io.github.ole.funcexplorer.forms

import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.contract.EnumValue
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ParameterNode
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.contract.ScalarKind

/** A bounded, public-SDK-only projection of callable input metadata. */
sealed interface PublicMetadataForm {
    data class Unavailable(val reason: String) : PublicMetadataForm

    class Available internal constructor(
        val fields: List<Field>,
        private val root: ObjectShape,
        private val values: Map<String, String>,
    ) : PublicMetadataForm {
        data class Field(val path: String, val label: String, val required: Boolean, val enumValues: List<String>)

        val isValid: Boolean get() = root.toValue(values) != null
        val arguments: PortableValue.Object? get() = root.toValue(values) as? PortableValue.Object

        fun value(path: String): String = values[path].orEmpty()

        fun update(path: String, value: String): Available = Available(fields, root, values + (path to value))
    }

    companion object {
        fun create(metadata: CallableMetadata): PublicMetadataForm {
            if (metadata.parametersTruncation != null) return Unavailable("Parameter metadata was truncated")
            val fields = mutableListOf<Available.Field>()
            val properties = linkedMapOf<String, Shape>()
            metadata.parameters.forEach { parameter ->
                val shape = shapeFor(parameter.node, parameter.required, parameter.name, fields) ?: return Unavailable(
                    "${parameter.name}: ${unavailableReason(parameter.node)}",
                )
                properties[parameter.name] = shape
            }
            return Available(fields, ObjectShape(properties, metadata.parameters.filter(ParameterNode::required).map(ParameterNode::name).toSet()), emptyMap())
        }

        private fun shapeFor(node: MetadataNode, required: Boolean, path: String, fields: MutableList<Available.Field>): Shape? {
            return when (node) {
                is MetadataNode.Scalar -> scalarShape(node, required, path, fields)
                is MetadataNode.Object -> {
                    if (node.propertiesTruncation != null) return null
                    val properties = linkedMapOf<String, Shape>()
                    node.properties.toSortedMap().forEach { (name, child) ->
                        val childPath = "$path.$name"
                        properties[name] = shapeFor(child, name in node.requiredNames, childPath, fields) ?: return null
                    }
                    ObjectShape(properties, node.requiredNames)
                }
                is MetadataNode.Array,
                is MetadataNode.Reference,
                is MetadataNode.AllOf,
                is MetadataNode.OneOf,
                is MetadataNode.Parcelable,
                MetadataNode.Unit,
                is MetadataNode.Cycle,
                is MetadataNode.Truncated,
                is MetadataNode.Unsupported -> null
            }
        }

        private fun scalarShape(
            node: MetadataNode.Scalar,
            required: Boolean,
            path: String,
            fields: MutableList<Available.Field>,
        ): Shape? {
            if (node.kind == ScalarKind.UNKNOWN || node.kind == ScalarKind.BYTES || node.enumValuesTruncation != null) return null
            val enumValues = node.enumValues.map { (it as? EnumValue.Complete)?.value ?: return null }
            if (node.kind != ScalarKind.STRING && enumValues.isNotEmpty()) return null
            fields += Available.Field(path, path.substringAfterLast('.'), required, enumValues)
            return ScalarShape(node, required, path, enumValues)
        }

        private fun unavailableReason(node: MetadataNode): String = when (node) {
            is MetadataNode.Array -> "arrays are unavailable"
            is MetadataNode.Reference -> "references are unavailable"
            is MetadataNode.AllOf, is MetadataNode.OneOf -> "union schemas are unavailable"
            is MetadataNode.Parcelable -> "parcelables are unavailable"
            MetadataNode.Unit -> "unit parameters are unavailable"
            is MetadataNode.Cycle -> "cyclic schemas are unavailable"
            is MetadataNode.Truncated -> "truncated metadata is unavailable"
            is MetadataNode.Unsupported -> "unsupported metadata is unavailable"
            is MetadataNode.Scalar -> "unsupported scalar is unavailable"
            is MetadataNode.Object -> "object metadata is unavailable"
        }
    }
}

internal sealed interface Shape { fun toValue(values: Map<String, String>): PortableValue? }

internal data class ObjectShape(val properties: Map<String, Shape>, val required: Set<String>) : Shape {
    override fun toValue(values: Map<String, String>): PortableValue? {
        val result = linkedMapOf<String, PortableValue>()
        properties.forEach { (name, shape) ->
            val value = shape.toValue(values)
            if (value == null) {
                if (name in required) return null
            } else result[name] = value
        }
        return PortableValue.Object(result)
    }
}

internal data class ScalarShape(
    val node: MetadataNode.Scalar,
    val required: Boolean,
    val path: String,
    val enumValues: List<String>,
) : Shape {
    override fun toValue(values: Map<String, String>): PortableValue? {
        val raw = values[path]?.trim().orEmpty()
        if (raw.isEmpty()) return null
        if (enumValues.isNotEmpty() && raw !in enumValues) return null
        if (node.minLength?.let { raw.length < it } == true || node.maxLength?.let { raw.length > it } == true || node.pattern?.let { !Regex(it).matches(raw) } == true) return null
        return when (node.kind) {
            ScalarKind.STRING -> PortableValue.StringValue(raw)
            ScalarKind.INTEGER -> raw.toIntOrNull()?.let(PortableValue::IntValue)
            ScalarKind.LONG -> raw.toLongOrNull()?.let(PortableValue::LongValue)
            ScalarKind.FLOAT -> raw.toFloatOrNull()?.let(PortableValue::FloatValue)
            ScalarKind.DOUBLE -> raw.toDoubleOrNull()?.let(PortableValue::DoubleValue)
            ScalarKind.BOOLEAN -> raw.toBooleanStrictOrNull()?.let(PortableValue::BooleanValue)
            ScalarKind.BYTES, ScalarKind.UNKNOWN -> null
        }
    }
}
