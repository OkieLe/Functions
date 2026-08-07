# SDK v2.4 release evidence matrix

This version-controlled record distinguishes executed proof from required privileged runtime work. Update a row whenever its cited command or evidence changes; a result in one environment never promotes a row in another environment. Status vocabulary is limited to **passed**, **unrun**, **not applicable**, and **blocked**. Local artifact, smoke, validator, and ordinary API-36 results do **not establish AOSP-02**.

## Public staged workflow

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Android-free public package layout and the documented facade signatures are compiled and inspected from the release AAR. | `./gradlew :agent-sdk-api:testDebugUnitTest` | Checked `agent-sdk-api/api/agent-sdk-api.api` baseline and release-AAR facade inspection | SDK release maintainer |
| Robolectric | not applicable | The checked ABI baseline and release-AAR reflection checks are JVM bytecode/package-layout validation, not an Android runtime claim. | `agent-sdk-api/api/agent-sdk-api.api`; `AndroidSdkAbiTest` | Compiled release AAR | SDK release maintainer |
| API-36 device/emulator | unrun | Device execution does not prove the Android-free ABI baseline. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | passed | The authorized Phase 26 Todo journey is recorded separately; ABI proof remains supporting evidence only. | [`26-AOSP-ACCEPTANCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md), bound to review-evidence SHA-256 `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb` | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Historical AOSP-02 acceptance; see hardened-verifier note below |

## Released-artifact consumption

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | passed | Gradle stages only the generated API JAR and minified Android AAR into the fixture-owned repository. | `./gradlew :agent-sdk-host-fixture:stagePhase22ArtifactRepository` | Generated release artifacts | SDK release maintainer |
| Robolectric | passed | The independent API-36 fixture resolves staged API JAR/AAR artifacts and uses `ReleasedPublicWorkflowFixture`, a permitted deterministic test-local public-contract fake, to execute discovery, selection, preparation, immutable confirmation, one invocation, and matching history lookup. | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | Robolectric API-36 test runtime | REL-01 artifact proof only |
| API-36 device/emulator | unrun | Artifact-only device execution remains separate from the local Robolectric smoke. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | passed | The permitted deterministic fake is not Android runtime evidence; the separate authorized Todo journey establishes AOSP-02. | [`26-AOSP-ACCEPTANCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md), bound to review-evidence SHA-256 `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb` | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Historical AOSP-02 acceptance; see hardened-verifier note below |

## Invocation semantics

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Exact Android dispatch behavior requires the consolidated SDK test environment. | `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` | Consolidated SDK | SDK release maintainer |
| Robolectric | passed | Focused regression tests preserve one dispatch and no automatic retry or replay. | `./gradlew :agent-sdk-api:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed external-caller invocation evidence has not been collected in this release matrix. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | passed | A local bridge test remains supporting evidence; authorized platform dispatch is recorded by the separate Todo journey. | [`26-AOSP-ACCEPTANCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md), bound to review-evidence SHA-256 `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb` | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Historical AOSP-02 acceptance; see hardened-verifier note below |

## Diagnostics and history

| Environment | Status | Reason | Command/evidence | Prerequisite | Owner/disposition |
| --- | --- | --- | --- | --- | --- |
| Local JVM | not applicable | Durable diagnostics persistence is implemented behind the consolidated SDK. | `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt` | Consolidated SDK | SDK release maintainer |
| Robolectric | passed | Focused tests preserve fixed-redacted, fail-open terminal observation and bounded history behavior. | `./gradlew :agent-sdk-api:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` | Robolectric API-36 test runtime | SDK release maintainer |
| API-36 device/emulator | unrun | Installed diagnostics/history evidence remains uncollected for this release. | `docs/sdk-release-evidence.md` deferred runtime row | Qualifying API-36 device/emulator release run | Deferred device validation |
| Privileged AOSP | passed | Robolectric diagnostics evidence remains supporting evidence; the separate authorized Todo journey includes reopened-history proof. | [`26-AOSP-ACCEPTANCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md), bound to review-evidence SHA-256 `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb` | authorized Android 16+/AOSP product image, installed Explorer and Todo provider | Historical AOSP-02 acceptance; see hardened-verifier note below |

## Required privileged AOSP acceptance

AOSP-02 is **passed** by the checked-in authorized-image [`26-AOSP-ACCEPTANCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md) and its separate [`26-AOSP-REVIEW-EVIDENCE.md`](../.planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.md), whose SHA-256 is `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb`. The report is historical: it predates the fail-closed field-correlation hardening in `verify-installed-phase6.sh`, so it is not a claim that the hardened verifier revalidated that prior execution. A new authorized run requires machine-validated evidence and separate human review before it can be represented as post-hardening acceptance. Smoke-provider preflight, local artifact proof, validators, and ordinary API-36 evidence remain supporting evidence only and cannot substitute for an authorized Todo acceptance.

## Verified public host workflow

The supported host route uses one configured `AppFunctionSdkClient`: discover a package, choose an issued descriptor, prepare portable arguments, present the immutable `ConfirmationSnapshot`, invoke exactly that prepared call after explicit approval, then query diagnostics on that same client. The client exposes no direct selection, validation, or invocation method bag. Its private Android workflow engine retains Android-only discovery witnesses, while the private staged-workflow adapter exposes only the released client contract; neither is a supported host extension point.

The artifact fixture's `ReleasedPublicWorkflowFixture` is a permitted deterministic test-local REL-01 seam, not an Android-AAR runtime implementation. Explorer migration is outside this phase; Phase 25 owns the package-scoped Explorer journey. This matrix does not claim privileged AOSP execution.
