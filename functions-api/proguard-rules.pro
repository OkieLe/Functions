# Preserve precisely the documented host facade. The implementation is file-private and remains
# eligible for shrinking, inlining, and obfuscation. Do not add -allowaccessmodification: renamed
# public code is still public code, so access widening cannot be an authority boundary.
-keep,allowoptimization class io.github.ole.functions.android.AppFunctionSdk {
    public static io.github.ole.functions.api.AppFunctionSdkClient create(android.content.Context);
    public static io.github.ole.functions.api.AppFunctionSdkClient create(android.content.Context, io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration);
}

# The portable contracts now ship in this same AAR. Their binary names are part of the one
# documented host surface, so release shrinking must not rename them with the private graph.
-keep class io.github.ole.functions.api.** {
    *;
}

# Kotlin hosts compile against the staged AAR. Retain contract metadata in addition to the
# public bytecode so sealed/object members remain visible to the Kotlin compiler.
-keep class kotlin.Metadata { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations

# AndroidX probes this optional extension API at runtime on newer platform paths.
-dontwarn com.android.extensions.appfunctions.ExecuteAppFunctionRequest
