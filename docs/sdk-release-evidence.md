# SDK v2.4 release evidence matrix

This version-controlled record distinguishes executed proof from required privileged runtime work. Update a row whenever its cited command or evidence changes; a result in one environment never promotes a row in another environment. Status vocabulary is limited to **passed**, **unrun**, **not applicable**, and **blocked**. Local artifact, smoke, validator, and ordinary API-36 results do **not establish AOSP-02**.

## Public staged workflow

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Android-free public ABI matches the reviewed v2.4 staged workflow boundary. | `./gradlew :agent-sdk-api:checkLegacyAbi` | Checked `agent-sdk-api/api/agent-sdk-api.api` baseline | SDK release maintainer |
| Robolectric | not applicable | ABI comparison is JVM bytecode validation, not an Android runtime claim. | `agent-sdk-api/api/agent-sdk-api.api` | Kotlin 2.2.10 ABI validator | SDK release maintainer |
| API-36 device/emulator | unrun | Device execution does not prove the Android-free ABI baseline. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | ABI proof does not establish AOSP-02. | Machine-validated authorized acceptance report plus separate human review | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Required AOSP-02 acceptance |

## Released-artifact consumption

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Gradle stages only the generated API JAR and minified Android AAR into the fixture-owned repository. | `./gradlew :agent-sdk-host-fixture:stagePhase22ArtifactRepository` | Generated release artifacts | SDK release maintainer |
| Robolectric | passed | The independent API-36 fixture resolves staged API JAR/AAR artifacts and uses `ReleasedPublicWorkflowFixture`, a permitted deterministic test-local public-contract fake, to execute discovery, selection, preparation, immutable confirmation, one invocation, and matching history lookup. | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | Robolectric API-36 test runtime | REL-01 artifact proof only |
| API-36 device/emulator | unrun | Artifact-only device execution remains separate from the local Robolectric smoke. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | The permitted deterministic fake is not Android runtime evidence and does not establish AOSP-02. | Machine-validated authorized acceptance report plus separate human review | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Required AOSP-02 acceptance |

## Invocation semantics

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Exact Android dispatch behavior requires the Android adapter test environment. | `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` | Android adapter | SDK release maintainer |
| Robolectric | passed | Focused regression tests preserve one dispatch and no automatic retry or replay. | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed external-caller invocation evidence has not been collected in this release matrix. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | A local bridge test cannot prove authorized platform dispatch or establish AOSP-02. | Machine-validated authorized acceptance report plus separate human review | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Required AOSP-02 acceptance |

## Diagnostics and history

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Durable diagnostics persistence is implemented behind the Android adapter. | `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt` | Android adapter | SDK release maintainer |
| Robolectric | passed | Focused tests preserve fixed-redacted, fail-open terminal observation and bounded history behavior. | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed diagnostics/history evidence remains uncollected for this release. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | unrun | Robolectric diagnostics evidence is not privileged-host proof and does not establish AOSP-02. | Machine-validated authorized acceptance report plus separate human review | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Required AOSP-02 acceptance |

## Required privileged AOSP acceptance

AOSP-02 remains **unrun** until an authorized Android 16+/AOSP image produces both a machine-validated, identity-bound Todo acceptance report and the separate [`26-AOSP-REVIEW-EVIDENCE.template.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.template.md) record. The verifier accepts exactly one reviewed Explorer `searchTodos` dispatch, one returned fixture Todo, matching Todo-row fields, and reopened diagnostic correlation; its report retains only the review path and SHA-256. Smoke-provider preflight, local artifact proof, validators, and ordinary API-36 evidence remain supporting evidence only and cannot pass AOSP-02.

## Verified public host workflow

The supported host route uses one configured `AppFunctionSdkClient`: discover a package, choose an issued descriptor, prepare portable arguments, present the immutable `ConfirmationSnapshot`, invoke exactly that prepared call after explicit approval, then query diagnostics on that same client. The client exposes no direct selection, validation, or invocation method bag. Android-private helpers are unsupported implementation details and are not host contracts.

The artifact fixture's `ReleasedPublicWorkflowFixture` is a permitted deterministic test-local REL-01 seam, not an Android-AAR runtime implementation. Explorer migration is outside this phase; Phase 25 owns the package-scoped Explorer journey. This matrix does not claim privileged AOSP execution.
