package io.github.ole.funcexplorer.invocation

/** Bounded, provider-neutral result normalization for Compose and future history consumers. */
class InvocationResultNormalizer(
    private val maxDepth: Int = 10,
    private val maxNodes: Int = 128,
) {
    fun normalize(value: RawInvocationValue): InvocationResultNode {
        var nodes = 0
        fun visit(path: String, current: RawInvocationValue, depth: Int): InvocationResultNode {
            if (++nodes > maxNodes) return InvocationResultNode.Truncated(path, "node limit $maxNodes reached")
            if (depth > maxDepth) return InvocationResultNode.Unsupported(path, "depth exceeds supported limit $maxDepth")
            return when (current) {
                is RawInvocationValue.StringValue -> InvocationResultNode.Scalar(current.value, "string")
                is RawInvocationValue.BooleanValue -> InvocationResultNode.Scalar(current.value.toString(), "boolean")
                is RawInvocationValue.NumberValue -> InvocationResultNode.Scalar(current.value, "number")
                is RawInvocationValue.ListValue -> InvocationResultNode.List(
                    path = path,
                    items = current.items.mapIndexed { index, item ->
                        visit("$path[$index]", item, depth + 1)
                    },
                )
                is RawInvocationValue.UnsupportedValue -> InvocationResultNode.Unsupported(path, current.description)
                is RawInvocationValue.ObjectValue -> InvocationResultNode.Object(
                    current.fields.toSortedMap().map { (name, child) ->
                        InvocationResultNode.Object.Entry("$path.$name".trimStart('.'), visit("$path.$name".trimStart('.'), child, depth + 1))
                    },
                )
            }
        }
        return visit("result", value, 0)
    }
}
