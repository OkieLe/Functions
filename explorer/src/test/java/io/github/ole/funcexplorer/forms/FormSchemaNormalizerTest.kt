package io.github.ole.funcexplorer.forms

import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionParcelableTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.funcexplorer.catalog.MetadataNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormSchemaNormalizerTest {
    private val normalizer = MetadataNormalizer()

    @Test
    fun supportedScalarsAndStringEnumsAreStructuredAndDeterministic() {
        val schema = normalizer.normalizeFormSchema(
            metadata(
                parameter("string", AppFunctionStringTypeMetadata(isNullable = false)),
                parameter("enum", AppFunctionStringTypeMetadata(
                    isNullable = true,
                    enumValues = linkedSetOf("zeta", "alpha"),
                ), isRequired = false),
                parameter("boolean", AppFunctionBooleanTypeMetadata(isNullable = false)),
                parameter("int", AppFunctionIntTypeMetadata(isNullable = false)),
                parameter("long", AppFunctionLongTypeMetadata(isNullable = false)),
                parameter("float", AppFunctionFloatTypeMetadata(isNullable = false)),
                parameter("double", AppFunctionDoubleTypeMetadata(isNullable = true)),
            ),
        )

        val fields = (schema as FormSchema.Supported).fields
        assertEquals(
            listOf("string", "enum", "boolean", "int", "long", "float", "double"),
            fields.map(FormFieldSchema::path),
        )
        assertEquals(FormFieldKind.Scalar(FormScalarKind.STRING), fields[0].kind)
        assertEquals(FormFieldKind.StringEnum(listOf("alpha", "zeta")), fields[1].kind)
        assertEquals(false, fields[1].required)
        assertEquals(true, fields[1].nullable)
        assertEquals(FormFieldKind.Scalar(FormScalarKind.DOUBLE), fields.last().kind)
    }

    @Test
    fun oneShallowObjectSortsChildrenAndCarriesRequiredness() {
        val schema = normalizer.normalizeFormSchema(
            metadata(
                parameter(
                    "payload",
                    AppFunctionObjectTypeMetadata(
                        properties = linkedMapOf(
                            "zeta" to AppFunctionLongTypeMetadata(isNullable = false),
                            "alpha" to AppFunctionBooleanTypeMetadata(isNullable = true),
                        ),
                        required = listOf("zeta"),
                        qualifiedName = "sample.Payload",
                        isNullable = false,
                    ),
                    isRequired = false,
                ),
            ),
        )

        val field = (schema as FormSchema.Supported).fields.single()
        assertEquals("payload", field.path)
        val children = (field.kind as FormFieldKind.Object).children
        assertEquals(listOf("payload.alpha", "payload.zeta"), children.map(FormFieldSchema::path))
        assertEquals(false, children[0].required)
        assertEquals(true, children[1].required)
    }

    @Test
    fun nestedObjectAndAllUnsupportedTypesReturnExactFirstPath() {
        val nested = AppFunctionObjectTypeMetadata(
            properties = mapOf(
                "child" to AppFunctionObjectTypeMetadata(
                    properties = mapOf("value" to AppFunctionStringTypeMetadata(isNullable = false)),
                    required = listOf("value"),
                    qualifiedName = "sample.Child",
                    isNullable = false,
                ),
            ),
            required = listOf("child"),
            qualifiedName = "sample.Root",
            isNullable = false,
        )
        val cases = listOf(
            "payload" to nested,
            "items" to AppFunctionArrayTypeMetadata(
                itemType = AppFunctionStringTypeMetadata(isNullable = false),
                isNullable = false,
            ),
            "ref" to AppFunctionReferenceTypeMetadata("Thing", isNullable = false),
            "bytes" to AppFunctionBytesTypeMetadata(isNullable = false),
            "parcelable" to AppFunctionParcelableTypeMetadata("sample.Parcel", isNullable = false),
            "unit" to AppFunctionUnitTypeMetadata(isNullable = false),
        )

        cases.forEach { (path, type) ->
            val result = normalizer.normalizeFormSchema(metadata(parameter(path, type)))
            assertTrue("Expected unsupported $path", result is FormSchema.Unsupported)
            val issue = (result as FormSchema.Unsupported).issue
            assertEquals(if (path == "payload") "payload.child" else path, issue.path)
            assertTrue(issue.reason.contains("not supported"))
        }
    }

    @Test
    fun integerEnumIsNotAcceptedAsStringEnum() {
        val result = normalizer.normalizeFormSchema(
            metadata(parameter("kind", AppFunctionIntTypeMetadata(
                isNullable = false,
                enumValues = linkedSetOf(1, 2),
            ))),
        )
        assertEquals("kind", (result as FormSchema.Unsupported).issue.path)
        assertTrue(result.issue.reason.contains("Integer enum"))
    }

    private fun metadata(vararg parameters: AppFunctionParameterMetadata) = AppFunctionMetadata(
        id = "sample.Provider#form",
        packageName = "sample.provider",
        isEnabled = true,
        schema = null,
        parameters = parameters.toList(),
        response = androidx.appfunctions.metadata.AppFunctionResponseMetadata(
            AppFunctionUnitTypeMetadata(isNullable = false),
        ),
        components = AppFunctionComponentsMetadata(),
    )

    private fun parameter(
        name: String,
        type: AppFunctionDataTypeMetadata,
        isRequired: Boolean = true,
    ) = AppFunctionParameterMetadata(name = name, isRequired = isRequired, dataType = type)
}
