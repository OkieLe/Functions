package io.github.ole.funcexplorer.catalog

import androidx.appfunctions.metadata.AppFunctionAllOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionOneOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParcelableTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.funcexplorer.forms.FormFieldKind
import io.github.ole.funcexplorer.forms.FormFieldSchema
import io.github.ole.funcexplorer.forms.FormScalarKind
import io.github.ole.funcexplorer.forms.FormSchema
import io.github.ole.funcexplorer.forms.UnsupportedSchema

/**
 * The single alpha10 metadata boundary for the catalog domain.
 *
 * AndroidX preview values are flattened into inert, immutable Explorer values before they can
 * reach repository or presentation state.
 */
class MetadataNormalizer {
    /**
     * Converts parameters into the deliberately closed Phase 8 input boundary.
     *
     * Unlike [normalize], this method rejects the complete schema at the first unsupported
     * path. The UI must never receive a partial form for a contract it cannot serialize.
     */
    fun normalizeFormSchema(source: AppFunctionMetadata): FormSchema {
        val fields = mutableListOf<FormFieldSchema>()
        source.parameters.forEach { parameter ->
            when (val result = formField(
                path = parameter.name,
                type = parameter.dataType,
                required = parameter.isRequired,
                depth = 0,
            )) {
                is FormFieldResult.Supported -> fields += result.field
                is FormFieldResult.Unsupported -> return FormSchema.Unsupported(result.issue)
            }
        }
        return FormSchema.Supported(fields)
    }

    fun normalize(
        source: AppFunctionMetadata,
        applicationLabel: String,
    ): CatalogFunction {
        val components = source.components
        return CatalogFunction(
            key = FunctionKey(
                packageName = source.packageName,
                functionId = source.id,
            ),
            metadata = FunctionMetadata(
                applicationLabel = applicationLabel,
                description = advertised(source.description),
                schema = source.schema?.let {
                    AdvertisedText.Value("${it.category}/${it.name}@${it.version}")
                } ?: AdvertisedText.NotAdvertised,
                parameters = source.parameters.flatMap { parameter ->
                    rows(
                        path = parameter.name,
                        type = parameter.dataType,
                        required = parameter.isRequired,
                        depth = 0,
                        descriptionOverride = parameter.description,
                        components = components,
                        visitedReferences = emptySet(),
                    )
                },
                response = source.response?.let { response ->
                    rows(
                        path = "response",
                        type = response.valueType,
                        required = null,
                        depth = 0,
                        descriptionOverride = null,
                        components = components,
                        visitedReferences = emptySet(),
                    )
                }.orEmpty(),
                responseDescription = advertised(source.response?.description),
                scope = AdvertisedText.NotAdvertised,
                deprecation = advertised(source.deprecation?.message),
                enabled = source.isEnabled,
            ),
            formSchema = normalizeFormSchema(source),
        )
    }

    private fun rows(
        path: String,
        type: AppFunctionDataTypeMetadata,
        required: Boolean?,
        depth: Int,
        descriptionOverride: String?,
        components: AppFunctionComponentsMetadata,
        visitedReferences: Set<String>,
    ): List<SchemaRow> {
        val description = advertised(
            descriptionOverride?.takeIf { it.isNotEmpty() } ?: type.description,
        )
        val row = SchemaRow(
            path = path,
            type = typeLabel(type),
            required = required,
            nullable = type.isNullable,
            description = description,
            depth = depth,
            note = note(type),
        )

        val children = when (type) {
            is AppFunctionArrayTypeMetadata -> rows(
                path = "$path[]",
                type = type.itemType,
                required = null,
                depth = depth + 1,
                descriptionOverride = null,
                components = components,
                visitedReferences = visitedReferences,
            )
            is AppFunctionObjectTypeMetadata -> type.properties
                .toSortedMap()
                .flatMap { (name, child) ->
                    rows(
                        path = "$path.$name",
                        type = child,
                        required = name in type.required,
                        depth = depth + 1,
                        descriptionOverride = null,
                        components = components,
                        visitedReferences = visitedReferences,
                    )
                }
            is AppFunctionReferenceTypeMetadata -> referenceRows(
                path = path,
                reference = type.referenceDataType,
                depth = depth + 1,
                components = components,
                visitedReferences = visitedReferences,
            )
            is AppFunctionAllOfTypeMetadata -> type.matchAll.flatMapIndexed { index, child ->
                rows(
                    path = "$path.allOf[$index]",
                    type = child,
                    required = null,
                    depth = depth + 1,
                    descriptionOverride = null,
                    components = components,
                    visitedReferences = visitedReferences,
                )
            }
            is AppFunctionOneOfTypeMetadata -> type.matchOneOf.flatMapIndexed { index, child ->
                rows(
                    path = "$path.oneOf[$index]",
                    type = child,
                    required = null,
                    depth = depth + 1,
                    descriptionOverride = null,
                    components = components,
                    visitedReferences = visitedReferences,
                )
            }
            else -> emptyList()
        }
        return listOf(row) + children
    }

    private sealed interface FormFieldResult {
        data class Supported(val field: FormFieldSchema) : FormFieldResult

        data class Unsupported(val issue: UnsupportedSchema) : FormFieldResult
    }

    private fun formField(
        path: String,
        type: AppFunctionDataTypeMetadata,
        required: Boolean?,
        depth: Int,
    ): FormFieldResult {
        fun unsupported(reason: String) = FormFieldResult.Unsupported(
            UnsupportedSchema(path = path, reason = reason),
        )

        val scalar = when (type) {
            is AppFunctionBooleanTypeMetadata -> FormScalarKind.BOOLEAN
            is AppFunctionIntTypeMetadata -> {
                if (!type.enumValues.isNullOrEmpty()) {
                    return unsupported("Integer enum inputs are not supported in v2.0 forms")
                }
                FormScalarKind.INT
            }
            is AppFunctionLongTypeMetadata -> FormScalarKind.LONG
            is AppFunctionFloatTypeMetadata -> FormScalarKind.FLOAT
            is AppFunctionDoubleTypeMetadata -> FormScalarKind.DOUBLE
            is AppFunctionStringTypeMetadata -> null
            else -> null
        }
        if (scalar != null) {
            return FormFieldResult.Supported(
                FormFieldSchema(path, FormFieldKind.Scalar(scalar), required, type.isNullable),
            )
        }
        if (type is AppFunctionStringTypeMetadata) {
            val values = type.enumValues.orEmpty().toList().sorted()
            return FormFieldResult.Supported(
                FormFieldSchema(
                    path = path,
                    kind = if (values.isEmpty()) {
                        FormFieldKind.Scalar(FormScalarKind.STRING)
                    } else {
                        FormFieldKind.StringEnum(values)
                    },
                    required = required,
                    nullable = type.isNullable,
                ),
            )
        }
        if (type is AppFunctionObjectTypeMetadata) {
            if (depth > 0) return unsupported("Nested objects are not supported in v2.0 forms")
            val children = type.properties.toSortedMap().map { (name, child) ->
                when (val result = formField(
                    path = "$path.$name",
                    type = child,
                    required = name in type.required,
                    depth = depth + 1,
                )) {
                    is FormFieldResult.Supported -> result.field
                    is FormFieldResult.Unsupported -> return result
                }
            }
            return FormFieldResult.Supported(
                FormFieldSchema(
                    path = path,
                    kind = FormFieldKind.Object(children),
                    required = required,
                    nullable = type.isNullable,
                ),
            )
        }
        return unsupported(
            when (type) {
                is AppFunctionArrayTypeMetadata -> "Array inputs are not supported in v2.0 forms"
                is AppFunctionReferenceTypeMetadata -> "Reference inputs are not supported in v2.0 forms"
                is AppFunctionAllOfTypeMetadata -> "AllOf inputs are not supported in v2.0 forms"
                is AppFunctionOneOfTypeMetadata -> "OneOf inputs are not supported in v2.0 forms"
                is AppFunctionBytesTypeMetadata -> "Bytes inputs are not supported in v2.0 forms"
                is AppFunctionParcelableTypeMetadata -> "Parcelable inputs are not supported in v2.0 forms"
                is AppFunctionUnitTypeMetadata -> "Unit inputs are not supported in v2.0 forms"
                else -> "Unknown input type is not supported in v2.0 forms"
            },
        )
    }

    private fun referenceRows(
        path: String,
        reference: String,
        depth: Int,
        components: AppFunctionComponentsMetadata,
        visitedReferences: Set<String>,
    ): List<SchemaRow> {
        val referencePath = "$path.\$ref[$reference]"
        if (reference in visitedReferences) {
            return listOf(
                SchemaRow(
                    path = referencePath,
                    type = "Reference",
                    required = null,
                    nullable = false,
                    description = AdvertisedText.NotAdvertised,
                    depth = depth,
                    note = "Cycle: $reference",
                ),
            )
        }
        val resolved = components.dataTypes[reference]
            ?: return listOf(
                SchemaRow(
                    path = referencePath,
                    type = "Unknown",
                    required = null,
                    nullable = false,
                    description = AdvertisedText.NotAdvertised,
                    depth = depth,
                    note = "Unknown reference: $reference",
                ),
            )
        return rows(
            path = referencePath,
            type = resolved,
            required = null,
            depth = depth,
            descriptionOverride = null,
            components = components,
            visitedReferences = visitedReferences + reference,
        )
    }

    private fun typeLabel(type: AppFunctionDataTypeMetadata): String = when (type) {
        is AppFunctionUnitTypeMetadata -> "Unit"
        is AppFunctionBooleanTypeMetadata -> "Boolean"
        is AppFunctionBytesTypeMetadata -> "Bytes"
        is AppFunctionIntTypeMetadata -> "Int"
        is AppFunctionLongTypeMetadata -> "Long"
        is AppFunctionFloatTypeMetadata -> "Float"
        is AppFunctionDoubleTypeMetadata -> "Double"
        is AppFunctionStringTypeMetadata -> "String"
        is AppFunctionArrayTypeMetadata -> "Array"
        is AppFunctionObjectTypeMetadata -> "Object"
        is AppFunctionReferenceTypeMetadata -> "Reference"
        is AppFunctionAllOfTypeMetadata -> "AllOf"
        is AppFunctionOneOfTypeMetadata -> "OneOf"
        is AppFunctionParcelableTypeMetadata -> "Parcelable"
        else -> "Unknown"
    }

    private fun note(type: AppFunctionDataTypeMetadata): String? = when (type) {
        is AppFunctionIntTypeMetadata -> type.enumValues
            ?.takeIf { it.isNotEmpty() }
            ?.sorted()
            ?.joinToString(prefix = "Allowed values: ")
        is AppFunctionStringTypeMetadata -> type.enumValues
            ?.takeIf { it.isNotEmpty() }
            ?.sorted()
            ?.joinToString(prefix = "Allowed values: ")
        is AppFunctionObjectTypeMetadata -> type.qualifiedName
        is AppFunctionReferenceTypeMetadata -> "Reference: ${type.referenceDataType}"
        is AppFunctionAllOfTypeMetadata -> type.qualifiedName
        is AppFunctionOneOfTypeMetadata -> type.qualifiedName
        is AppFunctionParcelableTypeMetadata -> type.qualifiedName
        is AppFunctionUnitTypeMetadata,
        is AppFunctionBooleanTypeMetadata,
        is AppFunctionBytesTypeMetadata,
        is AppFunctionLongTypeMetadata,
        is AppFunctionFloatTypeMetadata,
        is AppFunctionDoubleTypeMetadata,
        is AppFunctionArrayTypeMetadata,
        -> null
        else -> "Unknown metadata type: ${type::class.java.simpleName}"
    }

    internal fun unknownTypeRow(
        path: String,
        required: Boolean?,
        nullable: Boolean,
        description: String?,
        typeName: String,
        depth: Int,
    ): SchemaRow = SchemaRow(
        path = path,
        type = "Unknown",
        required = required,
        nullable = nullable,
        description = advertised(description),
        depth = depth,
        note = "Unknown metadata type: $typeName",
    )

    private fun advertised(value: String?): AdvertisedText =
        value
            ?.takeIf { it.isNotEmpty() }
            ?.let(AdvertisedText::Value)
            ?: AdvertisedText.NotAdvertised
}
