package io.github.ole.functions.api

import io.github.ole.functions.api.invocation.ResultEnvelope
import io.github.ole.functions.api.invocation.ResultValue
import io.github.ole.functions.api.validation.ConversionDiagnostic
import io.github.ole.functions.api.validation.ConversionLimitKind
import io.github.ole.functions.api.validation.ConversionLimits
import io.github.ole.functions.api.validation.ConversionReason
import io.github.ole.functions.api.value.JsonPointer
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.validation.StructuralType
import io.github.ole.functions.api.value.conversionNodeCount
import io.github.ole.functions.api.value.conversionPayloadByteCount
import io.github.ole.functions.api.value.utf8ByteCount

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PortableValueTest {
    @Test
    fun objectMembershipPreservesOmissionExplicitNullAndSortedIdentity() {
        val omitted = PortableValue.Object(mapOf("present" to PortableValue.StringValue("value")))
        val explicitNull = PortableValue.Object(
            linkedMapOf(
                "z" to PortableValue.BooleanValue(true),
                "present" to PortableValue.StringValue("value"),
                "missing" to PortableValue.Null,
            ),
        )
        val reordered = PortableValue.Object(
            linkedMapOf(
                "missing" to PortableValue.Null,
                "present" to PortableValue.StringValue("value"),
                "z" to PortableValue.BooleanValue(true),
            ),
        )

        assertFalse(omitted.fields.containsKey("missing"))
        assertTrue(explicitNull.fields.containsKey("missing"))
        assertEquals(PortableValue.Null, explicitNull.fields.getValue("missing"))
        assertEquals(explicitNull, reordered)
        assertEquals(listOf("missing", "present", "z"), explicitNull.fields.keys.toList())
        assertTrue(runCatching { PortableValue.Object(mapOf(" " to PortableValue.Null)) }.isFailure)
    }

    @Test
    fun portableCollectionsDoNotRetainOrExposeMutableState() {
        val sourceList = mutableListOf<PortableValue>(PortableValue.IntValue(1))
        val list = PortableValue.ListValue(sourceList)
        sourceList += PortableValue.IntValue(2)

        val sourceMap = linkedMapOf("first" to PortableValue.IntValue(1))
        val value = PortableValue.Object(sourceMap)
        sourceMap["second"] = PortableValue.IntValue(2)

        assertEquals(listOf(PortableValue.IntValue(1)), list.values)
        assertEquals(listOf("first"), value.fields.keys.toList())
        assertThrows(UnsupportedOperationException::class.java) {
            (list.values as MutableList).add(PortableValue.IntValue(3))
        }
        assertThrows(UnsupportedOperationException::class.java) {
            (value.fields as MutableMap)["third"] = PortableValue.IntValue(3)
        }
    }

    @Test
    fun serializableValuesRoundTripWithExactVariantsAndByteContentEquality() {
        val value = PortableValue.Object(
            mapOf(
                "values" to PortableValue.ListValue(
                    listOf(
                        PortableValue.Null,
                        PortableValue.IntValue(7),
                        PortableValue.LongValue(7L),
                        PortableValue.FloatValue(7f),
                        PortableValue.DoubleValue(7.0),
                        PortableValue.BooleanValue(true),
                        PortableValue.StringValue("é"),
                        PortableValue.BytesValue(byteArrayOf(1, 2, 3)),
                    ),
                ),
            ),
        )

        val json = Json.encodeToString(PortableValue.serializer(), value)
        val restored = Json.decodeFromString(PortableValue.serializer(), json)
        val bytes = PortableValue.BytesValue(byteArrayOf(1, 2, 3))

        assertEquals(value, restored)
        assertEquals(bytes, PortableValue.BytesValue(byteArrayOf(1, 2, 3)))
        assertEquals(bytes.hashCode(), PortableValue.BytesValue(byteArrayOf(1, 2, 3)).hashCode())
        assertNotEquals(PortableValue.IntValue(7), PortableValue.LongValue(7L))
        assertNotEquals(PortableValue.FloatValue(7f), PortableValue.DoubleValue(7.0))
    }

    @Test
    fun fixedLimitsUseUtf8BytesAndSeparateByteArrayPayloadAccounting() {
        val limits = ConversionLimits.V1

        assertEquals(16, limits.maxDepth)
        assertEquals(512, limits.maxNodes)
        assertEquals(128, limits.maxEntries)
        assertEquals(256, limits.maxKeyUtf8Bytes)
        assertEquals(16 * 1024, limits.maxStringUtf8Bytes)
        assertEquals(64 * 1024, limits.maxByteArrayBytes)
        assertEquals(128 * 1024, limits.maxPayloadBytes)
        assertEquals(2, utf8ByteCount("é"))
        assertEquals(1, conversionNodeCount(PortableValue.BytesValue(byteArrayOf(1, 2))))
        assertEquals(2, conversionPayloadByteCount(PortableValue.BytesValue(byteArrayOf(1, 2))))
    }

    @Test
    fun jsonPointersAndDiagnosticsAreStructuralAndRedacted() {
        val pointer = JsonPointer.root.child("a/b~c").index(0)
        val diagnostic = ConversionDiagnostic(
            pointer = pointer,
            reason = ConversionReason.LIMIT_EXCEEDED,
            structuralType = StructuralType.STRING,
            limit = ConversionLimitKind.STRING_UTF8_BYTES,
        )

        assertEquals("", JsonPointer.root.value)
        assertEquals("/a~1b~0c/0", pointer.value)
        assertEquals(ConversionReason.LIMIT_EXCEEDED, diagnostic.reason)
        assertEquals(StructuralType.STRING, diagnostic.structuralType)
        assertEquals(ConversionLimitKind.STRING_UTF8_BYTES, diagnostic.limit)
        assertFalse(diagnostic.toString().contains("secret-value"))
    }

    @Test
    fun jsonPointersRejectNonRfc6901Forms() {
        assertEquals("/a~1b~0c/", JsonPointer("/a~1b~0c/").value)
        listOf("not/a/pointer", "~0", "/dangling~", "/bad~2escape").forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) { JsonPointer(invalid) }
        }
    }

    @Test
    fun resultEnvelopeSupportsAnyPayloadAndSeparatesRootLoss() {
        val rootLoss = ResultValue.Loss(
            pointer = JsonPointer.root,
            reason = ConversionReason.ROOT_NOT_OBJECT,
            structuralType = StructuralType.STRING,
        )
        val envelope = ResultEnvelope(rootLoss = rootLoss)
        val local = ResultValue.Loss(
            pointer = JsonPointer.root.child("item"),
            reason = ConversionReason.SCHEMA_MISMATCH,
            structuralType = StructuralType.BYTES,
        )
        val localEnvelope = ResultEnvelope(
            payload = ResultValue.Object(mapOf("item" to local, "nullable" to ResultValue.Null)),
        )

        val scalarEnvelope = ResultEnvelope(payload = ResultValue.BooleanValue(true))

        assertTrue((envelope.payload as ResultValue.Object).fields.isEmpty())
        assertEquals(rootLoss, envelope.rootLoss)
        assertNull(localEnvelope.rootLoss)
        val localPayload = localEnvelope.payload as ResultValue.Object
        assertEquals(local, localPayload.fields.getValue("item"))
        assertEquals(ResultValue.Null, localPayload.fields.getValue("nullable"))
        assertEquals(ResultValue.BooleanValue(true), scalarEnvelope.payload)
        assertTrue(
            runCatching {
                ResultEnvelope(
                    payload = ResultValue.Object(mapOf("item" to local)),
                    rootLoss = rootLoss,
                )
            }.isFailure,
        )
        assertTrue(
            runCatching {
                ResultEnvelope(
                    rootLoss = rootLoss.copy(pointer = JsonPointer.root.child("wrong")),
                )
            }.isFailure,
        )
    }
}
