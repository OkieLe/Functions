package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.CanonicalArguments
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class InvocationRevalidatorTest {
    private val key = FunctionKey("provider.example", "create")
    private val request = ReviewedInvocation(
        functionKey = key,
        arguments = CanonicalArguments(emptyList()),
        token = AuthorizationToken("token"),
        contractFingerprint = "schema-v1",
    )

    @Test
    fun unchangedEnabledContractIsValid() = runTest {
        val result = InvocationRevalidator(
            readContractFingerprint = { "schema-v1" },
            readEnabled = { true },
        ).revalidate(request)
        assertEquals(InvocationRevalidationResult.Valid, result)
    }

    @Test
    fun changedContractBlocksBeforeDispatch() = runTest {
        val result = InvocationRevalidator(
            readContractFingerprint = { "schema-v2" },
            readEnabled = { true },
        ).revalidate(request)
        assertEquals(
            InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.CONTRACT_CHANGED),
            result,
        )
    }

    @Test
    fun missingOrDisabledTargetBlocks() = runTest {
        val missing = InvocationRevalidator({ null }, { true }).revalidate(request)
        assertEquals(
            InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.TARGET_MISSING),
            missing,
        )
        val disabled = InvocationRevalidator({ "schema-v1" }, { false }).revalidate(request)
        assertEquals(
            InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.TARGET_DISABLED),
            disabled,
        )
    }
}
