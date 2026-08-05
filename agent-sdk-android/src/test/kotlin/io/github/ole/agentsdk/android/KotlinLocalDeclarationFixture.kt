package io.github.ole.agentsdk.android

/**
 * Compiler-backed local declaration fixtures for [AndroidAarConsumerCompileTest].
 *
 * Kotlin rejects local named enum, object, and interface declarations, so those forms remain
 * explicitly labelled unsupported-input coverage in the parser test rather than appearing here.
 */
@Suppress("unused")
private class `Escaped Owner`

@Suppress("unused")
fun outer() {
    class Local
}

@Suppress("unused")
fun outerUnicode() {
    class 局部
}

@Suppress("unused")
fun outerEscaped() {
    class `escaped local`
}

@Suppress("unused")
fun nestedScope() {
    run {
        class NestedLocal
    }
}

@Suppress("unused")
fun lambdaScope() {
    val action = {
        class LambdaLocal
    }
    action()
}

@Suppress("unused")
fun objectExpressionScope() {
    val expression = object {
        fun nested() {
            class ObjectExpressionLocal
        }
    }
    expression.toString()
}

@Suppress("unused")
val accessorScope: String
    get() {
        class AccessorLocal
        return AccessorLocal::class.simpleName.orEmpty()
}
