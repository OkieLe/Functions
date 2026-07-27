package io.github.ole.funcexplorer.forms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormValidatorTest {
    @Test
    fun omittedNullAndEnteredValuesRemainDistinct() {
        val schema = FormSchema.Supported(
            listOf(
                field("required", FormFieldKind.Scalar(FormScalarKind.STRING), required = true),
                field("nullable", FormFieldKind.Scalar(FormScalarKind.INT), required = false, nullable = true),
                field("optional", FormFieldKind.Scalar(FormScalarKind.BOOLEAN), required = false),
            ),
        )
        val result = FormValidator.validate(
            schema,
            ArgumentDraft(
                mapOf(
                    "required" to ArgumentPresence.Entered(""),
                    "nullable" to ArgumentPresence.ExplicitNull,
                ),
            ),
        ) as FormValidationResult.Valid
        assertEquals(2, result.arguments.fields.size)
        assertEquals(ArgumentPresence.Entered(""), result.arguments.fields[0].presence)
        assertEquals(ArgumentPresence.ExplicitNull, result.arguments.fields[1].presence)
        assertTrue(result.arguments.fields.none { it.path == "optional" })
    }

    @Test
    fun scalarParsingIsStrictAndRejectsInvalidValues() {
        val schema = FormSchema.Supported(
            listOf(
                field("boolean", FormFieldKind.Scalar(FormScalarKind.BOOLEAN)),
                field("int", FormFieldKind.Scalar(FormScalarKind.INT)),
                field("long", FormFieldKind.Scalar(FormScalarKind.LONG)),
                field("float", FormFieldKind.Scalar(FormScalarKind.FLOAT)),
                field("double", FormFieldKind.Scalar(FormScalarKind.DOUBLE)),
            ),
        )
        val result = FormValidator.validate(
            schema,
            ArgumentDraft(
                mapOf(
                    "boolean" to ArgumentPresence.Entered("yes"),
                    "int" to ArgumentPresence.Entered("2147483648"),
                    "long" to ArgumentPresence.Entered("1_0"),
                    "float" to ArgumentPresence.Entered("NaN"),
                    "double" to ArgumentPresence.Entered("Infinity"),
                ),
            ),
        ) as FormValidationResult.Invalid
        assertEquals(listOf("boolean", "int", "long", "float", "double"), result.errors.map { it.path })
    }

    @Test
    fun requiredAndNullabilityErrorsArePathSpecific() {
        val schema = FormSchema.Supported(
            listOf(
                field("required", FormFieldKind.Scalar(FormScalarKind.STRING), required = true),
                field("notNull", FormFieldKind.Scalar(FormScalarKind.STRING), nullable = false),
            ),
        )
        val result = FormValidator.validate(
            schema,
            ArgumentDraft(mapOf("notNull" to ArgumentPresence.ExplicitNull)),
        ) as FormValidationResult.Invalid
        assertEquals(
            listOf("required", "notNull"),
            result.errors.map { it.path },
        )
    }

    @Test
    fun stringEnumRequiresExactAdvertisedMembership() {
        val schema = FormSchema.Supported(
            listOf(field("status", FormFieldKind.StringEnum(listOf("alpha", "zeta")))),
        )
        val invalid = FormValidator.validate(
            schema,
            ArgumentDraft(mapOf("status" to ArgumentPresence.Entered("Alpha"))),
        ) as FormValidationResult.Invalid
        assertEquals("status", invalid.errors.single().path)

        val valid = FormValidator.validate(
            schema,
            ArgumentDraft(mapOf("status" to ArgumentPresence.Entered("alpha"))),
        )
        assertTrue(valid is FormValidationResult.Valid)
    }

    @Test
    fun shallowObjectValidatesChildrenInSchemaOrder() {
        val schema = FormSchema.Supported(
            listOf(
                field(
                    "payload",
                    FormFieldKind.Object(
                        listOf(
                            field("payload.alpha", FormFieldKind.Scalar(FormScalarKind.BOOLEAN)),
                            field("payload.zeta", FormFieldKind.Scalar(FormScalarKind.LONG), required = true),
                        ),
                    ),
                    required = true,
                ),
            ),
        )
        val result = FormValidator.validate(
            schema,
            ArgumentDraft(
                mapOf(
                    "payload" to ArgumentPresence.Entered(""),
                    "payload.alpha" to ArgumentPresence.Entered("false"),
                    "payload.zeta" to ArgumentPresence.Entered("42"),
                ),
            ),
        ) as FormValidationResult.Valid
        assertEquals(
            listOf("payload", "payload.alpha", "payload.zeta"),
            result.arguments.fields.map { it.path },
        )
    }

    @Test
    fun unsupportedSchemaIsNotConvertedIntoValidArguments() {
        val issue = UnsupportedSchema("payload.items", "Array inputs are not supported in v2.0 forms")
        val result = FormValidator.validate(FormSchema.Unsupported(issue), ArgumentDraft())
        assertEquals(FormValidationResult.Unsupported(issue), result)
    }

    private fun field(
        path: String,
        kind: FormFieldKind,
        required: Boolean? = false,
        nullable: Boolean = false,
    ) = FormFieldSchema(path, kind, required, nullable)
}
