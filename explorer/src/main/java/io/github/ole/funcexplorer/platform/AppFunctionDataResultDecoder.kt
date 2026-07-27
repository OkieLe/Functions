package io.github.ole.funcexplorer.platform

import android.app.appsearch.GenericDocument
import androidx.appfunctions.AppFunctionData
import io.github.ole.funcexplorer.invocation.RawInvocationValue

/** Converts platform response data into a bounded, provider-neutral transient tree. */
internal class AppFunctionDataResultDecoder(
    private val maxDepth: Int = 6,
    private val maxNodes: Int = 64,
) {
    private var nodes = 0

    fun decode(data: AppFunctionData): RawInvocationValue = decodeDocument(
        data.javaClass.getMethod("getGenericDocument${'$'}appfunctions").invoke(data) as GenericDocument,
        depth = 0,
    )

    private fun decodeDocument(document: GenericDocument, depth: Int): RawInvocationValue {
        if (++nodes > maxNodes) return RawInvocationValue.UnsupportedValue("result node limit reached")
        if (depth > maxDepth) return RawInvocationValue.UnsupportedValue("result depth limit reached")
        val fields = document.propertyNames.sorted().associateWith { name ->
            decodeProperty(document.getProperty(name), depth + 1)
        }
        return RawInvocationValue.ObjectValue(fields)
    }

    private fun decodeProperty(value: Any?, depth: Int): RawInvocationValue = when (value) {
        is String -> RawInvocationValue.StringValue(value)
        is Boolean -> RawInvocationValue.BooleanValue(value)
        is Long -> RawInvocationValue.NumberValue(value.toString())
        is Double -> RawInvocationValue.NumberValue(value.toString())
        is GenericDocument -> decodeDocument(value, depth)
        is Array<*> -> RawInvocationValue.ListValue(value.take(maxNodes).map { decodeProperty(it, depth) })
        else -> RawInvocationValue.UnsupportedValue("unsupported result value")
    }
}
