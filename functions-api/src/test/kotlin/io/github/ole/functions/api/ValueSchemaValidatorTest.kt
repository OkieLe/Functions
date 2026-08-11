package io.github.ole.functions.api

import io.github.ole.functions.api.validation.ArgumentPreflightResult
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.contract.CollectionBudgetKind
import io.github.ole.functions.api.contract.CollectionTruncation
import io.github.ole.functions.api.validation.ConversionLimitKind
import io.github.ole.functions.api.validation.ConversionReason
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ParameterNode
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.contract.ScalarKind
import io.github.ole.functions.api.validation.ValueSchemaValidator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValueSchemaValidatorTest {
    @Test
    fun validatesExactScalarKindsThroughComponentsAndPreservesSchemaValidNull() {
        val metadata = CallableMetadata(
            parameters = listOf(
                ParameterNode("request", true, MetadataNode.Reference("Request")),
            ),
            components = mapOf(
                "Request" to MetadataNode.Object(
                    properties = mapOf(
                        "count" to MetadataNode.Scalar(ScalarKind.INTEGER),
                        "nullable" to MetadataNode.Scalar(ScalarKind.STRING, nullable = true),
                        "items" to MetadataNode.Array(MetadataNode.Scalar(ScalarKind.LONG)),
                    ),
                    requiredNames = setOf("count", "nullable", "items"),
                ),
            ),
        )
        val valid = PortableValue.Object(
            mapOf(
                "request" to PortableValue.Object(
                    mapOf(
                        "count" to PortableValue.IntValue(7),
                        "nullable" to PortableValue.Null,
                        "items" to PortableValue.ListValue(listOf(PortableValue.LongValue(9))),
                    ),
                ),
            ),
        )

        assertTrue(ValueSchemaValidator.validate(metadata, valid) is ArgumentPreflightResult.Accepted)
        assertRejected(
            metadata,
            valid.copyField("request", PortableValue.Object(mapOf("count" to PortableValue.LongValue(7)))),
            "/request/count",
            ConversionReason.SCHEMA_MISMATCH,
        )
    }

    @Test
    fun rejectsMissingUnknownAndNonNullableFieldsInLexicographicOrderWithEscapedPaths() {
        val metadata = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "request",
                    true,
                    MetadataNode.Object(
                        properties = mapOf(
                            "a/b~c" to MetadataNode.Scalar(ScalarKind.STRING),
                            "required" to MetadataNode.Scalar(ScalarKind.BOOLEAN),
                        ),
                        requiredNames = setOf("required"),
                    ),
                ),
            ),
        )

        assertRejected(
            metadata,
            PortableValue.Object(mapOf("request" to PortableValue.Object(mapOf("z" to PortableValue.StringValue("secret-value"))))),
            "/request/required",
            ConversionReason.SCHEMA_MISMATCH,
        )
        assertRejected(
            metadata,
            PortableValue.Object(
                mapOf("request" to PortableValue.Object(mapOf("a/b~c" to PortableValue.Null, "unknown" to PortableValue.StringValue("secret-value"), "required" to PortableValue.BooleanValue(true)))),
            ),
            "/request/a~1b~0c",
            ConversionReason.SCHEMA_MISMATCH,
        )
    }

    @Test
    fun rejectsNonFiniteNumbersAndMalformedUnsupportedOrRecursiveSchemasWithoutPayloadDisclosure() {
        val floatMetadata = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "value",
                    true,
                    MetadataNode.Scalar(ScalarKind.FLOAT)
                )
            )
        )
        assertRejected(floatMetadata, PortableValue.Object(mapOf("value" to PortableValue.FloatValue(Float.NaN))), "/value", ConversionReason.NON_FINITE_NUMBER)

        val recursive = CallableMetadata(
            parameters = listOf(ParameterNode("value", true, MetadataNode.Reference("Loop"))),
            components = mapOf("Loop" to MetadataNode.Reference("Loop")),
        )
        val diagnostic = (ValueSchemaValidator.validate(recursive, PortableValue.Object(mapOf("value" to PortableValue.StringValue("secret-value")))) as ArgumentPreflightResult.Rejected).diagnostic
        assertEquals("/value", diagnostic.pointer.value)
        assertEquals(ConversionReason.UNSUPPORTED_VALUE, diagnostic.reason)
        assertFalse(diagnostic.toString().contains("secret-value"))

        val truncated = CallableMetadata(
            parametersTruncation = CollectionTruncation(
                "parameters",
                CollectionBudgetKind.PARAMETERS,
                1
            )
        )
        assertRejected(truncated, PortableValue.Object(emptyMap()), "", ConversionReason.UNSUPPORTED_VALUE)
    }

    @Test
    fun rejectsConstraintsAndEveryFixedLimitBeforeAcceptingAnyPartialTree() {
        val constrained = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "value",
                    true,
                    MetadataNode.Scalar(
                        ScalarKind.STRING,
                        minLength = 2,
                        maxLength = 3,
                        pattern = "[a-z]+"
                    )
                )
            ),
        )
        assertRejected(constrained, PortableValue.Object(mapOf("value" to PortableValue.StringValue("A"))), "/value", ConversionReason.SCHEMA_MISMATCH)

        val stringSchema = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "value",
                    true,
                    MetadataNode.Scalar(ScalarKind.STRING)
                )
            )
        )
        assertRejected(stringSchema, PortableValue.Object(mapOf("value" to PortableValue.StringValue("é".repeat(8_193)))), "/value", ConversionReason.LIMIT_EXCEEDED, ConversionLimitKind.STRING_UTF8_BYTES)

        val objectSchema = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "value",
                    true,
                    MetadataNode.Object(emptyMap())
                )
            )
        )
        assertRejected(objectSchema, PortableValue.Object(mapOf("value" to PortableValue.Object(mapOf("x".repeat(257) to PortableValue.StringValue("secret-value"))))), "/value/${"x".repeat(257)}", ConversionReason.LIMIT_EXCEEDED, ConversionLimitKind.KEY_UTF8_BYTES)
    }

    @Test
    fun reportsListIndexesAndSchemaCompositionFailuresDeterministically() {
        val arrayMetadata = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "values",
                    true,
                    MetadataNode.Array(MetadataNode.Scalar(ScalarKind.INTEGER))
                )
            )
        )
        assertRejected(
            arrayMetadata,
            PortableValue.Object(mapOf("values" to PortableValue.ListValue(listOf(PortableValue.IntValue(1), PortableValue.LongValue(2))))),
            "/values/1",
            ConversionReason.SCHEMA_MISMATCH,
        )

        val composition = CallableMetadata(
            parameters = listOf(
                ParameterNode(
                    "value",
                    true,
                    MetadataNode.AllOf(
                        children = listOf(
                            MetadataNode.Scalar(ScalarKind.STRING),
                            MetadataNode.Scalar(ScalarKind.INTEGER)
                        )
                    )
                )
            )
        )
        assertRejected(composition, PortableValue.Object(mapOf("value" to PortableValue.StringValue("secret-value"))), "/value", ConversionReason.UNSUPPORTED_VALUE)
    }

    private fun PortableValue.Object.copyField(name: String, value: PortableValue): PortableValue.Object =
        PortableValue.Object(fields + (name to value))

    private fun assertRejected(
        metadata: CallableMetadata,
        arguments: PortableValue.Object,
        pointer: String,
        reason: ConversionReason,
        limit: ConversionLimitKind? = null,
    ) {
        val result = ValueSchemaValidator.validate(metadata, arguments)
        assertTrue(result is ArgumentPreflightResult.Rejected)
        val diagnostic = (result as ArgumentPreflightResult.Rejected).diagnostic
        assertEquals(pointer, diagnostic.pointer.value)
        assertEquals(reason, diagnostic.reason)
        assertEquals(limit, diagnostic.limit)
    }
}
