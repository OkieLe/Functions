package io.github.ole.functions.api.preparation

import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.value.PortableValue
import kotlinx.serialization.Serializable

/** Immutable, portable data rendered by the host before it chooses to invoke. */
@Serializable
data class ConfirmationSnapshot(
    val descriptor: FunctionDescriptor,
    val arguments: PortableValue.Object,
) {
    init {
        require(arguments.fields.keys == arguments.fields.keys.sorted().toSet()) {
            "Confirmation arguments must be canonical"
        }
    }
}
