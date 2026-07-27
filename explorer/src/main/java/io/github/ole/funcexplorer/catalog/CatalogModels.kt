package io.github.ole.funcexplorer.catalog

import io.github.ole.funcexplorer.forms.FormSchema

data class FunctionKey(
    val packageName: String,
    val functionId: String,
)

sealed interface AdvertisedText {
    data class Value(val text: String) : AdvertisedText

    data object NotAdvertised : AdvertisedText
}

data class SchemaRow(
    val path: String,
    val type: String,
    val required: Boolean?,
    val nullable: Boolean,
    val description: AdvertisedText,
    val depth: Int,
    val note: String? = null,
)

data class FunctionMetadata(
    val applicationLabel: String,
    val description: AdvertisedText,
    val schema: AdvertisedText,
    val parameters: List<SchemaRow>,
    val response: List<SchemaRow>,
    val responseDescription: AdvertisedText,
    val scope: AdvertisedText,
    val deprecation: AdvertisedText,
    val enabled: Boolean,
)

data class CatalogFunction(
    val key: FunctionKey,
    val metadata: FunctionMetadata,
    val formSchema: FormSchema? = null,
) {
    val applicationLabel: String
        get() = metadata.applicationLabel
}

data class CatalogApplication(
    val label: String,
    val packageName: String,
    val functions: List<CatalogFunction>,
)

data class CatalogSnapshot(
    val applications: List<CatalogApplication>,
)

enum class CatalogFailure {
    PERMISSION,
    VISIBILITY,
    STALE_METADATA,
    PLATFORM_ERROR,
}

data class CatalogDiff(
    val added: Set<FunctionKey> = emptySet(),
    val removed: Set<FunctionKey> = emptySet(),
    val updated: Set<FunctionKey> = emptySet(),
) {
    val isEmpty: Boolean = added.isEmpty() && removed.isEmpty() && updated.isEmpty()
}
