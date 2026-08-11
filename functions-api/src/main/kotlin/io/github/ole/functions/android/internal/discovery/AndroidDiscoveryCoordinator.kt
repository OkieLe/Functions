package io.github.ole.functions.android.internal.discovery

import android.content.Context
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.functions.android.internal.authorization.AndroidSelectionRegistry
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.PackageSnapshot

/**
 * Private discovery/authority composition. It records raw platform metadata exclusively in
 * [AndroidSelectionRegistry] and translates only exact snapshot descriptors into selections.
 */
internal class AndroidDiscoveryCoordinator(
    private val context: Context,
    private val platformDiscovery: suspend (Context, String) -> AndroidDiscoveryAttempt,
) {
    private val registry = AndroidSelectionRegistry()
    private val lock = Any()

    suspend fun discover(packageName: String): DiscoveryResult =
        when (val attempt = platformDiscovery(context, packageName)) {
            is AndroidDiscoveryAttempt.Discovered -> DiscoveryResult.Success(attempt.snapshot).also { result ->
                synchronized(lock) {
                    record(result, attempt.rawMetadata, attempt.onSelectionAttempt)
                }
            }
            is AndroidDiscoveryAttempt.Failed -> attempt.result
        }

    fun issue(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): IssuedSelection? = synchronized(lock) {
        registry.issue(snapshot.snapshot, descriptor)
    }

    fun descriptorFor(selection: IssuedSelection): FunctionDescriptor? = synchronized(lock) { registry.descriptorFor(selection) }

    fun rawMetadataFor(selection: IssuedSelection): AppFunctionMetadata? = synchronized(lock) { registry.rawMetadataFor(selection) }

    private fun record(
        result: DiscoveryResult,
        suppliedMetadata: Map<FunctionDescriptor, AppFunctionMetadata>? = null,
        onSelectionAttempt: () -> Unit = {},
    ) {
        val snapshot = (result as? DiscoveryResult.Success)?.snapshot ?: return
        registry.record(snapshot, suppliedMetadata.orEmpty(), onSelectionAttempt)
    }
}
