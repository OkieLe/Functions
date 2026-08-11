package io.github.ole.functions.api.selection

import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.preparation.PreparationOutcome
import io.github.ole.functions.api.value.PortableValue

/** A selected function that can validate arguments and prepare an invocation. */
interface ChosenFunction {
    val descriptor: FunctionDescriptor

    fun prepare(arguments: PortableValue.Object): PreparationOutcome
}
