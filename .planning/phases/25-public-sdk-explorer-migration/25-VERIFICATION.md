---
phase: 25-public-sdk-explorer-migration
verified: 2026-08-06T01:39:41Z
status: human_needed
score: 4/5 must-haves verified
behavior_unverified: 1
overrides_applied: 0
behavior_unverified_items:
  - truth: "A verifier can inspect SDK-owned diagnostic history after reopening Explorer."
    test: "On an Android 16+ device, complete one package-scoped invocation, open SDK diagnostic history, leave Explorer, reopen it, then open history again."
    expected: "The same SDK-owned correlation record remains visible; Explorer offers no local-history cache, clear, replay, or fallback action."
    why_human: "The JVM recreation proof uses a public-client fake; it does not exercise MainActivity destruction/recreation and the real Android SDK store together."
human_verification:
  - test: "Run the public Explorer journey with a permitted package containing at least one supported function. Enter the exact package, choose a function, complete valid fields, review, and approve once."
    expected: "Discovery, empty, typed failure, unavailable-form, review, terminal, and history states are visually distinct. A second tap cannot dispatch again; terminal recovery starts a fresh flow except local argument rejection, which returns to editing."
    why_human: "Compose presentation, lifecycle recreation, and the live public SDK/App Functions integration are not established by JVM fakes. Authorized device/AOSP acceptance itself remains Phase 26 scope."
---

# Phase 25: Public-SDK Explorer Migration Verification Report

**Phase Goal:** A verifier can safely complete a package-scoped discovery-to-history workflow in Explorer using only the public SDK.

**Verified:** 2026-08-06T01:39:41Z  
**Status:** human_needed  
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Exact package discovery presents discovered functions, empty results, and typed failures as distinct states. | ✓ VERIFIED | `ExplorerWorkflowViewModel` accepts only a nonblank valid package from `discover`, retains the submitted package in `Discovered`, `Empty`, and `Failure`, and `ExplorerWorkflowScreen` renders each state separately. `ExplorerWorkflowViewModelTest` exercises typed failure and exact-package retry. |
| 2 | Supported arguments are prepared through the SDK and reviewed as an immutable SDK confirmation snapshot. | ✓ VERIFIED | `PublicMetadataForm` allow-lists finite public scalar/object metadata and emits `PortableValue.Object`; unsupported metadata returns `Unavailable`. The workflow calls `ChosenFunction.prepare`, stores only `ConfirmationSnapshot` in `Review`, and clears `PreparedInvocation` when returning. Form and workflow tests cover the projection and staged trace. |
| 3 | One approval consumes one prepared invocation and terminal outcomes offer no retry, replay, fallback, or reconstructed authority. | ✓ VERIFIED | `confirm` clears `prepared` before launching and marks review confirming; the repeated-confirmation test observes exactly one invoke. `PublicInvocationOutcome` is presentation-only and maps every closed outcome to fresh entry, except argument rejection to a new edit/prepare path. |
| 4 | Reopened Explorer shows SDK-owned diagnostic history without Explorer-side Room history or parallel dispatch. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Public history is wired from `MainActivity` to `SdkDiagnosticHistoryViewModel` and maps page/empty/unavailable/invalid cursor states. The recreation test proves public-client namespace/correlation continuity, but only with a fake client rather than real Activity plus Android SDK persistence. |
| 5 | Explorer sources and build depend only on supported public SDK APIs, never App Functions transport, Room, SDK internals, or raw metadata. | ✓ VERIFIED | `explorer/build.gradle.kts` retains `agent-sdk-android` and no direct App Functions/Room/KSP declarations. `ExplorerPublicSdkBoundaryTest` walks every production Kotlin source and the Gradle file, with mutation fixtures for each denied family. Static scan found no forbidden production references. |

**Score:** 4/5 truths verified (1 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `ExplorerSdkComposition.kt` | Sole configured public client seam | ✓ VERIFIED | Calls public `AppFunctionSdk.create` with fixed nonblank `io.github.ole.funcexplorer.sdk-history.v1` namespace. |
| `workflow/ExplorerWorkflowViewModel.kt` | Scoped staged workflow and one-shot authority handling | ✓ VERIFIED | Calls only public `discover` → issued `choose` → `prepare` → `invoke`; all witnesses are in-memory private fields. |
| `forms/PublicMetadataForm.kt` | Safe public metadata projection | ✓ VERIFIED | Explicitly rejects arrays, references, unions, parcelables, cycles, truncation, unknown/bytes scalars, and lossy enums. |
| `history/SdkDiagnosticHistoryViewModel.kt` | Read-only bounded SDK history | ✓ VERIFIED | Queries public `diagnosticHistory` using a fixed normalized limit; keeps only screen records/cursor. |
| `ExplorerPublicSdkBoundaryTest.kt` | Exhaustive source/build guard | ✓ VERIFIED | Walks all `src/main` Kotlin files, scans Gradle, and tests permitted plus denied mutations. |
| `25-DELETION-MANIFEST.md` | Exact legacy retirement contract | ✓ VERIFIED | Every manifest-listed source/test is absent; only public workflow/history/theme replacements remain. `explorer-smoke-provider` was not modified. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- |
| `MainActivity` | `ExplorerSdkComposition` | `AppFunctionSdk.create` then shared `AppFunctionSdkClient` factories | ✓ WIRED | Activity creates one client and passes it to workflow and history ViewModels. |
| Discovery snapshot | staged invocation | exact descriptor → `choose` → `prepare` → confirmation → `invoke` | ✓ WIRED | The workflow uses the descriptor from the active session snapshot; the scripted test asserts identity. |
| terminal result | history UI | terminal success → history navigation → public `diagnosticHistory` | ✓ WIRED | Success exposes only package entry/history; history screen invokes the shared public client. |
| deletion manifest | final dependency graph | legacy deletion precedes direct dependency removal and guard | ✓ WIRED | Production tree contains only nine public-facing files and Gradle has no retired direct dependencies. |

### Data-Flow Trace

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `ExplorerWorkflowScreen.kt` | `state` | `client.discover`, SDK selection/preparation/invocation | Public SDK results, not static catalog data | ✓ FLOWING |
| `SdkDiagnosticHistoryScreen.kt` | `state.records` | `client.diagnosticHistory(DiagnosticHistoryQuery)` | Public SDK diagnostic pages, not Explorer Room/cache | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Explorer unit workflow/history/boundary regression suite | `./gradlew :explorer:testDebugUnitTest --rerun-tasks` | BUILD SUCCESSFUL; 48 tasks executed | ✓ PASS |
| Explorer builds after dependency retirement | `./gradlew :explorer:assembleDebug --rerun-tasks` | BUILD SUCCESSFUL; 57 tasks executed | ✓ PASS |
| SDK API/Android unit suites | `./gradlew :explorer:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | BUILD SUCCESSFUL | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plans | Status | Evidence |
| --- | --- | --- | --- |
| EXP-01 | 25-01, 25-02 | ✓ SATISFIED | Explicit exact-package discovery, typed failures, empty state, and exact retry are implemented and tested. |
| EXP-02 | 25-01, 25-02 | ✓ SATISFIED | Public metadata form and immutable confirmation-only review are present and covered by unit tests. |
| EXP-03 | 25-01, 25-02, 25-04 | ✓ SATISFIED | Pre-launch authority clearing, one-invoke regression, and terminal fresh-flow presentation are verified. |
| EXP-04 | 25-03, 25-04, 25-05 | ⚠️ NEEDS HUMAN | Source and fake recreation evidence prove the architecture; live Android reopen persistence requires the listed human check. |
| EXP-05 | 25-01, 25-04, 25-05 | ✓ SATISFIED | Dependency removal and exhaustive source/build mutation guard pass. |

### Anti-Patterns Found

No blocker debt markers or production stubs found. Searches for App Functions transport, Room, SDK internal namespaces, raw platform metadata/data/result classes, and retired Explorer owners returned no production matches. The remaining matches are intentional deny-pattern fixtures in `ExplorerPublicSdkBoundaryTest`.

### Human Verification Required

1. **Live package-scoped workflow and SDK-history recreation**

   **Test:** On Android 16+, use a permitted provider package to complete package entry → discovery → supported-argument preparation → review → one approval. Open history, leave Explorer, relaunch it, and reopen history.

   **Expected:** Each distinct state is legible; a repeated approval cannot produce a second invocation; the correlation record persists in SDK history; recovery never replays or falls back to another target.

   **Why human:** JVM tests prove the public state machine and fake-client continuity, not Compose ergonomics or the real Android lifecycle/store combination. AOSP/privileged acceptance remains deliberately deferred to Phase 26.

---

_Verified: 2026-08-06T01:39:41Z_  
_Verifier: gsd-verifier_
