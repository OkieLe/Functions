package io.github.ole.funcexplorer.invocation

sealed interface RawInvocationValue {
    data class StringValue(val value: String) : RawInvocationValue
    data class BooleanValue(val value: Boolean) : RawInvocationValue
    data class NumberValue(val value: String) : RawInvocationValue
    data class ListValue(val items: List<RawInvocationValue>) : RawInvocationValue
    data class ObjectValue(val fields: Map<String, RawInvocationValue>) : RawInvocationValue
    data class UnsupportedValue(val description: String) : RawInvocationValue
}

sealed interface InvocationResultNode {
    data class Scalar(val value: String, val type: String) : InvocationResultNode
    data class Object(val fields: kotlin.collections.List<Entry>) : InvocationResultNode {
        data class Entry(val path: String, val value: InvocationResultNode)
    }
    data class List(val path: String, val items: kotlin.collections.List<InvocationResultNode>) : InvocationResultNode
    data class Unsupported(val path: String, val reason: String) : InvocationResultNode
    data class Truncated(val path: String, val reason: String) : InvocationResultNode
}

enum class InvocationFailureCategory {
    METADATA_CHANGED,
    TARGET_DISABLED,
    PERMISSION_DENIED,
    UNSUPPORTED,
    PROVIDER_ERROR,
    PLATFORM_ERROR,
    MALFORMED_RESULT,
    TIMEOUT_OR_UNKNOWN,
}
