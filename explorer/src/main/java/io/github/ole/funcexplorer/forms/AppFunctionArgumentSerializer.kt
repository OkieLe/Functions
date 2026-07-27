package io.github.ole.funcexplorer.forms

import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata

sealed interface ArgumentSerializationResult {
    data class Success(val data: AppFunctionData) : ArgumentSerializationResult

    data class Rejected(val path: String, val reason: String) : ArgumentSerializationResult
}

/**
 * The only form-to-alpha10 encoding seam. Callers must provide canonical values from
 * [FormValidator]; raw drafts and provider-specific values are not accepted here.
 */
object AppFunctionArgumentSerializer {
    fun serialize(
        schema: FormSchema,
        arguments: CanonicalArguments,
        parameters: List<AppFunctionParameterMetadata>,
        components: AppFunctionComponentsMetadata,
        objectTypes: Map<String, AppFunctionObjectTypeMetadata> = emptyMap(),
    ): ArgumentSerializationResult {
        if (schema is FormSchema.Unsupported) {
            return ArgumentSerializationResult.Rejected(schema.issue.path, schema.issue.reason)
        }
        val supported = schema as FormSchema.Supported
        val values = arguments.fields.associateBy { it.path }
        val root = AppFunctionData.Builder(parameters, components)
        for (field in supported.fields) {
            when (val result = encodeField(field, values, root, components, objectTypes)) {
                is ArgumentSerializationResult.Success -> Unit
                is ArgumentSerializationResult.Rejected -> return result
            }
        }
        return ArgumentSerializationResult.Success(root.build())
    }

    private fun encodeField(
        field: FormFieldSchema,
        values: Map<String, CanonicalField>,
        root: AppFunctionData.Builder,
        components: AppFunctionComponentsMetadata,
        objectTypes: Map<String, AppFunctionObjectTypeMetadata>,
    ): ArgumentSerializationResult {
        val canonical = values[field.path] ?: return ArgumentSerializationResult.Success(AppFunctionData.EMPTY)
        return when (canonical.presence) {
            ArgumentPresence.Omitted -> ArgumentSerializationResult.Success(AppFunctionData.EMPTY)
            ArgumentPresence.ExplicitNull -> ArgumentSerializationResult.Rejected(
                field.path,
                "Explicit null is not supported by the alpha10 builder",
            )
            is ArgumentPresence.Entered -> when (val kind = field.kind) {
                is FormFieldKind.Object -> encodeObject(field, kind, values, root, components, objectTypes)
                is FormFieldKind.StringEnum -> setScalar(
                    field.path,
                    canonical.value,
                    root,
                    FormScalarKind.STRING,
                )
                is FormFieldKind.Scalar -> setScalar(field.path, canonical.value, root, kind.kind)
            }
        }
    }

    private fun encodeObject(
        field: FormFieldSchema,
        kind: FormFieldKind.Object,
        values: Map<String, CanonicalField>,
        root: AppFunctionData.Builder,
        components: AppFunctionComponentsMetadata,
        objectTypes: Map<String, AppFunctionObjectTypeMetadata>,
    ): ArgumentSerializationResult {
        val objectType = objectTypes[field.path]
            ?: return ArgumentSerializationResult.Rejected(field.path, "Object metadata is required for serialization")
        val nested = AppFunctionData.Builder(objectType, components)
        kind.children.forEach { child ->
            val value = values[child.path]
            if (value == null || value.presence == ArgumentPresence.Omitted) {
                if (child.required == true) {
                    return ArgumentSerializationResult.Rejected(child.path, "Required value missing")
                }
                return@forEach
            }
            if (value.presence == ArgumentPresence.ExplicitNull) {
                return ArgumentSerializationResult.Rejected(child.path, "Explicit null is not supported by the alpha10 builder")
            }
            val childKind = child.kind as? FormFieldKind.Scalar
                ?: return ArgumentSerializationResult.Rejected(child.path, "Nested object fields must be scalar")
            when (val result = setScalar(
                child.path.substringAfterLast('.'),
                value.value,
                nested,
                childKind.kind,
            )) {
                is ArgumentSerializationResult.Success -> Unit
                is ArgumentSerializationResult.Rejected -> return result
            }
        }
        root.setAppFunctionData(field.path, nested.build())
        return ArgumentSerializationResult.Success(AppFunctionData.EMPTY)
    }

    private fun setScalar(
        path: String,
        value: CanonicalValue?,
        builder: AppFunctionData.Builder,
        expected: FormScalarKind,
    ): ArgumentSerializationResult {
        if (value == null) return ArgumentSerializationResult.Rejected(path, "Missing canonical typed value")
        val actual = when (value) {
            is CanonicalValue.StringValue -> FormScalarKind.STRING
            is CanonicalValue.BooleanValue -> FormScalarKind.BOOLEAN
            is CanonicalValue.IntValue -> FormScalarKind.INT
            is CanonicalValue.LongValue -> FormScalarKind.LONG
            is CanonicalValue.FloatValue -> FormScalarKind.FLOAT
            is CanonicalValue.DoubleValue -> FormScalarKind.DOUBLE
        }
        if (actual != expected) {
            return ArgumentSerializationResult.Rejected(path, "Canonical value type does not match schema")
        }
        when (value) {
            is CanonicalValue.StringValue -> builder.setString(path, value.value)
            is CanonicalValue.BooleanValue -> builder.setBoolean(path, value.value)
            is CanonicalValue.IntValue -> builder.setInt(path, value.value)
            is CanonicalValue.LongValue -> builder.setLong(path, value.value)
            is CanonicalValue.FloatValue -> builder.setFloat(path, value.value)
            is CanonicalValue.DoubleValue -> builder.setDouble(path, value.value)
        }
        return ArgumentSerializationResult.Success(AppFunctionData.EMPTY)
    }

}
