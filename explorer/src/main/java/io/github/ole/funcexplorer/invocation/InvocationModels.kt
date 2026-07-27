package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalValue

data class ReviewedInvocation(
    val functionKey: FunctionKey,
    val arguments: CanonicalArguments,
    val token: AuthorizationToken,
    val contractFingerprint: String = "",
)

@JvmInline
value class AuthorizationToken(val value: String)

data class ReviewFieldSummary(
    val path: String,
    val presence: String,
    val type: String,
    val shape: String,
)

fun CanonicalArguments.reviewSummaries(): List<ReviewFieldSummary> = fields.map { field ->
    ReviewFieldSummary(
        path = field.path,
        presence = when (field.presence) {
            ArgumentPresence.Omitted -> "omitted"
            ArgumentPresence.ExplicitNull -> "explicit null"
            is ArgumentPresence.Entered -> "entered"
        },
        type = field.value?.reviewType() ?: "none",
        shape = field.value?.reviewShape() ?: "absent",
    )
}

private fun CanonicalValue.reviewType(): String = when (this) {
    is CanonicalValue.StringValue -> "string"
    is CanonicalValue.BooleanValue -> "boolean"
    is CanonicalValue.IntValue -> "int"
    is CanonicalValue.LongValue -> "long"
    is CanonicalValue.FloatValue -> "float"
    is CanonicalValue.DoubleValue -> "double"
}

private fun CanonicalValue.reviewShape(): String = when (this) {
    is CanonicalValue.StringValue -> "text(${value.length} chars)"
    is CanonicalValue.BooleanValue -> "boolean"
    is CanonicalValue.IntValue -> "integer"
    is CanonicalValue.LongValue -> "integer"
    is CanonicalValue.FloatValue -> "finite number"
    is CanonicalValue.DoubleValue -> "finite number"
}
