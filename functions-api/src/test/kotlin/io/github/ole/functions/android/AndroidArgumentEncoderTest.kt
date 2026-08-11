package io.github.ole.functions.android

import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.functions.android.internal.invocation.AndroidArgumentCompiler
import io.github.ole.functions.android.internal.invocation.AndroidArgumentCodec
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.validation.ConversionReason
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ParameterNode
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.contract.ScalarKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidArgumentEncoderTest {
    @Test fun encodesExactScalarKindsBytesNestedDataAndSupportedContainers() {
        val encoded = AndroidArgumentCodec.encode(metadata(), PortableValue.Object(mapOf(
            "int" to PortableValue.IntValue(1), "long" to PortableValue.LongValue(2L),
            "float" to PortableValue.FloatValue(3.5f), "double" to PortableValue.DoubleValue(4.5),
            "string" to PortableValue.StringValue("text"), "boolean" to PortableValue.BooleanValue(true),
            "bytes" to PortableValue.BytesValue(byteArrayOf(1, 2)),
            "nested" to PortableValue.Object(mapOf("label" to PortableValue.StringValue("child"))),
            "ints" to PortableValue.ListValue(listOf(PortableValue.IntValue(7), PortableValue.IntValue(8))),
            "strings" to PortableValue.ListValue(listOf(PortableValue.StringValue("a"), PortableValue.StringValue("b"))),
        )))

        assertTrue(encoded is AndroidArgumentCodec.Result.Encoded)
        val data = (encoded as AndroidArgumentCodec.Result.Encoded).data
        assertEquals(1, data.getInt("int"))
        assertEquals(2L, data.getLong("long"))
        assertEquals(3.5f, data.getFloat("float"), 0f)
        assertEquals(4.5, data.getDouble("double"), 0.0)
        assertEquals("text", data.getString("string"))
        assertTrue(data.getBoolean("boolean"))
        assertArrayEquals(byteArrayOf(1, 2), data.getByteArray("bytes"))
        assertEquals("child", requireNotNull(data.getAppFunctionData("nested")).getString("label"))
        assertArrayEquals(intArrayOf(7, 8), data.getIntArray("ints"))
        assertEquals(listOf("a", "b"), data.getStringList("strings"))
    }

    @Test fun omissionDoesNotWriteAFieldAndExplicitNullIsRejectedBeforeEncoding() {
        val omitted = AndroidArgumentCodec.encode(metadata(), PortableValue.Object(mapOf("int" to PortableValue.IntValue(1))))
        assertTrue(omitted is AndroidArgumentCodec.Result.Encoded)
        assertFalse((omitted as AndroidArgumentCodec.Result.Encoded).data.containsKey("string"))

        val nullResult = AndroidArgumentCodec.encode(metadata(), PortableValue.Object(mapOf("string" to PortableValue.Null)))
        assertTrue(nullResult is AndroidArgumentCodec.Result.Rejected)
        val diagnostic = (nullResult as AndroidArgumentCodec.Result.Rejected).diagnostic
        assertEquals(ConversionReason.PLATFORM_NULL_UNREPRESENTABLE, diagnostic.reason)
        assertEquals("/string", diagnostic.pointer.value)
    }

    @Test fun compilerOwnsPortableAndAndroidCompatibilityPolicies() {
        val descriptor = FunctionDescriptor.fromContract(
            CallableContract(
                packageName = "com.example.target",
                functionId = "function",
                scope = FunctionScope.GLOBAL,
                enabledAtDiscovery = true,
                metadata = CallableMetadata(
                    parameters = listOf(
                        ParameterNode("string", false, MetadataNode.Scalar(ScalarKind.STRING, nullable = true)),
                    ),
                ),
            ),
        )
        val raw = AppFunctionMetadata(
            id = "function",
            packageName = "com.example.target",
            isEnabled = true,
            schema = null,
            parameters = listOf(AppFunctionParameterMetadata("string", false, AppFunctionStringTypeMetadata(true))),
            response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        )

        val compiled = AndroidArgumentCompiler.compile(
            descriptor,
            raw,
            PortableValue.Object(mapOf("string" to PortableValue.Null)),
        )

        assertTrue(compiled is AndroidArgumentCompiler.Result.Rejected)
        assertEquals(
            ConversionReason.PLATFORM_NULL_UNREPRESENTABLE,
            (compiled as AndroidArgumentCompiler.Result.Rejected).diagnostic.reason,
        )
    }

    private fun metadata(): AppFunctionMetadata = AppFunctionMetadata(
        id = "function", packageName = "target", isEnabled = true, schema = null,
        parameters = listOf(
            AppFunctionParameterMetadata("int", false, AppFunctionIntTypeMetadata(false)),
            AppFunctionParameterMetadata("long", false, AppFunctionLongTypeMetadata(false)),
            AppFunctionParameterMetadata("float", false, AppFunctionFloatTypeMetadata(false)),
            AppFunctionParameterMetadata("double", false, AppFunctionDoubleTypeMetadata(false)),
            AppFunctionParameterMetadata("string", false, AppFunctionStringTypeMetadata(false)),
            AppFunctionParameterMetadata("boolean", false, AppFunctionBooleanTypeMetadata(false)),
            AppFunctionParameterMetadata("bytes", false, AppFunctionBytesTypeMetadata(false)),
            AppFunctionParameterMetadata("nested", false, AppFunctionObjectTypeMetadata(mapOf("label" to AppFunctionStringTypeMetadata(false)), emptyList(), null, false)),
            AppFunctionParameterMetadata("ints", false, AppFunctionArrayTypeMetadata(AppFunctionIntTypeMetadata(false), false)),
            AppFunctionParameterMetadata("strings", false, AppFunctionArrayTypeMetadata(AppFunctionStringTypeMetadata(false), false)),
        ),
        response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        components = AppFunctionComponentsMetadata(),
    )
}
