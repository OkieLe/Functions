package io.github.ole.funcexplorer.catalog

import androidx.appfunctions.metadata.AppFunctionAllOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDeprecationMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionOneOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionParcelableTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionSchemaMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataNormalizerTest {
    private val normalizer = MetadataNormalizer()

    @Test
    fun unitBooleanBytesNumbersAndEnumsPreserveDeclaredParameterOrder() {
        val metadata = metadata(
            parameters = listOf(
                parameter("unit", AppFunctionUnitTypeMetadata(isNullable = false)),
                parameter("boolean", AppFunctionBooleanTypeMetadata(isNullable = true)),
                parameter("bytes", AppFunctionBytesTypeMetadata(isNullable = false)),
                parameter(
                    "intEnum",
                    AppFunctionIntTypeMetadata(
                        isNullable = false,
                        enumValues = linkedSetOf(20, 10),
                    ),
                ),
                parameter("long", AppFunctionLongTypeMetadata(isNullable = false)),
                parameter("float", AppFunctionFloatTypeMetadata(isNullable = false)),
                parameter("double", AppFunctionDoubleTypeMetadata(isNullable = true)),
                parameter(
                    "stringEnum",
                    AppFunctionStringTypeMetadata(
                        isNullable = false,
                        enumValues = linkedSetOf("zeta", "alpha"),
                    ),
                ),
            ),
        )

        val rows = normalizer.normalize(metadata, applicationLabel = "Provider").metadata.parameters

        assertEquals(
            listOf(
                row("unit", "Unit", required = true),
                row("boolean", "Boolean", required = true, nullable = true),
                row("bytes", "Bytes", required = true),
                row("intEnum", "Int", required = true, note = "Allowed values: 10, 20"),
                row("long", "Long", required = true),
                row("float", "Float", required = true),
                row("double", "Double", required = true, nullable = true),
                row(
                    "stringEnum",
                    "String",
                    required = true,
                    note = "Allowed values: alpha, zeta",
                ),
            ),
            rows,
        )
    }

    @Test
    fun arrayObjectAndNestedObjectUseStablePathsSortedChildrenAndExplicitFlags() {
        val nested = AppFunctionObjectTypeMetadata(
            properties = linkedMapOf(
                "zeta" to AppFunctionLongTypeMetadata(isNullable = false),
                "alpha" to AppFunctionBooleanTypeMetadata(isNullable = true),
            ),
            required = listOf("zeta"),
            qualifiedName = "sample.Nested",
            isNullable = false,
        )
        val root = AppFunctionObjectTypeMetadata(
            properties = linkedMapOf(
                "nested" to nested,
                "items" to AppFunctionArrayTypeMetadata(
                    itemType = AppFunctionStringTypeMetadata(isNullable = false),
                    isNullable = true,
                ),
            ),
            required = listOf("nested"),
            qualifiedName = "sample.Root",
            isNullable = false,
        )

        val rows = normalizer.normalize(
            metadata(parameters = listOf(parameter("payload", root, isRequired = false))),
            applicationLabel = "Provider",
        ).metadata.parameters

        assertEquals(
            listOf(
                row("payload", "Object", required = false, note = "sample.Root"),
                row("payload.items", "Array", required = false, nullable = true, depth = 1),
                row("payload.items[]", "String", required = null, depth = 2),
                row("payload.nested", "Object", required = true, depth = 1, note = "sample.Nested"),
                row(
                    "payload.nested.alpha",
                    "Boolean",
                    required = false,
                    nullable = true,
                    depth = 2,
                ),
                row("payload.nested.zeta", "Long", required = true, depth = 2),
            ),
            rows,
        )
    }

    @Test
    fun knownUnknownAndCyclicReferencesAreExplicitAndBounded() {
        val components = AppFunctionComponentsMetadata(
            dataTypes = mapOf(
                "Known" to AppFunctionObjectTypeMetadata(
                    properties = mapOf(
                        "value" to AppFunctionStringTypeMetadata(isNullable = false),
                    ),
                    required = listOf("value"),
                    qualifiedName = "sample.Known",
                    isNullable = false,
                ),
                "CycleA" to AppFunctionReferenceTypeMetadata(
                    referenceDataType = "CycleB",
                    isNullable = false,
                ),
                "CycleB" to AppFunctionReferenceTypeMetadata(
                    referenceDataType = "CycleA",
                    isNullable = false,
                ),
            ),
        )
        val metadata = metadata(
            parameters = listOf(
                parameter(
                    "known",
                    AppFunctionReferenceTypeMetadata("Known", isNullable = false),
                ),
                parameter(
                    "unknown",
                    AppFunctionReferenceTypeMetadata("Missing", isNullable = true),
                ),
                parameter(
                    "cycle",
                    AppFunctionReferenceTypeMetadata("CycleA", isNullable = false),
                ),
            ),
            components = components,
        )

        val rows = normalizer.normalize(metadata, applicationLabel = "Provider").metadata.parameters

        assertEquals(
            listOf(
                row("known", "Reference", required = true, note = "Reference: Known"),
                row("known.\$ref[Known]", "Object", required = null, depth = 1, note = "sample.Known"),
                row(
                    "known.\$ref[Known].value",
                    "String",
                    required = true,
                    depth = 2,
                ),
                row(
                    "unknown",
                    "Reference",
                    required = true,
                    nullable = true,
                    note = "Reference: Missing",
                ),
                row(
                    "unknown.\$ref[Missing]",
                    "Unknown",
                    required = null,
                    depth = 1,
                    note = "Unknown reference: Missing",
                ),
                row("cycle", "Reference", required = true, note = "Reference: CycleA"),
                row(
                    "cycle.\$ref[CycleA]",
                    "Reference",
                    required = null,
                    depth = 1,
                    note = "Reference: CycleB",
                ),
                row(
                    "cycle.\$ref[CycleA].\$ref[CycleB]",
                    "Reference",
                    required = null,
                    depth = 2,
                    note = "Reference: CycleA",
                ),
                row(
                    "cycle.\$ref[CycleA].\$ref[CycleB].\$ref[CycleA]",
                    "Reference",
                    required = null,
                    depth = 3,
                    note = "Cycle: CycleA",
                ),
            ),
            rows,
        )
        assertTrue(rows.size < 20)
    }

    @Test
    fun allOfOneOfAndParcelableEmitCompositionChildrenWithoutFlatteningIdentity() {
        val metadata = metadata(
            parameters = listOf(
                parameter(
                    "all",
                    AppFunctionAllOfTypeMetadata(
                        matchAll = listOf(
                            AppFunctionStringTypeMetadata(isNullable = false),
                            AppFunctionLongTypeMetadata(isNullable = true),
                        ),
                        qualifiedName = "sample.All",
                        isNullable = false,
                    ),
                ),
                parameter(
                    "one",
                    AppFunctionOneOfTypeMetadata(
                        matchOneOf = listOf(
                            AppFunctionBooleanTypeMetadata(isNullable = false),
                            AppFunctionDoubleTypeMetadata(isNullable = false),
                        ),
                        qualifiedName = "sample.One",
                        isNullable = true,
                    ),
                ),
                parameter(
                    "parcel",
                    AppFunctionParcelableTypeMetadata(
                        qualifiedName = "sample.Parcel",
                        isNullable = false,
                    ),
                ),
            ),
        )

        assertEquals(
            listOf(
                row("all", "AllOf", required = true, note = "sample.All"),
                row("all.allOf[0]", "String", required = null, depth = 1),
                row("all.allOf[1]", "Long", required = null, nullable = true, depth = 1),
                row("one", "OneOf", required = true, nullable = true, note = "sample.One"),
                row("one.oneOf[0]", "Boolean", required = null, depth = 1),
                row("one.oneOf[1]", "Double", required = null, depth = 1),
                row("parcel", "Parcelable", required = true, note = "sample.Parcel"),
            ),
            normalizer.normalize(metadata, applicationLabel = "Provider").metadata.parameters,
        )
    }

    @Test
    fun missingSectionsAreNotAdvertisedAndDeprecationRemainsDistinct() {
        val absent = normalizer.normalize(
            metadata(
                description = null,
                schema = null,
                deprecation = null,
            ),
            applicationLabel = "Provider",
        )
        assertEquals(AdvertisedText.NotAdvertised, absent.metadata.description)
        assertEquals(AdvertisedText.NotAdvertised, absent.metadata.schema)
        assertEquals(AdvertisedText.NotAdvertised, absent.metadata.responseDescription)
        assertEquals(
            listOf(row("response", "Unit", required = null)),
            absent.metadata.response,
        )
        assertEquals(AdvertisedText.NotAdvertised, absent.metadata.scope)
        assertEquals(AdvertisedText.NotAdvertised, absent.metadata.deprecation)

        val deprecated = normalizer.normalize(
            metadata(
                description = "Summary",
                deprecation = AppFunctionDeprecationMetadata("Use replacement"),
            ),
            applicationLabel = "Provider",
        )
        assertEquals(AdvertisedText.Value("Summary"), deprecated.metadata.description)
        assertEquals(
            AdvertisedText.Value("Use replacement"),
            deprecated.metadata.deprecation,
        )
        assertEquals(AdvertisedText.NotAdvertised, deprecated.metadata.scope)
    }

    @Test
    fun responseAndDescriptionsPreserveExactAdvertisedValues() {
        val responseType = AppFunctionObjectTypeMetadata(
            properties = mapOf("result" to AppFunctionIntTypeMetadata(isNullable = false)),
            required = listOf("result"),
            qualifiedName = "sample.Response",
            isNullable = false,
            description = "Response object",
        )
        val normalized = normalizer.normalize(
            metadata(
                parameters = listOf(
                    parameter(
                        "input",
                        AppFunctionStringTypeMetadata(
                            isNullable = false,
                            description = "Input value",
                        ),
                        description = "Parameter value",
                    ),
                ),
                response = AppFunctionResponseMetadata(
                    valueType = responseType,
                    description = "Response value",
                ),
                schema = AppFunctionSchemaMetadata("category", "operation", 3),
            ),
            applicationLabel = "Provider",
        )

        assertEquals(AdvertisedText.Value("category/operation@3"), normalized.metadata.schema)
        assertEquals(
            listOf(
                row(
                    "input",
                    "String",
                    required = true,
                    description = AdvertisedText.Value("Parameter value"),
                ),
            ),
            normalized.metadata.parameters,
        )
        assertEquals(AdvertisedText.Value("Response value"), normalized.metadata.responseDescription)
        assertEquals(
            listOf(
                row(
                    "response",
                    "Object",
                    required = null,
                    description = AdvertisedText.Value("Response object"),
                    note = "sample.Response",
                ),
                row("response.result", "Int", required = true, depth = 1),
            ),
            normalized.metadata.response,
        )
    }

    @Test
    fun deterministicEqualityIncludesEveryVisibleFunctionField() {
        val source = metadata(
            parameters = listOf(
                parameter("value", AppFunctionStringTypeMetadata(isNullable = false)),
            ),
            description = "Summary",
            schema = AppFunctionSchemaMetadata("category", "name", 1),
            deprecation = AppFunctionDeprecationMetadata("Old"),
        )
        val baseline = normalizer.normalize(source, applicationLabel = "Provider")

        assertEquals(baseline, normalizer.normalize(source, applicationLabel = "Provider"))
        assertNotEquals(
            baseline,
            baseline.copy(
                metadata = baseline.metadata.copy(applicationLabel = "Other"),
            ),
        )
        assertNotEquals(
            baseline,
            normalizer.normalize(
                metadata(
                    parameters = source.parameters,
                    description = "Changed",
                    schema = source.schema,
                    deprecation = source.deprecation,
                ),
                applicationLabel = "Provider",
            ),
        )
        assertNotEquals(
            baseline,
            baseline.copy(metadata = baseline.metadata.copy(enabled = false)),
        )
        assertNotEquals(
            baseline,
            baseline.copy(
                metadata = baseline.metadata.copy(
                    schema = AdvertisedText.Value("other/schema@2"),
                ),
            ),
        )
        assertNotEquals(
            baseline,
            baseline.copy(
                metadata = baseline.metadata.copy(
                    parameters = baseline.metadata.parameters + row(
                        "extra",
                        "Boolean",
                        required = false,
                    ),
                ),
            ),
        )
        assertNotEquals(
            baseline,
            baseline.copy(
                metadata = baseline.metadata.copy(scope = AdvertisedText.Value("Global")),
            ),
        )
        assertNotEquals(
            baseline,
            baseline.copy(
                metadata = baseline.metadata.copy(
                    deprecation = AdvertisedText.Value("Changed"),
                ),
            ),
        )
    }

    @Test
    fun unknownFutureSubtypeSeamProducesInertBoundedRow() {
        assertEquals(
            row(
                path = "future",
                type = "Unknown",
                required = true,
                nullable = true,
                description = AdvertisedText.Value("Future description"),
                note = "Unknown metadata type: FutureTypeMetadata",
            ),
            normalizer.unknownTypeRow(
                path = "future",
                required = true,
                nullable = true,
                description = "Future description",
                typeName = "FutureTypeMetadata",
                depth = 0,
            ),
        )
    }

    private fun metadata(
        parameters: List<AppFunctionParameterMetadata> = emptyList(),
        response: AppFunctionResponseMetadata =
            AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        components: AppFunctionComponentsMetadata = AppFunctionComponentsMetadata(),
        description: String? = null,
        schema: AppFunctionSchemaMetadata? = null,
        deprecation: AppFunctionDeprecationMetadata? = null,
        enabled: Boolean = true,
    ): AppFunctionMetadata {
        val base = {
            AppFunctionMetadata(
                id = "function.id",
                packageName = "sample.provider",
                isEnabled = enabled,
                schema = schema,
                parameters = parameters,
                response = response,
                components = components,
            )
        }
        return when {
            description != null && deprecation != null -> AppFunctionMetadata(
                id = "function.id",
                packageName = "sample.provider",
                isEnabled = enabled,
                schema = schema,
                parameters = parameters,
                response = response,
                components = components,
                description = description,
                deprecation = deprecation,
            )
            description != null -> AppFunctionMetadata(
                id = "function.id",
                packageName = "sample.provider",
                isEnabled = enabled,
                schema = schema,
                parameters = parameters,
                response = response,
                components = components,
                description = description,
            )
            deprecation != null -> AppFunctionMetadata(
                id = "function.id",
                packageName = "sample.provider",
                isEnabled = enabled,
                schema = schema,
                parameters = parameters,
                response = response,
                components = components,
                deprecation = deprecation,
            )
            else -> base()
        }
    }

    private fun parameter(
        name: String,
        type: androidx.appfunctions.metadata.AppFunctionDataTypeMetadata,
        isRequired: Boolean = true,
        description: String? = null,
    ) = if (description == null) {
        AppFunctionParameterMetadata(
            name = name,
            isRequired = isRequired,
            dataType = type,
        )
    } else {
        AppFunctionParameterMetadata(
            name = name,
            isRequired = isRequired,
            dataType = type,
            description = description,
        )
    }

    private fun row(
        path: String,
        type: String,
        required: Boolean?,
        nullable: Boolean = false,
        description: AdvertisedText = AdvertisedText.NotAdvertised,
        depth: Int = 0,
        note: String? = null,
    ) = SchemaRow(
        path = path,
        type = type,
        required = required,
        nullable = nullable,
        description = description,
        depth = depth,
        note = note,
    )
}
