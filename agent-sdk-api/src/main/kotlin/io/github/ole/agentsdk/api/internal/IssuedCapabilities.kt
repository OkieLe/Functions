package io.github.ole.agentsdk.api

/**
 * SDK-only authority issuance seam. Friend artifacts receive handles, never a public minting API.
 */
internal object IssuedCapabilities {
    fun session(
        snapshot: PackageSnapshot,
        choose: (FunctionDescriptor) -> SelectionOutcome,
    ): DiscoverySession = IssuedDiscoverySession(snapshot, choose)

    fun chosen(
        descriptor: FunctionDescriptor,
        prepare: (PortableValue.Object) -> PreparationOutcome,
    ): ChosenFunction = IssuedChosenFunction(descriptor, prepare)

    fun prepared(
        confirmation: ConfirmationSnapshot,
        invoke: suspend () -> InvocationOutcome,
    ): PreparedInvocation = IssuedPreparedInvocation(confirmation, invoke)

    private class IssuedDiscoverySession(
        snapshot: PackageSnapshot,
        private val chooseCallback: (FunctionDescriptor) -> SelectionOutcome,
    ) : DiscoverySession(snapshot) {
        override fun choose(descriptor: FunctionDescriptor): SelectionOutcome = chooseCallback(descriptor)
    }

    private class IssuedChosenFunction(
        descriptor: FunctionDescriptor,
        private val prepareCallback: (PortableValue.Object) -> PreparationOutcome,
    ) : ChosenFunction(descriptor) {
        override fun prepare(arguments: PortableValue.Object): PreparationOutcome = prepareCallback(arguments)
    }

    private class IssuedPreparedInvocation(
        confirmation: ConfirmationSnapshot,
        private val invokeCallback: suspend () -> InvocationOutcome,
    ) : PreparedInvocation(confirmation) {
        override suspend fun invoke(): InvocationOutcome = invokeCallback()
    }
}
