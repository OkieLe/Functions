package io.github.ole.agentsdk.android.internal

import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import io.github.ole.agentsdk.api.value.ConversionReason
import io.github.ole.agentsdk.api.schema.JsonPointer
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.value.StructuralType

/** Private alpha10 conversion seam. It never retains or publishes encoded transport data. */
internal object AndroidArgumentEncoder {
    internal sealed interface Result {
        data class Encoded(internal val data: AppFunctionData) : Result
        data class Rejected(internal val diagnostic: ConversionDiagnostic) : Result
    }

    fun encode(metadata: AppFunctionMetadata, arguments: PortableValue.Object): Result {
        findExplicitNull(metadata.parameters.associate { it.name to it.dataType }, arguments, JsonPointer.root, metadata)
            ?.let { return Result.Rejected(it) }
        return try {
            val builder = AppFunctionData.Builder(metadata.parameters, metadata.components)
            writeObject(builder, metadata.parameters.associate { it.name to it.dataType }, arguments, metadata)
            Result.Encoded(builder.build())
        } catch (_: IllegalArgumentException) {
            Result.Rejected(ConversionDiagnostic(JsonPointer.root, ConversionReason.UNSUPPORTED_VALUE))
        }
    }

    /** Java factory bridge: conversion is checked and immediately discarded. */
    @JvmStatic
    fun preflight(metadata: AppFunctionMetadata, arguments: PortableValue.Object): ConversionDiagnostic? =
        when (val result = encode(metadata, arguments)) {
            is Result.Encoded -> null
            is Result.Rejected -> result.diagnostic
        }

    private fun findExplicitNull(
        properties: Map<String, AppFunctionDataTypeMetadata>,
        value: PortableValue.Object,
        pointer: JsonPointer,
        metadata: AppFunctionMetadata,
    ): ConversionDiagnostic? = value.fields.toSortedMap().entries.firstNotNullOfOrNull { (name, child) ->
        val childPointer = pointer.child(name)
        when {
            child === PortableValue.Null -> nullDiagnostic(childPointer)
            else -> properties[name]?.let { findExplicitNull(it, child, childPointer, metadata) }
        }
    }

    private fun findExplicitNull(
        type: AppFunctionDataTypeMetadata,
        value: PortableValue,
        pointer: JsonPointer,
        metadata: AppFunctionMetadata,
    ): ConversionDiagnostic? = when {
        value === PortableValue.Null -> nullDiagnostic(pointer)
        type is AppFunctionReferenceTypeMetadata -> metadata.components.dataTypes[type.referenceDataType]
            ?.let { findExplicitNull(it, value, pointer, metadata) }
        type is AppFunctionObjectTypeMetadata && value is PortableValue.Object ->
            findExplicitNull(type.properties, value, pointer, metadata)
        type is AppFunctionArrayTypeMetadata && value is PortableValue.ListValue ->
            value.values.forEachIndexed { index, child ->
                findExplicitNull(type.itemType, child, pointer.index(index), metadata)?.let { return it }
            }.let { null }
        else -> null
    }

    private fun nullDiagnostic(pointer: JsonPointer) = ConversionDiagnostic(
        pointer = pointer,
        reason = ConversionReason.PLATFORM_NULL_UNREPRESENTABLE,
        structuralType = StructuralType.NULL,
    )

    private fun writeObject(
        builder: AppFunctionData.Builder,
        properties: Map<String, AppFunctionDataTypeMetadata>,
        value: PortableValue.Object,
        metadata: AppFunctionMetadata,
    ) {
        value.fields.toSortedMap().forEach { (name, child) ->
            // Omitted values are absent from fields and intentionally have no setter call.
            val type = requireNotNull(properties[name])
            write(builder, name, resolve(type, metadata), child, metadata)
        }
    }

    private fun write(
        builder: AppFunctionData.Builder,
        name: String,
        type: AppFunctionDataTypeMetadata,
        value: PortableValue,
        metadata: AppFunctionMetadata,
    ) = when (type) {
        is AppFunctionStringTypeMetadata -> builder.setString(name, (value as PortableValue.StringValue).value)
        is AppFunctionIntTypeMetadata -> builder.setInt(name, (value as PortableValue.IntValue).value)
        is AppFunctionLongTypeMetadata -> builder.setLong(name, (value as PortableValue.LongValue).value)
        is AppFunctionFloatTypeMetadata -> builder.setFloat(name, (value as PortableValue.FloatValue).value)
        is AppFunctionDoubleTypeMetadata -> builder.setDouble(name, (value as PortableValue.DoubleValue).value)
        is AppFunctionBooleanTypeMetadata -> builder.setBoolean(name, (value as PortableValue.BooleanValue).value)
        is AppFunctionBytesTypeMetadata -> builder.setByteArray(name, (value as PortableValue.BytesValue).value)
        is AppFunctionObjectTypeMetadata -> builder.setAppFunctionData(name, objectData(type, value as PortableValue.Object, metadata))
        is AppFunctionArrayTypeMetadata -> writeArray(builder, name, resolve(type.itemType, metadata), value as PortableValue.ListValue, metadata)
        else -> throw IllegalArgumentException("Unsupported portable transport type")
    }

    private fun writeArray(
        builder: AppFunctionData.Builder,
        name: String,
        element: AppFunctionDataTypeMetadata,
        value: PortableValue.ListValue,
        metadata: AppFunctionMetadata,
    ) = when (element) {
        is AppFunctionStringTypeMetadata -> builder.setStringList(name, value.values.map { (it as PortableValue.StringValue).value })
        is AppFunctionIntTypeMetadata -> builder.setIntArray(name, value.values.map { (it as PortableValue.IntValue).value }.toIntArray())
        is AppFunctionLongTypeMetadata -> builder.setLongArray(name, value.values.map { (it as PortableValue.LongValue).value }.toLongArray())
        is AppFunctionFloatTypeMetadata -> builder.setFloatArray(name, value.values.map { (it as PortableValue.FloatValue).value }.toFloatArray())
        is AppFunctionDoubleTypeMetadata -> builder.setDoubleArray(name, value.values.map { (it as PortableValue.DoubleValue).value }.toDoubleArray())
        is AppFunctionBooleanTypeMetadata -> builder.setBooleanArray(name, value.values.map { (it as PortableValue.BooleanValue).value }.toBooleanArray())
        is AppFunctionObjectTypeMetadata -> builder.setAppFunctionDataList(name, value.values.map { objectData(element, it as PortableValue.Object, metadata) })
        else -> throw IllegalArgumentException("Unsupported portable array transport type")
    }

    private fun objectData(type: AppFunctionObjectTypeMetadata, value: PortableValue.Object, metadata: AppFunctionMetadata): AppFunctionData {
        val builder = AppFunctionData.Builder(type, metadata.components)
        writeObject(builder, type.properties, value, metadata)
        return builder.build()
    }

    private fun resolve(type: AppFunctionDataTypeMetadata, metadata: AppFunctionMetadata): AppFunctionDataTypeMetadata =
        if (type is AppFunctionReferenceTypeMetadata) requireNotNull(metadata.components.dataTypes[type.referenceDataType]) else type
}
