package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationReviewViewModelTest {
    @Test
    fun reviewFreezesTargetArgumentsAndUsesEphemeralToken() {
        val args = CanonicalArguments(
            listOf(
                CanonicalField("title", ArgumentPresence.Entered("Ship"), CanonicalValue.StringValue("Ship")),
                CanonicalField("done", ArgumentPresence.Omitted),
            ),
        )
        val key = FunctionKey("provider.example", "create")
        val viewModel = InvocationReviewViewModel(key, args)

        val request = checkNotNull(viewModel.openReview())
        assertEquals(key, request.functionKey)
        assertEquals(args, request.arguments)
        assertNotEquals("", request.token.value)
        assertTrue(viewModel.openReview() == null)
        assertTrue(viewModel.discardReview())
        assertTrue(viewModel.state.value is InvocationReviewState.Editing)
    }

    @Test
    fun staleReviewMustReturnToEditing() {
        val viewModel = InvocationReviewViewModel(
            FunctionKey("provider.example", "create"),
            CanonicalArguments(emptyList()),
            contractFingerprint = "schema-v1",
        )
        viewModel.openReview()
        assertTrue(viewModel.blockStaleReview())
        assertTrue(viewModel.state.value is InvocationReviewState.Editing)
        assertTrue(viewModel.reviewedRequest() == null)
    }
}
