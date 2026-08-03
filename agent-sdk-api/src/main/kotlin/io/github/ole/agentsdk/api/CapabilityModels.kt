package io.github.ole.agentsdk.api

/** An SDK-issued, package-scoped capability. It is intentionally not serializable. */
sealed class DiscoverySession protected constructor(
    val snapshot: PackageSnapshot,
) {
    abstract fun choose(descriptor: FunctionDescriptor): SelectionOutcome
}

/** An SDK-issued choice. It can prepare independent one-shot calls. */
sealed class ChosenFunction protected constructor(
    val descriptor: FunctionDescriptor,
) {
    abstract fun prepare(arguments: PortableValue.Object): PreparationOutcome
}

/** An SDK-issued one-shot authority. Only this operation can reach platform dispatch. */
sealed class PreparedInvocation protected constructor(
    val confirmation: ConfirmationSnapshot,
) {
    abstract suspend fun invoke(): InvocationOutcome
}
