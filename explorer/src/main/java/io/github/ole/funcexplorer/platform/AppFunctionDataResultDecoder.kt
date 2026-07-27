package io.github.ole.funcexplorer.platform

import android.app.appsearch.GenericDocument
import androidx.appfunctions.AppFunctionData
import io.github.ole.funcexplorer.invocation.RawInvocationValue

/** Converts platform response data into a bounded, provider-neutral transient tree. */
internal class AppFunctionDataResultDecoder(
    private val maxDepth: Int = 10,
    private val maxNodes: Int = 256,
) {
    private var nodes = 0

    fun decode(data: AppFunctionData): RawInvocationValue {
        nodes = 0
        return decodeDocument(
        data.javaClass.getMethod("getGenericDocument${'$'}appfunctions").invoke(data) as GenericDocument,
        depth = 0,
        )
    }

    internal fun decodeRaw(value: Any?): RawInvocationValue {
        nodes = 0
        return decodeProperty(value, depth = 0)
    }

    private fun decodeDocument(document: GenericDocument, depth: Int): RawInvocationValue {
        if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
        if (depth > maxDepth) return RawInvocationValue.UnsupportedValue("result depth limit reached")
        val fields = document.propertyNames.sorted().associateWith { name ->
            decodeProperty(document.getProperty(name), depth + 1)
        }
        return RawInvocationValue.ObjectValue(fields)
    }

    private fun decodeProperty(value: Any?, depth: Int): RawInvocationValue = when (value) {
        is String -> scalar { RawInvocationValue.StringValue(value) }
        is Boolean -> scalar { RawInvocationValue.BooleanValue(value) }
        is Number -> scalar { RawInvocationValue.NumberValue(value.toString()) }
        is GenericDocument -> decodeDocument(value, depth)
        is Iterable<*> -> decodeIterable(value, depth)
        is Array<*> -> decodeIterable(value.asIterable(), depth)
        is BooleanArray -> decodeIterable(value.asIterable(), depth)
        is IntArray -> decodeIterable(value.asIterable(), depth)
        is LongArray -> decodeIterable(value.asIterable(), depth)
        is FloatArray -> decodeIterable(value.asIterable(), depth)
        is DoubleArray -> decodeIterable(value.asIterable(), depth)
        is ShortArray -> decodeIterable(value.asIterable(), depth)
        else -> RawInvocationValue.UnsupportedValue("unsupported result value")
    }

    private fun decodeIterable(values: Iterable<*>, depth: Int): RawInvocationValue {
        if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
        if (depth > maxDepth) return RawInvocationValue.UnsupportedValue("result depth limit reached")
        val items = values.take(maxNodes).map { decodeProperty(it, depth + 1) }
        return RawInvocationValue.ListValue(items)
    }

    private inline fun scalar(factory: () -> RawInvocationValue): RawInvocationValue {
        if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
        return factory()
    }
}
