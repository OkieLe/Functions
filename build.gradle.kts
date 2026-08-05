plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/**
 * The v2.4 artifact release gate aggregates ABI, staged Android, and packaged-consumer checks.
 * It does not publish a new artifact or replace the required privileged runtime evidence.
 */
tasks.register("releaseReadinessCheck") {
    group = "verification"
    description = "Runs the v2.4 SDK ABI, Android workflow, and packaged-artifact readiness checks."
    dependsOn(
        ":agent-sdk-api:checkLegacyAbi",
        ":agent-sdk-api:test",
        ":agent-sdk-android:testDebugUnitTest",
        ":agent-sdk-host-fixture:phase22VerifyLegalPublicFakes",
        ":agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess",
        ":agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe",
        ":agent-sdk-host-fixture:phase23IsolatedReleaseDiagnosticsRuntimeProbe",
        ":agent-sdk-host-fixture:testDebugUnitTest",
    )
}
