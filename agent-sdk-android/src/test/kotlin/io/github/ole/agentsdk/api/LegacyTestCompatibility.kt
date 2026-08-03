@file:Suppress("DEPRECATION")

package io.github.ole.agentsdk.api

/** Test-only aliases keep pre-v2.3 Android transport tests focused on their private seams. */
internal typealias AppFunctionClient = io.github.ole.agentsdk.android.LegacyAndroidClient
internal typealias SelectedFunction = io.github.ole.agentsdk.android.IssuedSelection

internal object SelectionResult {
    typealias Selected = io.github.ole.agentsdk.android.LegacySelection.Selected
    typealias UnsupportedScope = io.github.ole.agentsdk.android.LegacySelection.UnsupportedScope
    val NotInSnapshot get() = io.github.ole.agentsdk.android.LegacySelection.NotIssued
    val ProvenanceUnavailable get() = io.github.ole.agentsdk.android.LegacySelection.NotIssued
    val Disabled get() = io.github.ole.agentsdk.android.LegacySelection.Disabled
}
