plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/**
 * The consolidated artifact release gate aggregates staged Android and packaged-consumer checks.
 * It does not publish a new artifact or replace the required privileged runtime evidence.
 */
tasks.register("releaseReadinessCheck") {
    group = "verification"
    description = "Runs the consolidated SDK workflow and packaged-artifact readiness checks."
    dependsOn(
        ":agent-sdk-api:assembleRelease",
        ":agent-sdk-api:testDebugUnitTest",
        ":agent-sdk-api:connectedDebugAndroidTest",
        ":agent-sdk-host-fixture:phase22VerifyLegalPublicFakes",
        ":agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess",
        ":agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe",
        ":agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe",
        ":agent-sdk-host-fixture:testDebugUnitTest",
    )
}
