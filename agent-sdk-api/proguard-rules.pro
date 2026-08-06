# Preserve precisely the documented host facade. The implementation is file-private and remains
# eligible for shrinking, inlining, and obfuscation. Do not add -allowaccessmodification: renamed
# public code is still public code, so access widening cannot be an authority boundary.
-keep,allowoptimization class io.github.ole.agentsdk.android.AppFunctionSdk {
    public static io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context);
    public static io.github.ole.agentsdk.api.AppFunctionSdkClient create(android.content.Context, io.github.ole.agentsdk.api.DiagnosticsConfiguration);
}

# The portable contracts now ship in this same AAR. Their binary names are part of the one
# documented host surface, so release shrinking must not rename them with the private graph.
-keep,allowoptimization class io.github.ole.agentsdk.api.** {
    public *;
}

# AndroidX probes this optional extension API at runtime on newer platform paths.
-dontwarn com.android.extensions.appfunctions.ExecuteAppFunctionRequest
