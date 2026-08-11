package io.github.ole.functions.api.contract

import io.github.ole.functions.api.discovery.FunctionIdentity
import io.github.ole.functions.api.discovery.FunctionScope
import kotlinx.serialization.Serializable

/** Bounded provider-facing text; adapters never expose unbounded provider strings. */
@Serializable
sealed interface ProviderText {
    @Serializable
    data object NotAdvertised : ProviderText

    @Serializable
    data class Value(val text: String) : ProviderText {
        init { require(text.isNotBlank() && text.length <= 4_096) { "Provider text must be bounded" } }
    }

    @Serializable
    data class Truncated(val originalLength: Int, val retainedText: String) : ProviderText {
        init {
            require(originalLength > retainedText.length)
            require(retainedText.length <= 4_096)
        }
    }

    /** Bounded evidence that nonblank provider text was encountered after output capacity was exhausted. */
    @Serializable
    data class Exhausted(val originalLength: Int, val sha256: String) : ProviderText {
        init {
            require(originalLength > 0) { "Exhausted provider text must retain its original length" }
            require(sha256.matches(Regex("[0-9a-f]{64}"))) { "Exhausted provider text digest must be lowercase SHA-256" }
        }
    }
}

@Serializable
enum class ScalarKind { STRING, INTEGER, LONG, FLOAT, DOUBLE, BOOLEAN, BYTES, UNKNOWN }

@Serializable
enum class TruncationKind { DEPTH_BUDGET, NODE_BUDGET, TEXT_BUDGET }

@Serializable
enum class CollectionBudgetKind { PARAMETERS, OBJECT_PROPERTIES, COMPONENTS, ENUM_VALUES, ALL_OF_CHILDREN, ONE_OF_CHILDREN }

/** A scalar enum member, preserving cryptographic identity when provider text is oversized. */
@Serializable
sealed interface EnumValue {
    @Serializable
    data class Complete(val value: String) : EnumValue

    @Serializable
    data class Truncated(
        val retainedPrefix: String,
        val originalLength: Int,
        val sha256: String,
    ) : EnumValue {
        init {
            require(originalLength > retainedPrefix.length)
            require(sha256.matches(Regex("[0-9a-f]{64}"))) { "Enum digest must be a lowercase SHA-256 digest" }
        }
    }
}

/** Evidence that a canonicalized provider collection was bounded before publication. */
@Serializable
data class CollectionTruncation(
    val path: String,
    val kind: CollectionBudgetKind,
    val omittedCount: Int,
) {
    init {
        require(path.isNotBlank() && path.length <= 512)
        require(omittedCount > 0)
    }
}

/** Normalized portable schema tree. Loss and unfamiliar platform shapes remain observable. */
@Serializable
sealed interface MetadataNode {
    @Serializable
    data class Scalar(
        val kind: ScalarKind,
        val nullable: Boolean = false,
        val enumValues: List<EnumValue> = emptyList(),
        val minimum: String? = null,
        val maximum: String? = null,
        val minLength: Int? = null,
        val maxLength: Int? = null,
        val pattern: String? = null,
        val description: ProviderText = ProviderText.NotAdvertised,
        val enumValuesTruncation: CollectionTruncation? = null,
    ) : MetadataNode

    @Serializable
    data class Array(
        val element: MetadataNode,
        val nullable: Boolean = false,
        val minItems: Int? = null,
        val maxItems: Int? = null,
        val description: ProviderText = ProviderText.NotAdvertised,
    ) : MetadataNode

    @Serializable
    data class Object(
        val properties: Map<String, MetadataNode>,
        val requiredNames: Set<String> = emptySet(),
        val nullable: Boolean = false,
        val description: ProviderText = ProviderText.NotAdvertised,
        val propertiesTruncation: CollectionTruncation? = null,
    ) : MetadataNode {
        init { require(requiredNames.all(properties::containsKey)) { "Required names must be properties" } }
    }

    @Serializable
    data class Reference(
        val name: String,
        val resolved: MetadataNode? = null,
        val nullable: Boolean = false,
    ) : MetadataNode {
        init { require(name.isNotBlank()) }
    }

    @Serializable
    data class AllOf(
        val identity: String? = null,
        val children: List<MetadataNode>,
        val childrenTruncation: CollectionTruncation? = null,
    ) : MetadataNode

    @Serializable
    data class OneOf(
        val identity: String? = null,
        val children: List<MetadataNode>,
        val childrenTruncation: CollectionTruncation? = null,
    ) : MetadataNode

    @Serializable
    data class Parcelable(val className: String) : MetadataNode {
        init { require(className.isNotBlank()) }
    }

    @Serializable
    data object Unit : MetadataNode

    @Serializable
    data class Cycle(val path: String) : MetadataNode {
        init { require(path.isNotBlank() && path.length <= 512) }
    }

    @Serializable
    data class Truncated(val path: String, val kind: TruncationKind, val omittedCount: Int = 1) : MetadataNode {
        init { require(path.isNotBlank() && path.length <= 512 && omittedCount > 0) }
    }

    @Serializable
    data class Unsupported(val path: String, val category: String) : MetadataNode {
        init { require(path.isNotBlank() && path.length <= 512 && category.isNotBlank() && category.length <= 160) }
    }
}

@Serializable
data class ParameterNode(
    val name: String,
    val required: Boolean,
    val node: MetadataNode,
    val description: ProviderText = ProviderText.NotAdvertised,
) {
    init { require(name.isNotBlank()) }
}

@Serializable
data class ResponseNode(
    val node: MetadataNode,
    val description: ProviderText = ProviderText.NotAdvertised,
)

/** Full normalized callable detail that is included in the selection fingerprint. */
@Serializable
data class CallableMetadata(
    val description: ProviderText = ProviderText.NotAdvertised,
    val schema: ProviderText = ProviderText.NotAdvertised,
    val deprecated: Boolean = false,
    val parameters: List<ParameterNode> = emptyList(),
    val parametersTruncation: CollectionTruncation? = null,
    val response: ResponseNode? = null,
    val components: Map<String, MetadataNode> = emptyMap(),
    val componentsTruncation: CollectionTruncation? = null,
) {
    init { require(parameters.map(ParameterNode::name).distinct().size == parameters.size) { "Parameter names must be unique" } }
}

/** Input to canonical fingerprinting, deliberately excluding display-only application metadata. */
@Serializable
data class CallableContract(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val enabledAtDiscovery: Boolean,
    val metadata: CallableMetadata,
) {
    init { FunctionIdentity(packageName, functionId) }
}
