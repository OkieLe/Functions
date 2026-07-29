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
import io.github.ole.agentsdk.api.CollectionBudgetKind
import io.github.ole.agentsdk.api.CollectionTruncation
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
    private val maxParameters: Int = 64,
    private val maxProperties: Int = 64,
    private val maxComponents: Int = 64,
    private val maxEnumValues: Int = 64,
    private val maxCompositionChildren: Int = 64,
) {
    private var nodes = 0

    fun normalize(source: AppFunctionMetadata, scope: FunctionScope = FunctionScope.GLOBAL): FunctionDescriptor {
        nodes = 0
        val components = source.components.dataTypes
        val parameterEntries = source.parameters.sortedBy { it.name }
        val retainedParameters = parameterEntries.take(maxParameters)
        val componentEntries = components.toSortedMap().entries.toList()
        val retainedComponents = componentEntries.take(maxComponents)
        val metadata = CallableMetadata(
            description = text(source.description),
            schema = source.schema?.let { text("${it.category}/${it.name}@${it.version}") } ?: ProviderText.NotAdvertised,
            deprecated = source.deprecation != null,
            parameters = retainedParameters.map { parameter ->
                ParameterNode(parameter.name, parameter.isRequired, normalizeType(parameter.name, parameter.dataType, components), text(parameter.description))
            },
            parametersTruncation = collectionMarker("parameters", CollectionBudgetKind.PARAMETERS, parameterEntries.size - retainedParameters.size),
            response = ResponseNode(normalizeType("response", source.response.valueType, components), text(source.response.description)),
            components = retainedComponents.associate { (name, type) -> name to normalizeType("components.$name", type, components, active = setOf(name)) },
            componentsTruncation = collectionMarker("components", CollectionBudgetKind.COMPONENTS, componentEntries.size - retainedComponents.size),
        )
        return FunctionDescriptor.fromContract(CallableContract(source.packageName, source.id, scope, source.isEnabled, metadata))
    }

    fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>): MetadataNode =
        normalizeType(path, source, components, emptySet(), 0)

    private fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String> = emptySet(), depth: Int = 0): MetadataNode {
        if (depth > maxDepth) return truncation(path, TruncationKind.DEPTH_BUDGET)
        if (!reserveNode()) return truncation(path, TruncationKind.NODE_BUDGET)
        return when (source) {
            is AppFunctionStringTypeMetadata -> scalarWithEnum(ScalarKind.STRING, source.isNullable, source.enumValues.orEmpty(), path, source.description)
            is AppFunctionIntTypeMetadata -> scalarWithEnum(ScalarKind.INTEGER, source.isNullable, source.enumValues.orEmpty().map(Int::toString), path, source.description)
            is AppFunctionLongTypeMetadata -> scalar(ScalarKind.LONG, source)
            is AppFunctionFloatTypeMetadata -> scalar(ScalarKind.FLOAT, source)
            is AppFunctionDoubleTypeMetadata -> scalar(ScalarKind.DOUBLE, source)
            is AppFunctionBooleanTypeMetadata -> scalar(ScalarKind.BOOLEAN, source)
            is AppFunctionBytesTypeMetadata -> scalar(ScalarKind.BYTES, source)
            is AppFunctionArrayTypeMetadata -> MetadataNode.Array(normalizeType("$path[]", source.itemType, components, active, depth + 1), source.isNullable, description = text(source.description))
            is AppFunctionObjectTypeMetadata -> objectNode(path, source, components, active, depth)
            is AppFunctionReferenceTypeMetadata -> reference(path, source, components, active, depth)
            is AppFunctionAllOfTypeMetadata -> MetadataNode.AllOf(source.qualifiedName, normalizeChildren("$path.allOf", source.matchAll, components, active, depth), collectionMarker("$path.allOf", CollectionBudgetKind.ALL_OF_CHILDREN, source.matchAll.size - maxCompositionChildren))
            is AppFunctionOneOfTypeMetadata -> MetadataNode.OneOf(source.qualifiedName, normalizeChildren("$path.oneOf", source.matchOneOf, components, active, depth), collectionMarker("$path.oneOf", CollectionBudgetKind.ONE_OF_CHILDREN, source.matchOneOf.size - maxCompositionChildren))
            is AppFunctionParcelableTypeMetadata -> MetadataNode.Parcelable(source.qualifiedName)
            is AppFunctionUnitTypeMetadata -> MetadataNode.Unit
            else -> MetadataNode.Unsupported(path, source::class.java.name.take(160))
        }
    }

    private fun objectNode(path: String, source: AppFunctionObjectTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode.Object {
        val entries = source.properties.toSortedMap().entries.toList()
        val retained = entries.take(maxProperties)
        return MetadataNode.Object(
            properties = retained.associate { (name, child) -> name to normalizeType("$path.$name", child, components, active, depth + 1) },
            requiredNames = source.required.filter { it in retained.map { entry -> entry.key } }.toSortedSet(),
            nullable = source.isNullable,
            description = text(source.description),
            propertiesTruncation = collectionMarker(path, CollectionBudgetKind.OBJECT_PROPERTIES, entries.size - retained.size),
        )
    }

    private fun normalizeChildren(path: String, children: List<AppFunctionDataTypeMetadata>, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): List<MetadataNode> =
        children.take(maxCompositionChildren).mapIndexed { index, child -> normalizeType("$path[$index]", child, components, active, depth + 1) }

    private fun scalarWithEnum(kind: ScalarKind, nullable: Boolean, values: Collection<String>, path: String, description: String): MetadataNode.Scalar {
        val ordered = values.sorted()
        val retained = ordered.take(maxEnumValues).map { it.take(maxText) }
        return MetadataNode.Scalar(kind, nullable, retained, description = text(description), enumValuesTruncation = collectionMarker("$path.enum", CollectionBudgetKind.ENUM_VALUES, ordered.size - retained.size))
    }

    private fun reference(path: String, source: AppFunctionReferenceTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode {
        val name = source.referenceDataType
        if (name in active) return MetadataNode.Reference(name, MetadataNode.Cycle("$path.\$ref[$name]"), source.isNullable)
        val resolved = components[name]?.let { normalizeType("$path.\$ref[$name]", it, components, active + name, depth + 1) }
        return MetadataNode.Reference(name, resolved ?: MetadataNode.Unsupported(path, "unknown-reference"), source.isNullable)
    }

    private fun scalar(kind: ScalarKind, source: AppFunctionDataTypeMetadata) = MetadataNode.Scalar(kind, source.isNullable, description = text(source.description))
    private fun reserveNode(): Boolean = if (nodes < maxNodes - 1) { nodes++; true } else false
    private fun truncation(path: String, kind: TruncationKind): MetadataNode.Truncated {
        if (nodes < maxNodes) nodes++
        return MetadataNode.Truncated(path, kind)
    }
    private fun collectionMarker(path: String, kind: CollectionBudgetKind, omitted: Int): CollectionTruncation? =
        if (omitted > 0) CollectionTruncation(path, kind, omitted) else null
    private fun text(value: String?): ProviderText = when {
        value.isNullOrBlank() -> ProviderText.NotAdvertised
        value.length <= maxText -> ProviderText.Value(value)
        else -> ProviderText.Truncated(value.length, value.take(maxText))
    }
}
