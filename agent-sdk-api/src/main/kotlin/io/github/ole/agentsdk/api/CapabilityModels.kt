package io.github.ole.agentsdk.api

/** An SDK-issued, package-scoped capability. It is intentionally not serializable. */
interface DiscoverySession {
    val snapshot: PackageSnapshot
    fun choose(descriptor: FunctionDescriptor): SelectionOutcome
}

/** An SDK-issued choice. It can prepare independent one-shot calls. */
interface ChosenFunction {
    val descriptor: FunctionDescriptor
    fun prepare(arguments: PortableValue.Object): PreparationOutcome
}

/** An SDK-issued one-shot authority. Only this operation can reach platform dispatch. */
interface PreparedInvocation {
    val confirmation: ConfirmationSnapshot
    suspend fun invoke(): InvocationOutcome
}
