package io.github.ole.functions.api.discovery

import io.github.ole.functions.api.contract.CanonicalFingerprint
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.selection.SelectionOutcome
import kotlinx.serialization.Serializable

private val packageNamePattern = Regex("""[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+""")
private const val maxReasonLength = 160

/** Validates the package grammar before any Android adapter search occurs. */
fun isValidPackageName(packageName: String): Boolean = packageNamePattern.matches(packageName)

@Serializable
data class FunctionIdentity(
    val packageName: String,
    val functionId: String,
) : Comparable<FunctionIdentity> {
    init {
        require(isValidPackageName(packageName)) { "Package name is invalid" }
        require(functionId.isNotBlank()) { "Function ID is blank" }
    }

    override fun compareTo(other: FunctionIdentity): Int = compareValuesBy(
        this,
        other,
        FunctionIdentity::packageName,
        FunctionIdentity::functionId,
    )
}

@Serializable
data class PackageApplication(
    val packageName: String,
    val applicationId: String? = null,
) {
    init {
        require(isValidPackageName(packageName)) { "Package name is invalid" }
    }
}

@Serializable
enum class FunctionScope {
    GLOBAL,
    ACTIVITY,
    UNKNOWN,
}

/**
 * Scope is authoritative when platform scope metadata exists on API 37+. Android 16/API 36
 * standard service-declared functions are global/selectable when enabled.
 */
@Serializable
data class FunctionDescriptor(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val enabledAtDiscovery: Boolean,
    val fingerprint: String,
    val metadata: CallableMetadata = CallableMetadata(),
) {
    init {
        FunctionIdentity(packageName, functionId)
        require(fingerprint.matches(Regex("[0-9a-f]{64}"))) {
            "Fingerprint must be a lowercase SHA-256 digest"
        }
    }

    val identity: FunctionIdentity
        get() = FunctionIdentity(packageName, functionId)

    companion object {
        fun fromContract(contract: CallableContract): FunctionDescriptor = FunctionDescriptor(
            packageName = contract.packageName,
            functionId = contract.functionId,
            scope = contract.scope,
            enabledAtDiscovery = contract.enabledAtDiscovery,
            fingerprint = CanonicalFingerprint.forContract(contract),
            metadata = contract.metadata,
        )
    }
}

@Serializable
enum class RejectionCategory {
    DUPLICATE_IDENTITY,
    UNSUPPORTED_METADATA,
    MALFORMED_METADATA,
    PLATFORM_MISMATCH,
    UNKNOWN,
}

@Serializable
data class RejectedFunction(
    val identity: FunctionIdentity?,
    val category: RejectionCategory,
    val reason: String,
) {
    init {
        require(reason.isNotBlank() && reason.length <= maxReasonLength) {
            "Rejected-function reason must be bounded"
        }
    }
}

@Serializable
data class PackageSnapshot(
    val packageName: String,
    val application: PackageApplication,
    val functions: List<FunctionDescriptor>,
    val rejectedFunctions: List<RejectedFunction>,
) {
    init {
        require(isValidPackageName(packageName)) { "Package name is invalid" }
        require(application.packageName == packageName) { "Application package must match snapshot" }
        require(functions.all { it.packageName == packageName }) {
            "Descriptors must belong to the snapshot package"
        }
        val sortedFunctions = functions.sortedBy(FunctionDescriptor::identity)
        require(functions == sortedFunctions) { "Descriptors must use canonical identity ordering" }
        require(sortedFunctions.zipWithNext().none { (left, right) -> left.identity == right.identity }) {
            "Duplicate function identities are rejected"
        }
        require(rejectedFunctions == rejectedFunctions.sortedWith(rejectedFunctionOrder)) {
            "Rejected functions must use canonical ordering"
        }
    }

    companion object {
        fun create(
            packageName: String,
            functions: List<FunctionDescriptor>,
            rejectedFunctions: List<RejectedFunction> = emptyList(),
            application: PackageApplication = PackageApplication(packageName),
        ): PackageSnapshot {
            return PackageSnapshot(
                packageName = packageName,
                application = application,
                functions = functions.sortedBy(FunctionDescriptor::identity),
                rejectedFunctions = rejectedFunctions.sortedWith(rejectedFunctionOrder),
            )
        }
    }
}

private val rejectedFunctionOrder = compareBy<RejectedFunction>(
    { it.identity?.packageName ?: "" },
    { it.identity?.functionId ?: "" },
    { it.category.name },
)

/** A discovered package snapshot that can select only an issued descriptor instance. */
interface DiscoverySession {
    val snapshot: PackageSnapshot

    fun choose(descriptor: FunctionDescriptor): SelectionOutcome
}
