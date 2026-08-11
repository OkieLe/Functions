package io.github.ole.functions.api.value

import kotlinx.serialization.Serializable

/** RFC-6901 structural pointer used by redacted conversion diagnostics. */
@Serializable
@JvmInline
value class JsonPointer(val value: String) {
    init {
        require(value.isEmpty() || (value.startsWith('/') && hasOnlyValidEscapes(value))) {
            "JSON Pointer must be root or an RFC-6901 slash-prefixed pointer"
        }
    }

    fun child(key: String): JsonPointer = JsonPointer("$value/${key.replace("~", "~0").replace("/", "~1")}")

    fun index(index: Int): JsonPointer {
        require(index >= 0) { "JSON Pointer list index must be non-negative" }
        return JsonPointer("$value/$index")
    }

    companion object {
        val root: JsonPointer = JsonPointer("")

        private fun hasOnlyValidEscapes(pointer: String): Boolean {
            var index = 0
            while (index < pointer.length) {
                if (pointer[index] == '~') {
                    if (index + 1 >= pointer.length || pointer[index + 1] !in "01") return false
                    index++
                }
                index++
            }
            return true
        }
    }
}
