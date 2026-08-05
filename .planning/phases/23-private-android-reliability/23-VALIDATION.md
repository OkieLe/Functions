---
phase: 23
slug: private-android-reliability
status: complete_with_phase26_privileged_acceptance_deferred
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-05
---

# Phase 23 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| Framework | Kotlin/JUnit with Robolectric and Gradle |
| Config file | `agent-sdk-android/build.gradle.kts` |
| Focused command root | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '<class>'` |
| Wave command | `./gradlew :agent-sdk-android:testDebugUnitTest` |
| Phase gate | `./gradlew releaseReadinessCheck` |
| Estimated focused runtime | Under 60 seconds per task in the normal project environment |

## Sampling Rate

- After each task commit: run its focused command below; run the artifact-only compiler denial whenever a manifest-listed private type or AAR build path changes.
- After Wave 1, Wave 2, and Wave 3: run `./gradlew :agent-sdk-android:testDebugUnitTest`.
- At phase verification, not as task feedback: run `./gradlew releaseReadinessCheck`, then `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest`.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Focused Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|---------------------------|-------------|--------|
| 23-01-01 | 01 | 1 | SDK-03, SDK-04 | T-23-01 | Exact snapshot/descriptor identity alone obtains a private issued selection; discovery codecs remain authority-owned and test fakes use no widened production seam | Robolectric tracer | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'` | ✅ | ⬜ pending |
| 23-01-02 | 01 | 1 | SDK-03 | T-23-05 | Facade keeps two factories; private authority/test seams remain in their permitted source sets and undocumented | boundary/source | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest'` | ✅ | ⬜ pending |
| 23-02-01 | 02 | 2 | SDK-04 | T-23-02, T-23-03 | Coordinator owns one private guard per prepared call, rechecks once after admission, and sends only a confirmed issued witness to the sole bridge transport | tracer/race | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ | ⬜ pending |
| 23-02-02 | 02 | 2 | SDK-04 | T-23-03 | Separate coordinator admission and bridge terminal guards retain one dispatch, cancellation-signal propagation, one terminal observation, and existing typed outcomes | coroutine/race | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ | ⬜ pending |
| 23-03-01 | 03 | 3 | SDK-04 | T-23-04 | Diagnostic open/append failures preserve the full selected outcome and one-dispatch accounting; only a later history read is unavailable | failing-store integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest' --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest'` | ✅ | ⬜ pending |
| 23-03-02 | 03 | 3 | SDK-03, SDK-04 | T-23-06 | Staged AAR artifact-only consumer compiles the facade control but is denied every manifest-listed extracted private authority, witness, coordinator/bridge/transport, diagnostics/Room, and test-control type | AAR/consumer compiler | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest' --tests 'io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest'` | ⚠️ `AndroidAarConsumerCompileTest` is created by this task | ⬜ pending |

## Visibility-Denial Matrix

The Task 23-03-02 manifest is a maintained exact-FQCN inventory, not a facade-only reflection check. Its inventory guard derives the phase-owned authority, invocation, and diagnostics private declarations (including nested declarations) and fails if the manifest omits one. It has a positive public-facade compilation control and one negative artifact-only compiler probe for each extracted type in these groups:

| Group | Required denial coverage |
|-------|--------------------------|
| Authority | Registry/discovery implementation and all raw-metadata authority helpers |
| Issued witness | Issued selection and each exact-target/snapshot/descriptor witness helper |
| Invocation | Coordinator, bridge, direct transport executor, and private transport dependency/helper types |
| Diagnostics | Controller, store, Room-backed implementation/DAO/entity adapters, and diagnostic failure controls |
| Test controls | `TestInvocationPlatform`, raw metadata builders, fakes, counters, hooks, and failing-store controls |

## Wave 0 Requirements

- [ ] Add `AndroidAarConsumerCompileTest` and its exact-FQCN manifest as part of Task 23-03-02; a pre-existing facade ABI check is insufficient.
- [ ] Retain the source-set checks proving fakes, raw builders, counters, and failing-store controls stay in `src/test`.
- [ ] Add coordinator-owned prepared-call guard assertions during Task 23-02-01/02; existing bridge terminal-CAS coverage is not a substitute.

## Manual-Only Verifications

The packaged-AAR privacy and Room-runtime scope is automated and passed. The following is
intentionally not represented as passed by the isolated Robolectric consumer: a real Android
provider discovery → choose → prepare → invoke journey that appends a diagnostic record. It
requires the authorized Android 16+/AOSP provider environment and belongs to **Phase 26:
Release & Privileged Acceptance**, not private test infrastructure in the consumer fixture.

## Plan 23-05 Closure Disposition

**Approved disposition (2026-08-05):** keep the validated packaged-AAR privacy and Room-runtime
scope in Phase 23; defer only the real Android provider discovery → choose → prepare → invoke
diagnostic-append proof to Phase 26's real Android provider environment.

### Verified Phase 23 evidence

- `AndroidAarConsumerCompileTest` derives the private source inventory from all Android
  production source paths, checks its maintained manifest, verifies staged `classes.jar` entries
  are absent or non-public, and requires an artifact-only Java facade control while each private
  entry fails a direct import/class-literal probe.
- `phase23IsolatedReleaseDiagnosticsRuntimeProbe` resolves staged artifact coordinates only and
  runs `IsolatedReleaseDiagnosticsRuntimeTest`, whose source uses public SDK/diagnostic DTOs to
  open an empty history, migrate a seeded v3 database, and close/reopen it with the retained
  record available through public history.
- The Plan 23 focused boundary suite, complete Android unit suite, and `releaseReadinessCheck`
  all passed on 2026-08-05; readiness requires the isolated runtime probe.

### Deferred, not passed

No Phase 23 test proves a real installed Android provider can be discovered, selected, prepared,
and invoked so that a newly appended diagnostic record is read through public history. The
isolated Robolectric consumer intentionally does not add forbidden private test infrastructure to
simulate that provider. Phase 26 must prove this in its authorized Android 16+/AOSP provider
environment.

## Validation Sign-Off

- [ ] Each of the six planned tasks has passed its focused automated command.
- [ ] Each wave has passed the Android unit suite.
- [ ] The staged AAR compiler-denial matrix has a passing public control and a failing probe for every manifest entry.
- [ ] Phase-level release readiness and cross-module commands are green before verification.
- [ ] `nyquist_compliant: true` is set after validate-phase review.
