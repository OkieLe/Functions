package io.github.ole.agentsdk.android.internal

import androidx.appfunctions.metadata.AppFunctionAllOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionOneOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParcelableTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.ParameterNode
import io.github.ole.agentsdk.api.ProviderText
import io.github.ole.agentsdk.api.ResponseNode
import io.github.ole.agentsdk.api.ScalarKind
import io.github.ole.agentsdk.api.TruncationKind

/** Sole conversion boundary from alpha10 metadata to the serializable SDK graph. */
internal class AndroidMetadataNormalizer(
    private val maxDepth: Int = 10,
    private val maxNodes: Int = 256,
    private val maxText: Int = 4_096,
) {
    private var nodes = 0

    fun normalize(source: AppFunctionMetadata, scope: FunctionScope = FunctionScope.GLOBAL): FunctionDescriptor {
        nodes = 0
        val components = source.components.dataTypes
        val metadata = CallableMetadata(
            description = text(source.description),
            schema = source.schema?.let { text("${it.category}/${it.name}@${it.version}") } ?: ProviderText.NotAdvertised,
            deprecated = source.deprecation != null,
            parameters = source.parameters.map { parameter ->
                ParameterNode(parameter.name, parameter.isRequired, normalizeType(parameter.name, parameter.dataType, components), text(parameter.description))
            },
            response = ResponseNode(normalizeType("response", source.response.valueType, components), text(source.response.description)),
            components = components.toSortedMap().mapValues { (name, type) -> normalizeType("components.$name", type, components, active = setOf(name)) },
        )
        return FunctionDescriptor.fromContract(CallableContract(source.packageName, source.id, scope, source.isEnabled, metadata))
    }

    fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>): MetadataNode =
        normalizeType(path, source, components, emptySet(), 0)

    private fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String> = emptySet(), depth: Int = 0): MetadataNode {
        if (depth > maxDepth) return MetadataNode.Truncated(path, TruncationKind.DEPTH_BUDGET)
        if (++nodes > maxNodes) return MetadataNode.Truncated(path, TruncationKind.NODE_BUDGET)
        return when (source) {
            is AppFunctionStringTypeMetadata -> MetadataNode.Scalar(ScalarKind.STRING, source.isNullable, source.enumValues.orEmpty().sorted(), description = text(source.description))
            is AppFunctionIntTypeMetadata -> MetadataNode.Scalar(ScalarKind.INTEGER, source.isNullable, source.enumValues.orEmpty().map(Int::toString).sorted(), description = text(source.description))
            is AppFunctionLongTypeMetadata -> scalar(ScalarKind.LONG, source)
            is AppFunctionFloatTypeMetadata -> scalar(ScalarKind.FLOAT, source)
            is AppFunctionDoubleTypeMetadata -> scalar(ScalarKind.DOUBLE, source)
            is AppFunctionBooleanTypeMetadata -> scalar(ScalarKind.BOOLEAN, source)
            is AppFunctionBytesTypeMetadata -> scalar(ScalarKind.BYTES, source)
            is AppFunctionArrayTypeMetadata -> MetadataNode.Array(normalizeType("$path[]", source.itemType, components, active, depth + 1), source.isNullable, description = text(source.description))
            is AppFunctionObjectTypeMetadata -> MetadataNode.Object(source.properties.toSortedMap().mapValues { (name, child) -> normalizeType("$path.$name", child, components, active, depth + 1) }, source.required.toSortedSet(), source.isNullable, text(source.description))
            is AppFunctionReferenceTypeMetadata -> reference(path, source, components, active, depth)
            is AppFunctionAllOfTypeMetadata -> MetadataNode.AllOf(source.qualifiedName, source.matchAll.mapIndexed { index, child -> normalizeType("$path.allOf[$index]", child, components, active, depth + 1) })
            is AppFunctionOneOfTypeMetadata -> MetadataNode.OneOf(source.qualifiedName, source.matchOneOf.mapIndexed { index, child -> normalizeType("$path.oneOf[$index]", child, components, active, depth + 1) })
            is AppFunctionParcelableTypeMetadata -> MetadataNode.Parcelable(source.qualifiedName)
            is AppFunctionUnitTypeMetadata -> MetadataNode.Unit
            else -> MetadataNode.Unsupported(path, source::class.java.name.take(160))
        }
    }

    private fun reference(path: String, source: AppFunctionReferenceTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode {
        val name = source.referenceDataType
        if (name in active) return MetadataNode.Reference(name, MetadataNode.Cycle("$path.\$ref[$name]"), source.isNullable)
        val resolved = components[name]?.let { normalizeType("$path.\$ref[$name]", it, components, active + name, depth + 1) }
        return MetadataNode.Reference(name, resolved ?: MetadataNode.Unsupported(path, "unknown-reference"), source.isNullable)
    }

    private fun scalar(kind: ScalarKind, source: AppFunctionDataTypeMetadata) = MetadataNode.Scalar(kind, source.isNullable, description = text(source.description))
    private fun text(value: String?): ProviderText = when {
        value.isNullOrBlank() -> ProviderText.NotAdvertised
        value.length <= maxText -> ProviderText.Value(value)
        else -> ProviderText.Truncated(value.length, value.take(maxText))
    }
}
