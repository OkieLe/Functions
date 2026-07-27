package io.github.ole.funcexplorer.forms

/** Closed input boundary consumed by the Phase 8 form and validator. */
enum class FormScalarKind {
    STRING,
    BOOLEAN,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
}

sealed interface FormFieldKind {
    data class Scalar(val kind: FormScalarKind) : FormFieldKind

    data class StringEnum(val values: List<String>) : FormFieldKind

    data class Object(val children: List<FormFieldSchema>) : FormFieldKind
}

data class FormFieldSchema(
    val path: String,
    val kind: FormFieldKind,
    val required: Boolean?,
    val nullable: Boolean,
)

data class UnsupportedSchema(
    val path: String,
    val reason: String,
)

sealed interface FormSchema {
    data class Supported(val fields: List<FormFieldSchema>) : FormSchema

    data class Unsupported(val issue: UnsupportedSchema) : FormSchema
}
