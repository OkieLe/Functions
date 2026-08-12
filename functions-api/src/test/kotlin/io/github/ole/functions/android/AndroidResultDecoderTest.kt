package io.github.ole.functions.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import io.github.ole.functions.android.internal.invocation.AndroidInvocationBridge
import io.github.ole.functions.android.internal.invocation.AndroidResultDecoder
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.validation.ConversionLimitKind
import io.github.ole.functions.api.validation.ConversionReason
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ResponseNode
import io.github.ole.functions.api.invocation.ResultValue
import io.github.ole.functions.api.contract.ScalarKind
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidResultDecoderTest {
    @Test fun decodesExactPhysicalNumericKindsAndSupportedValues() {
        val decoded = AndroidResultDecoder.decode(document(
            longs = arrayOf("int" to longArrayOf(7), "long" to longArrayOf(8L)),
            doubles = arrayOf("float" to doubleArrayOf(1.5), "double" to doubleArrayOf(2.5)),
            bytes = arrayOf("bytes" to byteArrayOf(1, 2)),
            strings = arrayOf("string" to arrayOf("text")),
            booleans = arrayOf("boolean" to booleanArrayOf(true)),
        ), response(
            "int" to scalar(ScalarKind.INTEGER), "long" to scalar(ScalarKind.LONG),
            "float" to scalar(ScalarKind.FLOAT), "double" to scalar(ScalarKind.DOUBLE),
            "bytes" to scalar(ScalarKind.BYTES), "string" to scalar(ScalarKind.STRING),
            "boolean" to scalar(ScalarKind.BOOLEAN),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertEquals(ResultValue.IntValue(7), payload.fields["int"])
        assertEquals(ResultValue.LongValue(8L), payload.fields["long"])
        assertEquals(ResultValue.FloatValue(1.5f), payload.fields["float"])
        assertEquals(ResultValue.DoubleValue(2.5), payload.fields["double"])
        assertEquals(ResultValue.StringValue("text"), payload.fields["string"])
        assertEquals(ResultValue.BooleanValue(true), payload.fields["boolean"])
        assertArrayEquals(byteArrayOf(1, 2), (payload.fields["bytes"] as ResultValue.BytesValue).value)
        assertNull(decoded.rootLoss)
    }

    @Test fun preservesAbsentFieldsAndExplicitObjectAndListNulls() {
        val decoded = AndroidResultDecoder.decodeRaw(mapOf(
            "child" to mapOf("label" to null),
            "items" to listOf(1L, null),
        ), response(
            "missing" to scalar(ScalarKind.STRING),
            "child" to MetadataNode.Object(mapOf("label" to scalar(ScalarKind.STRING)), nullable = true),
            "items" to MetadataNode.Array(scalar(ScalarKind.INTEGER)),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertFalse(payload.fields.containsKey("missing"))
        assertEquals(ResultValue.Object(mapOf("label" to ResultValue.Null)), payload.fields["child"])
        assertEquals(ResultValue.ListValue(listOf(ResultValue.IntValue(1), ResultValue.Null)), payload.fields["items"])
    }

    @Test fun decodesNestedGenericDocumentsAndDocumentLists() {
        val child = document(strings = arrayOf("name" to arrayOf("nested")))
        val decoded = AndroidResultDecoder.decode(document(documents = arrayOf("child" to arrayOf(child), "children" to arrayOf(child))), response(
            "child" to MetadataNode.Object(mapOf("name" to scalar(ScalarKind.STRING))),
            "children" to MetadataNode.Array(MetadataNode.Object(mapOf("name" to scalar(ScalarKind.STRING)))),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertEquals(ResultValue.Object(mapOf("name" to ResultValue.StringValue("nested"))), payload.fields["child"])
        assertEquals(ResultValue.ListValue(listOf(ResultValue.Object(mapOf("name" to ResultValue.StringValue("nested"))))), payload.fields["children"])
    }

    @Test fun retainsSiblingsAndMakesMalformedUnsupportedAndMismatchedBranchesLocalLosses() {
        val decoded = AndroidResultDecoder.decode(document(
            strings = arrayOf("good" to arrayOf("safe"), "wrong" to arrayOf("not-a-number"), "secret/value" to arrayOf("private-value")),
            longs = arrayOf("unsupported" to longArrayOf(4)),
        ), response(
            "good" to scalar(ScalarKind.STRING),
            "wrong" to scalar(ScalarKind.INTEGER),
            "secret/value" to MetadataNode.Parcelable("example.Secret"),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertEquals(ResultValue.StringValue("safe"), payload.fields["good"])
        assertLoss(payload.fields.getValue("wrong"), "/wrong", ConversionReason.SCHEMA_MISMATCH)
        assertLoss(payload.fields.getValue("secret/value"), "/secret~1value", ConversionReason.UNSUPPORTED_VALUE)
        assertLoss(payload.fields.getValue("unsupported"), "/unsupported", ConversionReason.SCHEMA_MISMATCH)
    }

    @Test fun rejectsInvalidNumericKindsAndNonFiniteValuesWithoutLeakingValues() {
        val decoded = AndroidResultDecoder.decode(document(
            longs = arrayOf("intOverflow" to longArrayOf(Int.MAX_VALUE.toLong() + 1)),
            doubles = arrayOf("floatOverflow" to doubleArrayOf(Double.MAX_VALUE), "nonFinite" to doubleArrayOf(Double.NaN)),
        ), response(
            "intOverflow" to scalar(ScalarKind.INTEGER),
            "floatOverflow" to scalar(ScalarKind.FLOAT),
            "nonFinite" to scalar(ScalarKind.DOUBLE),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertLoss(payload.fields.getValue("intOverflow"), "/intOverflow", ConversionReason.SCHEMA_MISMATCH)
        assertLoss(payload.fields.getValue("floatOverflow"), "/floatOverflow", ConversionReason.SCHEMA_MISMATCH)
        val nonFinite = payload.fields.getValue("nonFinite") as ResultValue.Loss
        assertEquals(ConversionReason.NON_FINITE_NUMBER, nonFinite.reason)
        assertFalse(nonFinite.toString().contains("NaN"))
    }

    @Test fun decodesScalarRoot() {
        val decoded = AndroidResultDecoder.decodeRaw(longArrayOf(1), scalar(ScalarKind.LONG))

        assertEquals(ResultValue.LongValue(1), decoded.payload)
        assertNull(decoded.rootLoss)
    }

    @Test fun decodeSuccessUnwrapsScalarPlatformReturnValue() {
        val resultDocument = GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema")
            .setPropertyBoolean(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE, true)
            .build()
        val descriptor = FunctionDescriptor.fromContract(
            CallableContract(
                packageName = "com.example.smokeprovider",
                functionId = "proveCrossPackageExecution",
                scope = FunctionScope.GLOBAL,
                enabledAtDiscovery = true,
                metadata = CallableMetadata(response = ResponseNode(scalar(ScalarKind.BOOLEAN))),
            ),
        )

        val outcome = AndroidInvocationBridge.decodeSuccess(ExecuteAppFunctionResponse(resultDocument), descriptor)

        assertEquals(ResultValue.BooleanValue(true), outcome.result.payload)
        assertNull(outcome.result.rootLoss)
    }

    @Test fun referenceAndCompositionFailuresAreLocalAndRedacted() {
        val decoded = AndroidResultDecoder.decode(document(strings = arrayOf("reference" to arrayOf("x"), "composition" to arrayOf("y"))), response(
            "reference" to MetadataNode.Reference("unknown"),
            "composition" to MetadataNode.OneOf(children = listOf(scalar(ScalarKind.STRING))),
        ))

        val payload = decoded.payload as ResultValue.Object
        assertLoss(payload.fields.getValue("reference"), "/reference", ConversionReason.UNSUPPORTED_VALUE)
        assertLoss(payload.fields.getValue("composition"), "/composition", ConversionReason.UNSUPPORTED_VALUE)
    }

    @Test fun emitsOneBudgetLossAtOffendingSubtreeWhileRetainingEarlierSibling() {
        val decoded = AndroidResultDecoder.decode(document(
            strings = arrayOf("a" to arrayOf("safe"), "b" to arrayOf("x".repeat(16 * 1024 + 1)), "c" to arrayOf("also-safe")),
        ), response("a" to scalar(ScalarKind.STRING), "b" to scalar(ScalarKind.STRING), "c" to scalar(ScalarKind.STRING)))

        val payload = decoded.payload as ResultValue.Object
        assertEquals(ResultValue.StringValue("safe"), payload.fields["a"])
        assertLoss(payload.fields.getValue("b"), "/b", ConversionReason.LIMIT_EXCEEDED, ConversionLimitKind.STRING_UTF8_BYTES)
        assertEquals(ResultValue.StringValue("also-safe"), payload.fields["c"])
    }

    private fun response(vararg fields: Pair<String, MetadataNode>) = MetadataNode.Object(fields.toMap())
    private fun scalar(kind: ScalarKind) = MetadataNode.Scalar(kind)

    private fun document(
        longs: Array<Pair<String, LongArray>> = emptyArray(),
        doubles: Array<Pair<String, DoubleArray>> = emptyArray(),
        strings: Array<Pair<String, Array<String>>> = emptyArray(),
        booleans: Array<Pair<String, BooleanArray>> = emptyArray(),
        bytes: Array<Pair<String, ByteArray>> = emptyArray(),
        documents: Array<Pair<String, Array<GenericDocument>>> = emptyArray(),
    ): GenericDocument {
        val builder = GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema")
        longs.forEach { (name, values) -> builder.setPropertyLong(name, *values) }
        doubles.forEach { (name, values) -> builder.setPropertyDouble(name, *values) }
        strings.forEach { (name, values) -> builder.setPropertyString(name, *values) }
        booleans.forEach { (name, values) -> builder.setPropertyBoolean(name, *values) }
        bytes.forEach { (name, values) -> builder.setPropertyBytes(name, values) }
        documents.forEach { (name, values) -> builder.setPropertyDocument(name, *values) }
        return builder.build()
    }

    private fun assertLoss(value: ResultValue, pointer: String, reason: ConversionReason, limit: ConversionLimitKind? = null) {
        assertTrue("Expected loss but was $value", value is ResultValue.Loss)
        value as ResultValue.Loss
        assertEquals(pointer, value.pointer.value)
        assertEquals(reason, value.reason)
        assertEquals(limit, value.limit)
    }
}
