package io.github.ole.agentsdk.api

/** A selected function that can validate arguments and prepare an invocation. */
interface ChosenFunction {
    val descriptor: FunctionDescriptor

    fun prepare(arguments: PortableValue.Object): PreparationOutcome
}
