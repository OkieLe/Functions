package io.github.ole.agentsdk.android.internal.authority

import android.content.Context
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.android.internal.AndroidDiscoveryPlatformSupport
import io.github.ole.agentsdk.android.internal.ExactRecheck
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.PackageSnapshot

/** Private authority-owned entry point for platform discovery, metadata capture, and recheck. */
internal object AndroidDiscoverySupport {
    suspend fun discover(context: Context, packageName: String): DiscoveryResult =
        AndroidDiscoveryPlatformSupport.discover(context, packageName)

    fun takeRawMetadata(snapshot: PackageSnapshot): Map<FunctionDescriptor, AppFunctionMetadata> =
        AndroidDiscoveryPlatformSupport.takeRawMetadata(snapshot)

    suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck =
        AndroidDiscoveryPlatformSupport.recheckExact(context, selection)
}
