plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/**
 * The v2.3 consumer release gate intentionally aggregates only independently-owned checks.
 * It does not publish a new artifact or grant a runtime proof beyond the evidence documents.
 */
tasks.register("releaseReadinessCheck") {
    group = "verification"
    description = "Runs the v2.3 SDK consumer release readiness evidence and contract checks."
    dependsOn(
        ":agent-sdk-api:checkLegacyAbi",
        ":agent-sdk-api:test",
        ":agent-sdk-android:testDebugUnitTest",
        ":agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe",
        ":agent-sdk-host-fixture:testDebugUnitTest",
    )
}
