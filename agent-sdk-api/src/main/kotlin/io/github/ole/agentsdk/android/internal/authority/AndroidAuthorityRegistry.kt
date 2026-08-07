package io.github.ole.agentsdk.android.internal.authority

import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import java.util.IdentityHashMap

/** Android-only identity witnesses; public descriptors cannot mint recognized selections. */
internal data class IssuedSelection(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val enabledAtIssue: Boolean,
    val fingerprint: String,
)

/** Owns raw Android metadata and the exact snapshot, descriptor, and selection witnesses. */
internal class AndroidAuthorityRegistry(private val maxSnapshots: Int = DEFAULT_MAX_SNAPSHOTS) {
    private val snapshots = IdentityHashMap<PackageSnapshot, SnapshotWitness>()
    private val selections = IdentityHashMap<IssuedSelection, SelectionWitness>()
    private val order = ArrayDeque<PackageSnapshot>()

    @Synchronized
    fun record(snapshot: PackageSnapshot, rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>) {
        if (order.size >= maxSnapshots) {
            snapshots.remove(order.removeFirst())?.selections?.forEach(selections::remove)
        }
        val metadata = IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>()
        snapshot.functions.forEach { descriptor -> rawMetadata[descriptor]?.let { metadata[descriptor] = it } }
        snapshots[snapshot] = SnapshotWitness(metadata)
        order.addLast(snapshot)
    }

    @Synchronized
    fun issue(snapshot: PackageSnapshot, descriptor: FunctionDescriptor): IssuedSelection? {
        val witness = snapshots[snapshot] ?: return null
        val rawMetadata = witness.metadata[descriptor] ?: return null
        val selection = IssuedSelection(descriptor.packageName, descriptor.functionId, descriptor.scope, descriptor.enabledAtDiscovery, descriptor.fingerprint)
        witness.selections += selection
        selections[selection] = SelectionWitness(descriptor, rawMetadata)
        return selection
    }

    @Synchronized
    fun descriptorFor(selection: IssuedSelection): FunctionDescriptor? = selections[selection]?.descriptor

    @Synchronized
    fun rawMetadataFor(selection: IssuedSelection): AppFunctionMetadata? = selections[selection]?.rawMetadata

    private class SnapshotWitness(
        val metadata: IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>,
        val selections: ArrayDeque<IssuedSelection> = ArrayDeque(),
    )
    private data class SelectionWitness(val descriptor: FunctionDescriptor, val rawMetadata: AppFunctionMetadata)
    private companion object { const val DEFAULT_MAX_SNAPSHOTS = 64 }
}
