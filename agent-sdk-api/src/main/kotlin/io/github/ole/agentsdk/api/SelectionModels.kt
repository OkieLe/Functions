package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

@Serializable
data class SelectedFunction(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val fingerprint: String,
) {
    init {
        FunctionIdentity(packageName, functionId)
        require(scope == FunctionScope.GLOBAL) { "Only global functions may be selected" }
        require(fingerprint.matches(Regex("[0-9a-f]{64}"))) {
            "Fingerprint must be a lowercase SHA-256 digest"
        }
    }
}

@Serializable
sealed interface SelectionResult {
    @Serializable
    data class Selected(val selection: SelectedFunction) : SelectionResult

    @Serializable
    data class UnsupportedScope(val scope: FunctionScope) : SelectionResult

    @Serializable
    data object Disabled : SelectionResult
}

@Serializable
sealed interface RevalidationResult {
    @Serializable
    data object Valid : RevalidationResult

    @Serializable
    data object Stale : RevalidationResult
}

fun select(descriptor: FunctionDescriptor): SelectionResult = selectDescriptor(descriptor)

internal fun selectDescriptor(descriptor: FunctionDescriptor): SelectionResult = when {
    !descriptor.enabledAtDiscovery -> SelectionResult.Disabled
    descriptor.scope != FunctionScope.GLOBAL -> SelectionResult.UnsupportedScope(descriptor.scope)
    else -> SelectionResult.Selected(
        SelectedFunction(
            packageName = descriptor.packageName,
            functionId = descriptor.functionId,
            scope = descriptor.scope,
            fingerprint = descriptor.fingerprint,
        ),
    )
}

fun revalidate(
    selection: SelectedFunction,
    freshSnapshot: PackageSnapshot,
): RevalidationResult = revalidateSnapshot(selection, freshSnapshot)

internal fun revalidateSnapshot(
    selection: SelectedFunction,
    freshSnapshot: PackageSnapshot,
): RevalidationResult {
    val matching = freshSnapshot.functions.firstOrNull {
        it.packageName == selection.packageName &&
            it.functionId == selection.functionId &&
            it.scope == selection.scope
    }
    return if (matching?.fingerprint == selection.fingerprint) {
        RevalidationResult.Valid
    } else {
        RevalidationResult.Stale
    }
}
