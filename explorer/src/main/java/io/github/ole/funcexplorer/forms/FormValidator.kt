package io.github.ole.funcexplorer.forms

sealed interface FormValidationResult {
    data class Valid(val arguments: CanonicalArguments) : FormValidationResult

    data class Invalid(val errors: List<FormValidationError>) : FormValidationResult

    data class Unsupported(val issue: UnsupportedSchema) : FormValidationResult
}

data class FormValidationError(
    val path: String,
    val reason: String,
)

/** Pure preflight validation for the closed Phase 8 schema. */
object FormValidator {
    fun validate(schema: FormSchema, draft: ArgumentDraft): FormValidationResult {
        if (schema is FormSchema.Unsupported) {
            return FormValidationResult.Unsupported(schema.issue)
        }
        val fields = (schema as FormSchema.Supported).fields
        val errors = mutableListOf<FormValidationError>()
        val canonical = mutableListOf<CanonicalField>()
        fields.forEach { field ->
            validateField(field, draft, errors, canonical)
        }
        return if (errors.isEmpty()) {
            FormValidationResult.Valid(CanonicalArguments(canonical))
        } else {
            FormValidationResult.Invalid(errors)
        }
    }

    private fun validateField(
        field: FormFieldSchema,
        draft: ArgumentDraft,
        errors: MutableList<FormValidationError>,
        canonical: MutableList<CanonicalField>,
    ) {
        val presence = draft.presence(field.path)
        if (presence is ArgumentPresence.Omitted) {
            if (field.required == true) errors += FormValidationError(field.path, "Required value missing")
            return
        }
        if (presence is ArgumentPresence.ExplicitNull) {
            if (!field.nullable) errors += FormValidationError(field.path, "Value cannot be null")
            else canonical += CanonicalField(field.path, presence)
            return
        }
        val raw = (presence as ArgumentPresence.Entered).raw
        when (val kind = field.kind) {
            is FormFieldKind.Object -> {
                if (raw.isNotEmpty()) {
                    errors += FormValidationError(field.path, "Object values are edited through child fields")
                } else {
                    canonical += CanonicalField(field.path, presence)
                    kind.children.forEach { child -> validateField(child, draft, errors, canonical) }
                }
            }
            is FormFieldKind.StringEnum -> {
                if (raw !in kind.values) errors += FormValidationError(field.path, "Value is not an advertised enum member")
                else canonical += CanonicalField(field.path, presence, CanonicalValue.StringValue(raw))
            }
            is FormFieldKind.Scalar -> parseScalar(field.path, kind.kind, raw, presence, errors, canonical)
        }
    }

    private fun parseScalar(
        path: String,
        kind: FormScalarKind,
        raw: String,
        presence: ArgumentPresence,
        errors: MutableList<FormValidationError>,
        canonical: MutableList<CanonicalField>,
    ) {
        fun invalid(reason: String) { errors += FormValidationError(path, reason) }
        val value = when (kind) {
            FormScalarKind.STRING -> CanonicalValue.StringValue(raw)
            FormScalarKind.BOOLEAN -> when (raw) {
                "true" -> CanonicalValue.BooleanValue(true)
                "false" -> CanonicalValue.BooleanValue(false)
                else -> { invalid("Expected true or false"); null }
            }
            FormScalarKind.INT -> if (INTEGER.matches(raw)) raw.toIntOrNull()?.let(CanonicalValue::IntValue)
                ?: run { invalid("Integer is outside the supported range"); null }
            else { invalid("Invalid integer syntax"); null }
            FormScalarKind.LONG -> if (INTEGER.matches(raw)) raw.toLongOrNull()?.let(CanonicalValue::LongValue)
                ?: run { invalid("Long is outside the supported range"); null }
            else { invalid("Invalid long syntax"); null }
            FormScalarKind.FLOAT -> raw.toFloatOrNull()?.takeIf(Float::isFinite)?.let(CanonicalValue::FloatValue)
                ?: run { invalid("Expected a finite Float"); null }
            FormScalarKind.DOUBLE -> raw.toDoubleOrNull()?.takeIf(Double::isFinite)?.let(CanonicalValue::DoubleValue)
                ?: run { invalid("Expected a finite Double"); null }
        }
        if (value != null) canonical += CanonicalField(path, presence, value)
    }

    private val INTEGER = Regex("-?(0|[1-9][0-9]*)")
}
