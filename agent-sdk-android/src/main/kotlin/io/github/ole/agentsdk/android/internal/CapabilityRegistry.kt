package io.github.ole.agentsdk.android.internal

import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.android.IssuedSelection
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.PackageSnapshot
import java.util.ArrayDeque
import java.util.IdentityHashMap

/**
 * Factory-owned, bounded registry for Android-only discovery witnesses.
 *
 * Public snapshots and descriptors are presentation data. Only the exact object instances
 * issued by a discovery session can reach the raw platform metadata retained here.
 */
internal class CapabilityRegistry(private val maxSnapshots: Int = DEFAULT_MAX_SNAPSHOTS) {
    private val snapshots = IdentityHashMap<PackageSnapshot, SnapshotWitness>()
    private val selections = IdentityHashMap<IssuedSelection, SelectionWitness>()
    private val order = ArrayDeque<PackageSnapshot>()

    fun record(snapshot: PackageSnapshot, rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>) {
        if (order.size >= maxSnapshots) {
            snapshots.remove(order.removeFirst())?.selections?.forEach(selections::remove)
        }
        val metadata = IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>()
        snapshot.functions.forEach { descriptor -> rawMetadata[descriptor]?.let { metadata[descriptor] = it } }
        snapshots[snapshot] = SnapshotWitness(metadata)
        order.addLast(snapshot)
    }

    fun issue(snapshot: PackageSnapshot, descriptor: FunctionDescriptor): IssuedSelection? {
        val witness = snapshots[snapshot] ?: return null
        val rawMetadata = witness.metadata[descriptor] ?: return null
        val selection = IssuedSelection(
            packageName = descriptor.packageName,
            functionId = descriptor.functionId,
            scope = descriptor.scope,
            enabledAtIssue = descriptor.enabledAtDiscovery,
            fingerprint = descriptor.fingerprint,
        )
        witness.selections += selection
        selections[selection] = SelectionWitness(descriptor, rawMetadata)
        return selection
    }

    fun descriptorFor(selection: IssuedSelection): FunctionDescriptor? = selections[selection]?.descriptor

    fun rawMetadataFor(selection: IssuedSelection): AppFunctionMetadata? = selections[selection]?.rawMetadata

    private class SnapshotWitness(
        val metadata: IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>,
        val selections: ArrayDeque<IssuedSelection> = ArrayDeque(),
    )

    private data class SelectionWitness(
        val descriptor: FunctionDescriptor,
        val rawMetadata: AppFunctionMetadata,
    )

    private companion object {
        const val DEFAULT_MAX_SNAPSHOTS = 64
    }
}
