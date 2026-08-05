---
phase: 23-private-android-reliability
verified: 2026-08-05T09:00:00Z
status: passed
score: 6/6 must-haves verified
behavior_unverified: 0
overrides_applied: 0
deferred:
  - truth: "An authorized installed Android 16+/AOSP provider completes discovery through invocation and appends/readbacks a diagnostic record."
    addressed_in: "Phase 26"
    evidence: "Phase 26 success criterion 3 requires authorized Android 16+/AOSP package-scoped discovery, exactly one Todo invocation, visible correlation, and reopened SDK history."
---

# Phase 23: Private Android Reliability Verification Report

**Phase Goal:** The Android adapter privately owns authentic staged authority and retains its exact invocation guarantees after decomposition.
**Verified:** 2026-08-05T09:00:00Z
**Status:** passed
**Re-verification:** Yes — after the source-inventory gap closure in Plans 23-09 and 23-10

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|---|---|---|
| 1 | Only Android-private implementation can issue usable staged authority; ordinary consumers cannot access metadata, witnesses, transport, Room, or test controls. | ✓ VERIFIED | Identity-backed authority registry and private source ownership are exercised by tracer/boundary tests. `AndroidAarConsumerCompileTest` derives the complete production inventory (including nested `fun interface`, enum, object, companion, Unicode, and escaped declarations), requires exact manifest equality, checks every FQCN against release classes.jar/R8 evidence, and runs an individual artifact-only javac import/class-literal denial probe. `DiagnosticHistoryDatabase` is the sole audited JVM-public Room exception. |
| 2 | Selected package functions are freshly rechecked before dispatch and never substituted. | ✓ VERIFIED | `AndroidInvocationCoordinator` calls `recheckExact` before bridge dispatch; `StagedWorkflowTracerTest` covers stale evidence, copied descriptor/witness rejection, and no-substitution/no-dispatch paths. |
| 3 | One approved prepared invocation has at most one platform dispatch, propagates cancellation, and returns closed typed outcomes. | ✓ VERIFIED | `AndroidInvocationBridge` owns cancellation, terminal arbitration, codecs, and outcome mapping; `AndroidInvocationNoRetryTest` and `AndroidInvocationBridgeTest` pass cancellation, terminal race, no-retry, and one-dispatch assertions. `AndroidInvocationPlatformBridge` is the sole `executeAppFunction` caller. |
| 4 | Diagnostic-store failures remain observational and do not alter invocation outcomes or retry. | ✓ VERIFIED | `DiagnosticController` carries generation-owned route snapshots; delayed old-generation failure and durable open/append failure comparisons pass with unchanged outcome/dispatch counts. |
| 5 | Android adapter is decomposed into focused private authority, invocation, and composition owners. | ✓ VERIFIED | Composition is a thin wiring layer; discovery/recheck lives in `authority/AndroidDiscoverySupport.kt`; transport/cancellation/terminal/codecs live in `invocation/AndroidInvocationBridge.kt`; ownership source test passes. |
| 6 | Source-derived private inventory is fail-closed and complete for Kotlin declaration forms. | ✓ VERIFIED | Compiler-backed local, nested, lambda, object-expression, Unicode, escaped, malformed, unsupported local enum/object/interface, and `internal fun interface` tests pass with exact source/header diagnostics or exact nested JVM names. |

**Score:** 6/6 truths verified (0 present, behavior-unverified)

### Deferred Items

| # | Item | Addressed In | Evidence |
|---|---|---|---|
| 1 | Real installed-provider discovery → choose → prepare → invoke → diagnostic append/readback on authorized Android 16+/AOSP. | Phase 26 | Explicit Plan 23-05 disposition; Phase 26 criterion 3 covers the authorized provider journey. |

## Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt` | Thin private composition owner | ✓ VERIFIED | Composition/adaptation/diagnostics wiring only. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt` | Discovery, normalization, exact recheck owner | ✓ VERIFIED | Substantive implementation and referenced by invocation dependencies. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt` | Sole transport/cancellation/terminal/outcome owner | ✓ VERIFIED | Contains the sole platform dispatch path. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt` | Generation-safe fail-open diagnostics | ✓ VERIFIED | Queued writes carry route generation; race regression passes. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt` | Exhaustive source→AAR privacy matrix | ✓ VERIFIED | Source/manifest equality, release R8 evidence, direct javac denial, facade positive control, and Room exception audit pass. |
| `agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt` | Artifact-only public Room runtime proof | ✓ VERIFIED | Staged AAR opens empty history, migrates v3 fixture, and closes/reopens with data retained; source contains no private references. |

## Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| `AppFunctionSdk.create` | `AndroidSdkClientComposition` | Two documented factory overloads | ✓ WIRED | ABI and Java boundary tests expose exactly the supported factories. |
| Staged choice | authority-issued witness | Identity registry and reference checks | ✓ WIRED | Copied/stale selections are rejected. |
| Prepared invocation | exact recheck → bridge → platform | Coordinator admission and dependencies | ✓ WIRED | Recheck precedes sole `executeAppFunction` call. |
| Terminal winner | diagnostics route generation | Private observer → queued append | ✓ WIRED | Delayed old-generation failure cannot corrupt recovered route. |
| Source declarations | manifest → R8/bytecode → javac probes | `declaredPrivateSourceTypes()` and strict set equality | ✓ WIRED | Includes `AndroidInvocationBridge$TerminalObserver` and all supported nested forms. |

## Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
|---|---|---|---|---|
| Authority | Metadata/selection witnesses | Platform/test discovery → authority registry | Yes | ✓ FLOWING |
| Invocation | Terminal outcome | Exact recheck → bridge → platform callback | Yes | ✓ FLOWING |
| Diagnostics | Terminal record | Observer → generation snapshot → Room store/history | Yes | ✓ FLOWING |
| Isolated runtime | History records | Staged AAR Room lookup + v3 migration | Yes | ✓ FLOWING |

## Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| Exhaustive AAR/parser matrix | `./gradlew :agent-sdk-android:compileDebugUnitTestKotlin :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest'` | BUILD SUCCESSFUL | ✓ PASS |
| Full Android behavior suite | `./gradlew :agent-sdk-android:testDebugUnitTest` | BUILD SUCCESSFUL | ✓ PASS |
| Aggregate release gate and isolated staged runtime | `./gradlew releaseReadinessCheck` | BUILD SUCCESSFUL; includes `phase23IsolatedReleaseDiagnosticsRuntimeProbe` | ✓ PASS |

## Probe Execution

No phase-specific `scripts/*/tests/probe-*.sh` probe is declared. The Gradle release gate above is the executable phase probe.

## Requirements Coverage

| Requirement | Description | Status | Evidence |
|---|---|---|---|
| SDK-03 | Android-private authority and implementation/test controls inaccessible to consumers | ✓ SATISFIED | Complete source-derived manifest, release bytecode/R8 checks, per-FQCN direct javac denial, public facade control, and isolated artifact resolution. |
| SDK-04 | Decomposition preserves recheck, cancellation, at-most-once dispatch, typed outcomes, and fail-open diagnostics | ✓ SATISFIED | Focused tracer, no-retry/bridge, diagnostics race/failure, ABI, full unit, and release-readiness suites pass. |

## Anti-Patterns Found

None blocking. `return null` occurrences in the test-owned parser are intentional fail-closed parser branches (unsupported/non-emitting syntax), not user-visible stubs. No unreferenced TODO/FIXME/XXX markers occur in phase-modified files.

## Human Verification Required

None for Phase 23. The authorized installed-provider/AOSP journey is explicitly deferred to Phase 26, not silently treated as passed.

## Gaps Summary

No Phase 23 gaps remain. The former inventory gap is closed: `internal fun interface TerminalObserver` is recognized, represented as `AndroidInvocationBridge$TerminalObserver`, and covered by the same release artifact and direct Java denial evidence as every other derived private declaration. The approved Room JVM-public exception remains narrowly scoped to `DiagnosticHistoryDatabase`. Real provider diagnostic append/readback requires the authorized environment and is tracked in Phase 26.

---

_Verified: 2026-08-05T09:00:00Z_
_Verifier: the agent (gsd-verifier)_
