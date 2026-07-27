package io.github.ole.funcexplorer.forms

import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppFunctionArgumentSerializerTest {
    @Test
    fun scalarCanonicalValuesUseTypedAlpha10Setters() {
        val parameters = listOf(
            parameter("text", AppFunctionStringTypeMetadata(isNullable = false)),
            parameter("flag", AppFunctionBooleanTypeMetadata(isNullable = false)),
            parameter("count", AppFunctionIntTypeMetadata(isNullable = false)),
            parameter("total", AppFunctionLongTypeMetadata(isNullable = false)),
            parameter("ratio", AppFunctionDoubleTypeMetadata(isNullable = false)),
        )
        val result = AppFunctionArgumentSerializer.serialize(
            schema = FormSchema.Supported(parameters.map {
                FormFieldSchema(
                    it.name,
                    FormFieldKind.Scalar(
                        when (it.name) {
                            "text" -> FormScalarKind.STRING
                            "flag" -> FormScalarKind.BOOLEAN
                            "count" -> FormScalarKind.INT
                            "total" -> FormScalarKind.LONG
                            else -> FormScalarKind.DOUBLE
                        },
                    ),
                    true,
                    false,
                )
            }),
            arguments = CanonicalArguments(
                listOf(
                    CanonicalField("text", ArgumentPresence.Entered("ok"), CanonicalValue.StringValue("ok")),
                    CanonicalField("flag", ArgumentPresence.Entered("true"), CanonicalValue.BooleanValue(true)),
                    CanonicalField("count", ArgumentPresence.Entered("7"), CanonicalValue.IntValue(7)),
                    CanonicalField("total", ArgumentPresence.Entered("9"), CanonicalValue.LongValue(9L)),
                    CanonicalField("ratio", ArgumentPresence.Entered("1.5"), CanonicalValue.DoubleValue(1.5)),
                ),
            ),
            parameters = parameters,
            components = AppFunctionComponentsMetadata(),
        ) as ArgumentSerializationResult.Success

        assertEquals("ok", result.data.getString("text"))
        assertTrue(result.data.getBoolean("flag"))
        assertEquals(7, result.data.getInt("count"))
        assertEquals(9L, result.data.getLong("total"))
        assertEquals(1.5, result.data.getDouble("ratio"), 0.0)
    }

    @Test
    fun omittedFieldsAreAbsentAndExplicitNullFailsClosed() {
        val parameters = listOf(parameter("value", AppFunctionStringTypeMetadata(isNullable = true)))
        val schema = FormSchema.Supported(
            listOf(FormFieldSchema("value", FormFieldKind.Scalar(FormScalarKind.STRING), false, true)),
        )
        val omitted = AppFunctionArgumentSerializer.serialize(
            schema,
            CanonicalArguments(emptyList()),
            parameters,
            AppFunctionComponentsMetadata(),
        ) as ArgumentSerializationResult.Success
        assertTrue(!omitted.data.containsKey("value"))

        val rejected = AppFunctionArgumentSerializer.serialize(
            schema,
            CanonicalArguments(listOf(CanonicalField("value", ArgumentPresence.ExplicitNull))),
            parameters,
            AppFunctionComponentsMetadata(),
        ) as ArgumentSerializationResult.Rejected
        assertEquals("value", rejected.path)
        assertTrue(rejected.reason.contains("Explicit null"))
    }

    @Test
    fun shallowObjectUsesNestedBuilderAndDeterministicChildPaths() {
        val objectType = AppFunctionObjectTypeMetadata(
            properties = linkedMapOf(
                "name" to AppFunctionStringTypeMetadata(isNullable = false),
                "done" to AppFunctionBooleanTypeMetadata(isNullable = false),
            ),
            required = listOf("name", "done"),
            qualifiedName = "sample.Payload",
            isNullable = false,
        )
        val parameter = parameter("payload", objectType)
        val schema = FormSchema.Supported(
            listOf(
                FormFieldSchema(
                    "payload",
                    FormFieldKind.Object(
                        listOf(
                            FormFieldSchema("payload.done", FormFieldKind.Scalar(FormScalarKind.BOOLEAN), true, false),
                            FormFieldSchema("payload.name", FormFieldKind.Scalar(FormScalarKind.STRING), true, false),
                        ),
                    ),
                    true,
                    false,
                ),
            ),
        )
        val result = AppFunctionArgumentSerializer.serialize(
            schema,
            CanonicalArguments(
                listOf(
                    CanonicalField("payload", ArgumentPresence.Entered("")),
                    CanonicalField("payload.done", ArgumentPresence.Entered("true"), CanonicalValue.BooleanValue(true)),
                    CanonicalField("payload.name", ArgumentPresence.Entered("Todo"), CanonicalValue.StringValue("Todo")),
                ),
            ),
            listOf(parameter),
            AppFunctionComponentsMetadata(),
            objectTypes = mapOf("payload" to objectType),
        ) as ArgumentSerializationResult.Success
        val payload = checkNotNull(result.data.getAppFunctionData("payload"))
        assertTrue(payload.getBoolean("done"))
        assertEquals("Todo", payload.getString("name"))
    }

    @Test
    fun missingCanonicalTypedValueIsRejected() {
        val parameter = parameter("value", AppFunctionIntTypeMetadata(isNullable = false))
        val result = AppFunctionArgumentSerializer.serialize(
            FormSchema.Supported(listOf(FormFieldSchema("value", FormFieldKind.Scalar(FormScalarKind.INT), true, false))),
            CanonicalArguments(listOf(CanonicalField("value", ArgumentPresence.Entered("7")))),
            listOf(parameter),
            AppFunctionComponentsMetadata(),
        )
        assertTrue(result is ArgumentSerializationResult.Rejected)
    }

    private fun parameter(name: String, type: androidx.appfunctions.metadata.AppFunctionDataTypeMetadata) =
        AppFunctionParameterMetadata(name = name, isRequired = true, dataType = type)
}
