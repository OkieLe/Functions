package io.github.ole.agentsdk.api.selection

import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.value.PortableValue

/** A selected function that can validate arguments and prepare an invocation. */
interface ChosenFunction {
    val descriptor: FunctionDescriptor

    fun prepare(arguments: PortableValue.Object): PreparationOutcome
}
