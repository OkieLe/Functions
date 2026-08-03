# The two documented host factories are the Android AAR's only stable JVM entry points.
-keep,allowoptimization class io.github.ole.agentsdk.android.AppFunctionSdk {
    public static io.github.ole.agentsdk.api.AppFunctionSdkClient create(...);
}

# AndroidX probes the extension API at runtime; it is absent on the standard API-36 path.
-dontwarn com.android.extensions.appfunctions.ExecuteAppFunctionRequest

# Publication keeps only the documented facade; R8 may narrow all implementation visibility.
-allowaccessmodification
