package io.github.ole.functions.android.internal.discovery

import android.content.Context
import android.os.Build
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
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
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.contract.CollectionBudgetKind
import io.github.ole.functions.api.contract.CollectionTruncation
import io.github.ole.functions.android.internal.discovery.DiscoveryResult
import io.github.ole.functions.api.contract.EnumValue
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionIdentity
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.discovery.PackageSnapshot
import io.github.ole.functions.api.contract.ParameterNode
import io.github.ole.functions.api.contract.ProviderText
import io.github.ole.functions.api.discovery.RejectedFunction
import io.github.ole.functions.api.discovery.RejectionCategory
import io.github.ole.functions.api.contract.ResponseNode
import io.github.ole.functions.api.contract.ScalarKind
import io.github.ole.functions.api.contract.TruncationKind
import io.github.ole.functions.api.discovery.isValidPackageName
import java.util.IdentityHashMap
import java.util.PriorityQueue
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException

/** Production adapter for Android metadata acquisition and snapshot shaping. */
internal object AndroidDiscoveryTransport {
    suspend fun discover(context: Context, packageName: String): AndroidDiscoveryAttempt {
        val normalizer = AndroidMetadataNormalizer()
        if (!isValidPackageName(packageName)) return failed(DiscoveryResult.InvalidPackage("Package name is invalid"))
        val manager = AppFunctionManager.getInstance(context) ?: return failed(DiscoveryResult.UnsupportedPlatform("App Functions discovery is unsupported"))
        when (AndroidDiscoveryPlatformSupport.packageEvidence(context, packageName)) {
            PackageEvidence.ConfirmedAbsent -> return failed(DiscoveryResult.PackageNotFound("Package is not installed"))
            PackageEvidence.ConfirmedVisibilityRestricted -> return failed(DiscoveryResult.VisibilityRestricted("Package visibility is restricted"))
            PackageEvidence.AmbiguousUnavailable -> return failed(DiscoveryResult.PackageUnavailable("Package availability cannot be determined"))
            PackageEvidence.ConfirmedPresent -> Unit
        }
        return try {
            val raw = manager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName))).filter { it.packageName == packageName }
            val scopeGroups = AndroidDiscoveryPlatformSupport.platformScopes(context, packageName).mapValues { (_, values) -> values.distinct() }
            val rawGroups = raw.groupBy { it.packageName to it.id }
            val rejected = mutableListOf<RejectedFunction>()
            val identities = if (Build.VERSION.SDK_INT >= 37) rawGroups.keys.union(scopeGroups.keys) else rawGroups.keys
            val rawMetadata = IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>()
            val descriptors = identities.sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second }).mapNotNull { identity ->
                val functions = rawGroups[identity].orEmpty()
                val scopes = scopeGroups[identity].orEmpty()
                if (functions.size != 1) {
                    rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY, if (functions.isEmpty()) "Platform scope has no metadata counterpart" else "Duplicate function identity")
                    return@mapNotNull null
                }
                val scope = if (Build.VERSION.SDK_INT >= 37) {
                    if (scopes.size != 1) {
                        rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), RejectionCategory.PLATFORM_MISMATCH, if (scopes.isEmpty()) "Platform scope counterpart is missing" else "Platform scope reconciliation is ambiguous")
                        return@mapNotNull null
                    }
                    scopes.single()
                } else FunctionScope.GLOBAL
                val function = functions.single()
                (normalizer.normalize(function, scope) ?: FunctionDescriptor.fromContract(function.let { CallableContract(it.packageName, it.id, scope, it.isEnabled, CallableMetadata()) })).also {
                    rawMetadata[it] = function
                }
            }
            val snapshot = PackageSnapshot.create(packageName, descriptors, rejected)
            AndroidDiscoveryAttempt.Discovered(snapshot, rawMetadata)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            failed(DiscoveryFailureMapper.map(error))
        }
    }

    private fun failed(result: DiscoveryResult): AndroidDiscoveryAttempt.Failed =
        AndroidDiscoveryAttempt.Failed(result)

}

/** Converts Android metadata into the portable discovery contract behind an internal seam. */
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
    private lateinit var budget: OutputBudget

    fun normalize(source: AppFunctionMetadata, scope: FunctionScope = FunctionScope.GLOBAL): FunctionDescriptor {
        budget = OutputBudget(maxNodes)
        val components = source.components.dataTypes
        val parameterEntries = retainSorted(source.parameters, maxParameters, compareBy { it.name })
        val componentEntries = retainSorted(components.entries, maxComponents, compareBy { it.key })
        val metadata = CallableMetadata(
            description = text(source.description),
            schema = source.schema?.let { text("${it.category}/${it.name}@${it.version}") } ?: ProviderText.NotAdvertised,
            deprecated = source.deprecation != null,
            parameters = parameterEntries.values.mapNotNull { parameter ->
                normalizeType(parameter.name, parameter.dataType, components, emptySet(), 0)?.let {
                    ParameterNode(parameter.name, parameter.isRequired, it, text(parameter.description))
                }
            },
            parametersTruncation = if (budget.terminalEmitted) null else collectionMarker("parameters", CollectionBudgetKind.PARAMETERS, parameterEntries.omitted),
            response = if (budget.terminalEmitted) null else normalizeType("response", source.response.valueType, components, emptySet(), 0)?.let {
                ResponseNode(it, text(source.response.description))
            },
            components = if (budget.terminalEmitted) emptyMap() else buildMap {
                for ((name, type) in componentEntries.values) {
                    val node = normalizeType("components.$name", type, components, active = setOf(name)) ?: break
                    put(name, node)
                    if (budget.terminalEmitted) break
                }
            },
            componentsTruncation = if (budget.terminalEmitted) null else collectionMarker("components", CollectionBudgetKind.COMPONENTS, componentEntries.omitted),
        )
        return FunctionDescriptor.fromContract(CallableContract(source.packageName, source.id, scope, source.isEnabled, metadata))
    }

    fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>): MetadataNode {
        budget = OutputBudget(maxNodes)
        return normalizeType(path, source, components, emptySet(), 0) ?: MetadataNode.Truncated(path, TruncationKind.NODE_BUDGET)
    }

    private fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String> = emptySet(), depth: Int = 0): MetadataNode? {
        if (budget.terminalEmitted) return null
        if (depth > maxDepth) return budget.terminal(path, TruncationKind.DEPTH_BUDGET)
        if (!budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        return when (source) {
            is AppFunctionStringTypeMetadata -> scalarWithEnum(ScalarKind.STRING, source.isNullable, source.enumValues.orEmpty(), path, source.description)
            is AppFunctionIntTypeMetadata -> scalarWithEnum(ScalarKind.INTEGER, source.isNullable, source.enumValues.orEmpty().map(Int::toString), path, source.description)
            is AppFunctionLongTypeMetadata -> scalar(ScalarKind.LONG, source)
            is AppFunctionFloatTypeMetadata -> scalar(ScalarKind.FLOAT, source)
            is AppFunctionDoubleTypeMetadata -> scalar(ScalarKind.DOUBLE, source)
            is AppFunctionBooleanTypeMetadata -> scalar(ScalarKind.BOOLEAN, source)
            is AppFunctionBytesTypeMetadata -> scalar(ScalarKind.BYTES, source)
            is AppFunctionArrayTypeMetadata -> normalizeType("$path[]", source.itemType, components, active, depth + 1)?.let {
                MetadataNode.Array(it, source.isNullable, description = text(source.description))
            }
            is AppFunctionObjectTypeMetadata -> objectNode(path, source, components, active, depth)
            is AppFunctionReferenceTypeMetadata -> reference(path, source, components, active, depth)
            is AppFunctionAllOfTypeMetadata -> allOfNode(path, source, components, active, depth)
            is AppFunctionOneOfTypeMetadata -> oneOfNode(path, source, components, active, depth)
            is AppFunctionParcelableTypeMetadata -> MetadataNode.Parcelable(source.qualifiedName)
            is AppFunctionUnitTypeMetadata -> MetadataNode.Unit
            else -> if (budget.reserve()) MetadataNode.Unsupported(path, source::class.java.name.take(160))
            else budget.terminal(path, TruncationKind.NODE_BUDGET)
        }
    }

    private fun objectNode(path: String, source: AppFunctionObjectTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val entries = retainSorted(source.properties.entries, maxProperties, compareBy { it.key })
        val truncation = collectionMarker(path, CollectionBudgetKind.OBJECT_PROPERTIES, entries.omitted)
        if (entries.omitted > 0 && truncation == null) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        val properties = buildMap {
            for ((name, child) in entries.values) {
                val node = normalizeType("$path.$name", child, components, active, depth + 1) ?: break
                put(name, node)
                if (budget.terminalEmitted) break
            }
        }
        return MetadataNode.Object(
            properties = properties,
            requiredNames = source.required.filter { it in properties }.toSortedSet(),
            nullable = source.isNullable,
            description = text(source.description),
            propertiesTruncation = truncation,
        )
    }

    private fun normalizeChildren(path: String, children: List<AppFunctionDataTypeMetadata>, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): Retained<MetadataNode> {
        val retained = retainFirst(children, maxCompositionChildren)
        val normalized = buildList {
            for ((index, child) in retained.values.withIndex()) {
                val node = normalizeType("$path[$index]", child, components, active, depth + 1) ?: break
                add(node)
                if (budget.terminalEmitted) break
            }
        }
        return Retained(normalized, retained.omitted)
    }

    private fun allOfNode(path: String, source: AppFunctionAllOfTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val children = normalizeChildren("$path.allOf", source.matchAll, components, active, depth)
        val truncation = collectionMarker("$path.allOf", CollectionBudgetKind.ALL_OF_CHILDREN, children.omitted)
        return if (children.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.AllOf(source.qualifiedName, children.values, truncation)
    }

    private fun oneOfNode(path: String, source: AppFunctionOneOfTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val children = normalizeChildren("$path.oneOf", source.matchOneOf, components, active, depth)
        val truncation = collectionMarker("$path.oneOf", CollectionBudgetKind.ONE_OF_CHILDREN, children.omitted)
        return if (children.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.OneOf(source.qualifiedName, children.values, truncation)
    }

    private fun scalarWithEnum(kind: ScalarKind, nullable: Boolean, values: Collection<String>, path: String, description: String): MetadataNode? {
        val retained = retainSorted(values, maxEnumValues, naturalOrder<String>())
        val truncation = collectionMarker("$path.enum", CollectionBudgetKind.ENUM_VALUES, retained.omitted)
        return if (retained.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.Scalar(kind, nullable, retained.values.map(::enumValue), description = text(description), enumValuesTruncation = truncation)
    }

    private fun reference(path: String, source: AppFunctionReferenceTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val name = source.referenceDataType
        if (name in active) {
            if (!budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
            return MetadataNode.Reference(name, MetadataNode.Cycle("$path.\$ref[$name]"), source.isNullable)
        }
        val resolved = components[name]?.let { normalizeType("$path.\$ref[$name]", it, components, active + name, depth + 1) }
        if (resolved == null && !budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        return MetadataNode.Reference(name, resolved ?: MetadataNode.Unsupported(path, "unknown-reference"), source.isNullable)
    }

    private fun scalar(kind: ScalarKind, source: AppFunctionDataTypeMetadata): MetadataNode? =
        if (budget.terminalEmitted) null else MetadataNode.Scalar(kind, source.isNullable, description = text(source.description))
    private fun collectionMarker(path: String, kind: CollectionBudgetKind, omitted: Int): CollectionTruncation? =
        if (omitted > 0 && budget.reserve()) CollectionTruncation(path, kind, omitted) else null
    private fun text(value: String?): ProviderText = when {
        value.isNullOrBlank() -> ProviderText.NotAdvertised
        !budget.reserve() -> ProviderText.Exhausted(value.length, sha256(value))
        value.length <= maxText -> ProviderText.Value(value)
        else -> ProviderText.Truncated(value.length, value.take(maxText))
    }

    private fun enumValue(value: String): EnumValue = if (value.length <= maxText) {
        EnumValue.Complete(value)
    } else {
        EnumValue.Truncated(value.take(maxText), value.length, sha256(value))
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private data class Retained<T>(val values: List<T>, val omitted: Int)

    /** One call-scoped budget; the final slot is reserved for a single terminal marker. */
    private class OutputBudget(private val limit: Int) {
        private var used = 0
        private var hasTerminalMarker = false

        val terminalEmitted: Boolean get() = hasTerminalMarker

        fun reserve(): Boolean = !hasTerminalMarker && used < limit - 1 && run { used++; true }

        fun terminal(path: String, kind: TruncationKind): MetadataNode.Truncated {
            if (!hasTerminalMarker && used < limit) {
                used++
                hasTerminalMarker = true
            }
            return MetadataNode.Truncated(path, kind)
        }
    }

    private fun <T> retainFirst(values: Iterable<T>, cap: Int): Retained<T> {
        val retained = ArrayList<T>(cap)
        var omitted = 0
        values.forEach { value -> if (retained.size < cap) retained += value else omitted++ }
        return Retained(retained, omitted)
    }

    /** Scans provider data once while retaining at most [cap] candidates before canonical sorting. */
    private fun <T> retainSorted(values: Iterable<T>, cap: Int, comparator: Comparator<in T>): Retained<T> {
        val retained = PriorityQueue<T>(cap + 1, comparator.reversed())
        var count = 0
        values.forEach { value ->
            count++
            if (retained.size < cap) retained += value
            else if (comparator.compare(value, retained.peek()) < 0) { retained.poll(); retained += value }
        }
        return Retained(retained.sortedWith(comparator), (count - retained.size).coerceAtLeast(0))
    }
}


/** Converts alpha10's physical AppSearch response storage into the portable, bounded result tree. */

private object DiscoveryFailureMapper {
    fun map(error: Throwable): DiscoveryResult {
        if (error is CancellationException) throw error
        return when (error) {
            is SecurityException -> DiscoveryResult.MissingPrivilege("Discovery privilege is unavailable")
            else -> DiscoveryResult.PackageUnavailable("Platform discovery is unavailable")
        }
    }
}
