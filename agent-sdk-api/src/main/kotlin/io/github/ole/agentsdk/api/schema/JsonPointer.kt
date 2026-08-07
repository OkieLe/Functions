package io.github.ole.agentsdk.api.schema

import kotlinx.serialization.Serializable

/** RFC-6901 structural pointer used by redacted conversion diagnostics. */
@Serializable
@JvmInline
value class JsonPointer(val value: String) {
    fun child(key: String): JsonPointer = JsonPointer("$value/${key.replace("~", "~0").replace("/", "~1")}")

    fun index(index: Int): JsonPointer {
        require(index >= 0) { "JSON Pointer list index must be non-negative" }
        return JsonPointer("$value/$index")
    }

    companion object {
        val root: JsonPointer = JsonPointer("")
    }
}
