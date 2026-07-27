package io.github.ole.funcexplorer.forms

/** Transient control state. Raw text never leaves the form ViewModel/validator boundary. */
sealed interface ArgumentPresence {
    data object Omitted : ArgumentPresence

    data object ExplicitNull : ArgumentPresence

    data class Entered(val raw: String) : ArgumentPresence
}

data class ArgumentDraft(
    val fields: Map<String, ArgumentPresence> = emptyMap(),
) {
    fun presence(path: String): ArgumentPresence = fields[path] ?: ArgumentPresence.Omitted
}

sealed interface CanonicalValue {
    data class StringValue(val value: String) : CanonicalValue
    data class BooleanValue(val value: Boolean) : CanonicalValue
    data class IntValue(val value: Int) : CanonicalValue
    data class LongValue(val value: Long) : CanonicalValue
    data class FloatValue(val value: Float) : CanonicalValue
    data class DoubleValue(val value: Double) : CanonicalValue
}

data class CanonicalField(
    val path: String,
    val presence: ArgumentPresence,
    val value: CanonicalValue? = null,
)

data class CanonicalArguments(
    val fields: List<CanonicalField>,
)
