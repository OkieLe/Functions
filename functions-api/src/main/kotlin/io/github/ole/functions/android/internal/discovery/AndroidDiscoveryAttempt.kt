package io.github.ole.functions.android.internal.discovery

import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.PackageSnapshot

/** One discovery operation keeps its portable snapshot and raw Android metadata together. */
internal sealed interface AndroidDiscoveryAttempt {
    data class Discovered(
        val snapshot: PackageSnapshot,
        val rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>,
        val onSelectionAttempt: () -> Unit = {},
    ) : AndroidDiscoveryAttempt

    data class Failed(val result: DiscoveryResult) : AndroidDiscoveryAttempt {
        init { require(result !is DiscoveryResult.Success) }
    }
}
