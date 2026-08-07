package io.github.ole.agentsdk.android.internal.authority

import android.content.Context
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.api.discovery.DiscoveryResult
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import java.util.IdentityHashMap

/** Test-only input shape consumed reflectively from the Android test source set. */
internal data class AndroidTestDiscovery(
    val result: DiscoveryResult,
    val rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>,
    val onSelectionAttempt: () -> Unit = {},
)

/**
 * Private discovery/authority composition. It records raw platform metadata exclusively in
 * [AndroidAuthorityRegistry] and translates only exact snapshot descriptors into selections.
 */
internal class AndroidDiscoveryAuthority(
    private val context: Context,
    private val testDiscovery: (suspend (String) -> AndroidTestDiscovery)? = null,
    private val platformDiscovery: suspend (Context, String) -> DiscoveryResult,
    private val takeRawMetadata: (PackageSnapshot) -> Map<FunctionDescriptor, AppFunctionMetadata>,
) {
    private val registry = AndroidAuthorityRegistry()
    private val selectionObservers = IdentityHashMap<PackageSnapshot, () -> Unit>()
    private val lock = Any()

    suspend fun discover(packageName: String): DiscoveryResult {
        val test = testDiscovery?.invoke(packageName)
        if (test != null) return test.result.also { result -> synchronized(lock) {
            (result as? DiscoveryResult.Success)?.let { selectionObservers[it.snapshot] = test.onSelectionAttempt }
            record(result, test.rawMetadata)
        } }
        return platformDiscovery(context, packageName).also { result -> synchronized(lock) { record(result) } }
    }

    fun issue(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): IssuedSelection? = synchronized(lock) {
        selectionObservers[snapshot.snapshot]?.invoke()
        registry.issue(snapshot.snapshot, descriptor)
    }

    fun descriptorFor(selection: IssuedSelection): FunctionDescriptor? = synchronized(lock) { registry.descriptorFor(selection) }

    fun rawMetadataFor(selection: IssuedSelection): AppFunctionMetadata? = synchronized(lock) { registry.rawMetadataFor(selection) }

    private fun record(result: DiscoveryResult, suppliedMetadata: Map<FunctionDescriptor, AppFunctionMetadata>? = null) {
        val snapshot = (result as? DiscoveryResult.Success)?.snapshot ?: return
        registry.record(snapshot, suppliedMetadata ?: takeRawMetadata(snapshot))
    }
}
