package io.github.ole.functions.android.internal.discovery

import android.content.Context

/** Focused discovery seam; production acquisition and test discovery are its two adapters. */
internal fun interface AndroidDiscoveryPort {
    suspend fun discover(context: Context, packageName: String): AndroidDiscoveryAttempt
}

internal object ProductionAndroidDiscoveryPort : AndroidDiscoveryPort {
    override suspend fun discover(context: Context, packageName: String): AndroidDiscoveryAttempt =
        AndroidDiscoveryTransport.discover(context, packageName)
}
