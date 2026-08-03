package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome

private val descriptor = FunctionDescriptor(
    packageName = "io.github.forged",
    functionId = "forged",
    scope = FunctionScope.GLOBAL,
    enabledAtDiscovery = true,
    fingerprint = "f".repeat(64),
)

// This source must never compile against the released API artifact.
private val forgedSession = object : DiscoverySession(PackageSnapshot.create(descriptor.packageName, listOf(descriptor))) {
    override fun choose(descriptor: FunctionDescriptor): SelectionOutcome = SelectionOutcome.NotIssued
}

private val forgedChoice = object : ChosenFunction(descriptor) {
    override fun prepare(arguments: PortableValue.Object): PreparationOutcome =
        PreparationOutcome.Problem(io.github.ole.agentsdk.api.PreparationOutcomeCode.CHOICE_UNAVAILABLE, "forged")
}

private val forgedInvocation = object : PreparedInvocation(ConfirmationSnapshot(descriptor, PortableValue.Object(emptyMap()))) {
    override suspend fun invoke(): InvocationOutcome = InvocationOutcome.SystemFailure()
}
