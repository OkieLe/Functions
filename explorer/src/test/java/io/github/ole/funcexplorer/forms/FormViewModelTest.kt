package io.github.ole.funcexplorer.forms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormViewModelTest {
    @Test
    fun preservesMetadataOrderAndRevalidatesDraft() {
        val schema = FormSchema.Supported(
            listOf(
                FormFieldSchema("title", FormFieldKind.Scalar(FormScalarKind.STRING), true, false),
                FormFieldSchema("done", FormFieldKind.Scalar(FormScalarKind.BOOLEAN), false, false),
            ),
        )
        val viewModel = FormViewModel(schema)

        viewModel.setRaw("title", "Ship")
        val state = viewModel.uiState.value
        assertEquals(listOf("title", "done"), schema.fields.map(FormFieldSchema::path))
        assertEquals(ArgumentPresence.Entered("Ship"), state.draft.presence("title"))
        assertTrue(state.validation is FormValidationResult.Valid)
    }

    @Test
    fun unsupportedSchemaRemainsBlocked() {
        val viewModel = FormViewModel(FormSchema.Unsupported(UnsupportedSchema("items", "arrays are not supported")))
        assertTrue(viewModel.uiState.value.validation is FormValidationResult.Unsupported)
    }
}
