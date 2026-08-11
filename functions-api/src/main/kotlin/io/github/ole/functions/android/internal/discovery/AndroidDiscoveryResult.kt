package io.github.ole.functions.android.internal.discovery

import io.github.ole.functions.api.discovery.PackageSnapshot

import kotlinx.serialization.Serializable

private const val maxMessageLength = 160

private fun requireBoundedMessage(message: String) {
    require(message.isNotBlank() && message.length <= maxMessageLength) {
        "Discovery message must be non-blank and bounded"
    }
}

@Serializable
enum class DiscoveryCode { SUCCESS, INVALID_PACKAGE, PACKAGE_UNAVAILABLE, UNSUPPORTED_PLATFORM, MISSING_PRIVILEGE, PACKAGE_NOT_FOUND, VISIBILITY_RESTRICTED }

/** Internal discovery protocol; hosts consume [DiscoveryOutcome] instead. */
@Serializable
internal sealed interface DiscoveryResult {
    val code: DiscoveryCode
    val message: String
    @Serializable data class Success(val snapshot: PackageSnapshot) : DiscoveryResult { override val code = DiscoveryCode.SUCCESS; override val message = "Discovery completed" }
    @Serializable data class InvalidPackage(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.INVALID_PACKAGE }
    @Serializable data class PackageUnavailable(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.PACKAGE_UNAVAILABLE }
    @Serializable data class UnsupportedPlatform(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.UNSUPPORTED_PLATFORM }
    @Serializable data class MissingPrivilege(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.MISSING_PRIVILEGE }
    @Serializable data class PackageNotFound(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.PACKAGE_NOT_FOUND }
    @Serializable data class VisibilityRestricted(override val message: String) : DiscoveryResult { init { requireBoundedMessage(message) }; override val code = DiscoveryCode.VISIBILITY_RESTRICTED }
}
