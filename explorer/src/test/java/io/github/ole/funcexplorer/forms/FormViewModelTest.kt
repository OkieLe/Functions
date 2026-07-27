package io.github.ole.funcexplorer.forms

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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
        assertIs<FormValidationResult.Valid>(state.validation)
    }

    @Test
    fun unsupportedSchemaRemainsBlocked() {
        val viewModel = FormViewModel(FormSchema.Unsupported(UnsupportedSchema("items", "arrays are not supported")))
        assertIs<FormValidationResult.Unsupported>(viewModel.uiState.value.validation)
    }
}
