package io.github.ole.functions.android.internal.invocation

import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.validation.ArgumentPreflightResult
import io.github.ole.functions.api.validation.ConversionDiagnostic
import io.github.ole.functions.api.validation.ConversionLimits
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.validation.ValueSchemaValidator

/** Compiles portable arguments into Android transport data under both compatibility policies. */
internal object AndroidArgumentCompiler {
    sealed interface Result {
        data class Compiled(val data: AppFunctionData) : Result
        data class Rejected(val diagnostic: ConversionDiagnostic) : Result
    }

    fun compile(
        descriptor: FunctionDescriptor,
        metadata: AppFunctionMetadata,
        arguments: PortableValue.Object,
    ): Result {
        when (val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)) {
            is ArgumentPreflightResult.Rejected -> return Result.Rejected(portable.diagnostic)
            ArgumentPreflightResult.Accepted -> Unit
            ArgumentPreflightResult.Unavailable -> error("Descriptor metadata is required for compilation")
        }
        return when (val encoded = AndroidArgumentCodec.encode(metadata, arguments)) {
            is AndroidArgumentCodec.Result.Encoded -> Result.Compiled(encoded.data)
            is AndroidArgumentCodec.Result.Rejected -> Result.Rejected(encoded.diagnostic)
        }
    }
}
