# SDK v2.4 release evidence matrix

This version-controlled record distinguishes executed proof from deferred runtime work. Update a row whenever its cited command or evidence changes; a result in one environment never promotes a row in another environment. Status vocabulary is limited to **passed**, **unrun**, **not applicable**, and **blocked**.

## Public staged workflow

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Android-free public ABI matches the reviewed v2.4 staged workflow boundary. | `./gradlew :agent-sdk-api:checkLegacyAbi` | Checked `agent-sdk-api/api/agent-sdk-api.api` baseline | SDK release maintainer |
| Robolectric | not applicable | ABI comparison is JVM bytecode validation, not an Android runtime claim. | `agent-sdk-api/api/agent-sdk-api.api` | Kotlin 2.2.10 ABI validator | SDK release maintainer |
| API-36 device/emulator | unrun | Device execution does not prove the Android-free ABI baseline. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | Non-blocking deferred privileged-host integration; local ABI proof does not establish platform authorization. | `docs/sdk-release-evidence.md` deferred privileged runtime record | authorized privileged AOSP product image plus privileged host integration environment | Unassigned deferred privileged-host integration |

## Released-artifact consumption

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Gradle stages only the generated API JAR and minified Android AAR into the fixture-owned repository. | `./gradlew :agent-sdk-host-fixture:stagePhase22ArtifactRepository` | Generated release artifacts | SDK release maintainer |
| Robolectric | passed | The independent API-36 fixture resolves staged artifacts and executes the public workflow smoke path. | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Artifact-only device execution remains separate from the local Robolectric smoke. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | Non-blocking deferred privileged-host integration; staged-artifact Robolectric proof is not a privileged runtime result. | `docs/sdk-release-evidence.md` deferred privileged runtime record | authorized privileged AOSP product image plus privileged host integration environment | Unassigned deferred privileged-host integration |

## Invocation semantics

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Exact Android dispatch behavior requires the Android adapter test environment. | `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` | Android adapter | SDK release maintainer |
| Robolectric | passed | Focused regression tests preserve one dispatch and no automatic retry or replay. | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed external-caller invocation evidence has not been collected in this release matrix. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | Non-blocking deferred privileged-host integration; a local bridge test cannot prove authorized platform dispatch. | `docs/sdk-release-evidence.md` deferred privileged runtime record | authorized privileged AOSP product image plus privileged host integration environment | Unassigned deferred privileged-host integration |

## Diagnostics and history

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Durable diagnostics persistence is implemented behind the Android adapter. | `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt` | Android adapter | SDK release maintainer |
| Robolectric | passed | Focused tests preserve fixed-redacted, fail-open terminal observation and bounded history behavior. | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed diagnostics/history evidence remains uncollected for this release. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | Non-blocking deferred privileged-host integration; Robolectric diagnostics evidence is not privileged-host proof. | `docs/sdk-release-evidence.md` deferred privileged runtime record | authorized privileged AOSP product image plus privileged host integration environment | Unassigned deferred privileged-host integration |

## Deferred privileged-host integration

Privileged-AOSP rows are deliberately **unrun** and non-blocking for v2.4. Their generic prerequisite is an **authorized privileged AOSP product image plus privileged host integration environment**. No current owner, host, image, command result, or pass is implied: the disposition is explicitly **unassigned deferred privileged-host integration**.

## Verified public host workflow

The supported host route uses one configured `AppFunctionSdkClient`: discover a package, choose an issued descriptor, prepare portable arguments, present the immutable `ConfirmationSnapshot`, invoke exactly that prepared call after explicit approval, then query diagnostics on that same client. The client exposes no direct selection, validation, or invocation method bag. Android-private helpers are unsupported implementation details and are not host contracts.

Explorer migration is outside this phase; Phase 25 owns the package-scoped Explorer journey. This matrix does not claim privileged AOSP execution.
