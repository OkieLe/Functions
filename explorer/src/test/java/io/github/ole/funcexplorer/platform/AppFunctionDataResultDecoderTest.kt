package io.github.ole.funcexplorer.platform

import io.github.ole.funcexplorer.invocation.RawInvocationValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFunctionDataResultDecoderTest {
    private val decoder = AppFunctionDataResultDecoder(maxNodes = 32)

    @Test
    fun decodesPlatformNumberVariantsAsBoundedNumbers() {
        val result = decoder.decodeRaw(listOf(1, 2.5f, 3.0, 4.toShort()))

        assertEquals(
            RawInvocationValue.ListValue(
                listOf(
                    RawInvocationValue.NumberValue("1"),
                    RawInvocationValue.NumberValue("2.5"),
                    RawInvocationValue.NumberValue("3.0"),
                    RawInvocationValue.NumberValue("4"),
                ),
            ),
            result,
        )
    }

    @Test
    fun decodesIterableContainersAndPreservesUnsafeByteArraysAsUnsupported() {
        val iterable = sequenceOf("a", "b").asIterable()
        val result = decoder.decodeRaw(iterable)
        assertEquals(
            RawInvocationValue.ListValue(
                listOf(
                    RawInvocationValue.StringValue("a"),
                    RawInvocationValue.StringValue("b"),
                ),
            ),
            result,
        )

        val bytes = decoder.decodeRaw(byteArrayOf(1, 2))
        assertTrue(bytes is RawInvocationValue.UnsupportedValue)
    }
}
