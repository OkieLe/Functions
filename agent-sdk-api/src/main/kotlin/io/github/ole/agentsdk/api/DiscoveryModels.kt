package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

private val packageNamePattern = Regex("""[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+""")
private const val maxReasonLength = 160

private fun requireBoundedMessage(message: String) {
    require(message.isNotBlank() && message.length <= maxReasonLength) {
        "Discovery message must be non-blank and bounded"
    }
}

@Serializable
enum class DiscoveryCode {
    SUCCESS,
    INVALID_PACKAGE,
    PACKAGE_UNAVAILABLE,
    UNSUPPORTED_PLATFORM,
    MISSING_PRIVILEGE,
    PACKAGE_NOT_FOUND,
    VISIBILITY_RESTRICTED,
}

@Serializable
sealed interface DiscoveryResult {
    val code: DiscoveryCode
    val message: String

    @Serializable
    data class Success(val snapshot: PackageSnapshot) : DiscoveryResult {
        override val code = DiscoveryCode.SUCCESS
        override val message = "Discovery completed"
    }

    @Serializable
    data class InvalidPackage(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.INVALID_PACKAGE
    }

    @Serializable
    data class PackageUnavailable(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.PACKAGE_UNAVAILABLE
    }

    @Serializable
    data class UnsupportedPlatform(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.UNSUPPORTED_PLATFORM
    }

    @Serializable
    data class MissingPrivilege(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.MISSING_PRIVILEGE
    }

    @Serializable
    data class PackageNotFound(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.PACKAGE_NOT_FOUND
    }

    @Serializable
    data class VisibilityRestricted(override val message: String) : DiscoveryResult {
        init { requireBoundedMessage(message) }
        override val code = DiscoveryCode.VISIBILITY_RESTRICTED
    }
}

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
data class PackageSnapshot private constructor(
    val packageName: String,
    val application: PackageApplication,
    val functions: List<FunctionDescriptor>,
    val rejectedFunctions: List<RejectedFunction>,
    /**
     * Opaque D-17 transport evidence. It is never sufficient authority by itself: a production
     * client must recognize it in its own discovery registry before it can issue a selection.
     */
    val discoveryWitness: DiscoveryWitness? = null,
) {
    companion object {
        fun create(
            packageName: String,
            functions: List<FunctionDescriptor>,
            rejectedFunctions: List<RejectedFunction> = emptyList(),
            application: PackageApplication = PackageApplication(packageName),
        ): PackageSnapshot {
            require(isValidPackageName(packageName)) { "Package name is invalid" }
            require(application.packageName == packageName) { "Application package must match snapshot" }
            require(functions.all { it.packageName == packageName }) {
                "Descriptors must belong to the snapshot package"
            }
            val sortedFunctions = functions.sortedBy(FunctionDescriptor::identity)
            require(sortedFunctions.zipWithNext().none { (left, right) -> left.identity == right.identity }) {
                "Duplicate function identities are rejected"
            }
            return PackageSnapshot(
                packageName = packageName,
                application = application,
                functions = sortedFunctions,
                rejectedFunctions = rejectedFunctions.sortedWith(
                    compareBy<RejectedFunction>({ it.identity?.packageName ?: "" }, { it.identity?.functionId ?: "" }, { it.category.name }),
                ),
            )
        }
    }
}

/** Serializable opaque value attached only by an SDK discovery implementation. */
@Serializable
data class DiscoveryWitness private constructor(val token: String) {
    init { require(token.matches(Regex("[0-9a-f]{64}"))) { "Witness must be a SHA-256 token" } }

    companion object {
        /** SDK adapter hook; registry validation, not possession, supplies production authority. */
        fun issue(token: String): DiscoveryWitness = DiscoveryWitness(token)
    }
}
