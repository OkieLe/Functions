package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import io.github.ole.funcexplorer.forms.FormValidationError
import io.github.ole.funcexplorer.forms.FormValidationResult
import io.github.ole.funcexplorer.forms.UnsupportedSchema
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationIntegrationTest {
    private val key = FunctionKey("provider.example", "create")

    @Test
    fun validCanonicalArgumentsPrepareImmutableReview() {
        val args = CanonicalArguments(
            listOf(CanonicalField("title", ArgumentPresence.Entered("Ship"), CanonicalValue.StringValue("Ship"))),
        )
        val prepared = prepareInvocationReview(key, FormValidationResult.Valid(args), "schema-v1")
        val ready = prepared as InvocationReviewPreparation.Ready
        assertEquals(key, ready.request.functionKey)
        assertEquals(args, ready.request.arguments)
        assertEquals("schema-v1", ready.request.contractFingerprint)
    }

    @Test
    fun invalidAndUnsupportedFormsCannotReachReview() {
        val invalid = prepareInvocationReview(
            key,
            FormValidationResult.Invalid(listOf(FormValidationError("title", "Required value missing"))),
            "schema-v1",
        )
        assertTrue(invalid is InvocationReviewPreparation.Blocked)
        val unsupported = prepareInvocationReview(
            key,
            FormValidationResult.Unsupported(UnsupportedSchema("items", "arrays are unsupported")),
            "schema-v1",
        )
        assertTrue(unsupported is InvocationReviewPreparation.Blocked)
    }
}
