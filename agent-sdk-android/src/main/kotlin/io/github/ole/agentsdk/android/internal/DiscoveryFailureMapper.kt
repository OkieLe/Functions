package io.github.ole.agentsdk.android.internal

import io.github.ole.agentsdk.api.DiscoveryResult
import kotlinx.coroutines.CancellationException

internal object DiscoveryFailureMapper {
    fun map(error: Throwable): DiscoveryResult {
        if (error is CancellationException) throw error
        return when (error) {
            is SecurityException -> DiscoveryResult.MissingPrivilege("Discovery privilege is unavailable")
            else -> DiscoveryResult.PackageUnavailable("Platform discovery is unavailable")
        }
    }
}
