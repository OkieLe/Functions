package io.github.ole.funcexplorer.forms

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FormUiState(
    val schema: FormSchema,
    val draft: ArgumentDraft = ArgumentDraft(),
    val validation: FormValidationResult = FormValidationResult.Unsupported(
        UnsupportedSchema("", "Form has not been initialized"),
    ),
)

/** Owns only local draft and validation state; it has no execution or authorization capability. */
class FormViewModel(
    schema: FormSchema,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(
        FormUiState(schema = schema).revalidate(ArgumentDraft()),
    )
    val uiState: StateFlow<FormUiState> = mutableUiState.asStateFlow()

    fun setPresence(path: String, presence: ArgumentPresence) {
        update(path, presence)
    }

    fun setRaw(path: String, raw: String) {
        update(path, ArgumentPresence.Entered(raw))
    }

    fun omit(path: String) = setPresence(path, ArgumentPresence.Omitted)

    fun explicitNull(path: String) = setPresence(path, ArgumentPresence.ExplicitNull)

    private fun update(path: String, presence: ArgumentPresence) {
        val draft = mutableUiState.value.draft.copy(
            fields = mutableUiState.value.draft.fields + (path to presence),
        )
        mutableUiState.value = mutableUiState.value.revalidate(draft)
    }

    private fun FormUiState.revalidate(draft: ArgumentDraft): FormUiState = copy(
        draft = draft,
        validation = FormValidator.validate(schema, draft),
    )
}
