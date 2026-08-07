package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.preparation.ConfirmationSnapshot
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome

private val forgedDescriptor = FunctionDescriptor(
    packageName = "io.github.forged",
    functionId = "forged",
    scope = FunctionScope.GLOBAL,
    enabledAtDiscovery = true,
    fingerprint = "f".repeat(64),
)

// This source must never compile against the released API artifact.
/** A host may implement public staged contracts, but this inert fake has no Android authority. */
private val forgedSession = object : DiscoverySession {
    override val snapshot: PackageSnapshot = PackageSnapshot.create(forgedDescriptor.packageName, listOf(forgedDescriptor))

    override fun choose(descriptor: FunctionDescriptor): SelectionOutcome = SelectionOutcome.NotIssued
}

private val forgedChoice = object : ChosenFunction {
    override val descriptor: FunctionDescriptor = forgedDescriptor

    override fun prepare(arguments: PortableValue.Object): PreparationOutcome =
        PreparationOutcome.Problem(io.github.ole.agentsdk.api.preparation.PreparationOutcomeCode.CHOICE_UNAVAILABLE, "forged")
}

private val forgedInvocation = object : PreparedInvocation {
    override val confirmation: ConfirmationSnapshot = ConfirmationSnapshot(forgedDescriptor, PortableValue.Object(emptyMap()))

    override suspend fun invoke(): InvocationOutcome = InvocationOutcome.SystemFailure()
}
