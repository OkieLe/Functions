---
phase: 16-runtime-policy-filtered-viewports
verified: 2026-07-31T07:07:33Z
status: passed
score: 8/8 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: human_needed
  previous_score: 7/8
  gaps_closed:
    - "Full serialized request/result content is stored only for invocation attempts begun after an explicit runtime policy enables bounded capture, and an in-flight attempt retains its start-time policy after an update."
  gaps_remaining: []
  regressions: []
---

# Phase 16: Runtime Policy & Filtered Viewports Verification Report

**Phase Goal:** A host can control diagnostic capture and inspect durable history deterministically without exposing sensitive default data or a manual deletion path.
**Verified:** 2026-07-31T07:07:33Z
**Status:** passed
**Re-verification:** Yes — after behavioral-gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Full serialized request/result content is stored only for invocation attempts begun after an explicit runtime policy enables bounded capture; records distinguish disabled/captured/safely skipped; an in-flight attempt retains its start-time policy. | ✓ VERIFIED | The real-client regression `heldInvocationKeepsStartTimePolicyWhileLaterInvocationCapturesThroughDurableHistory` holds A, updates the same client, completes A, then invokes B. It asserts A is `Disabled` with both payloads null, B is `Captured` with both payloads present, and exactly two platform dispatches. The named test passed fresh. |
| 2 | A host receives deterministic newest-first bounded viewports with AND-composed exact package/function/outcome and inclusive time filters; cursors bind filters and retained snapshot membership without duplicates/skips. | ✓ VERIFIED | `DiagnosticHistoryStorage.kt:50-75,131-152` uses normalized, parameter-bound filters plus snapshot/keyset query; `DiagnosticCursorCodec.kt:25-66` authenticates version/fingerprint/seek state. Prior verified storage and API-36 persistence coverage remains intact; touched-gap commit changes neither artifact. |
| 3 | The irreversible D-02 all-or-nothing persisted-payload contract was confirmed before the Room v2 migration. | ✓ VERIFIED | `8969a5f` records `proceed-locked-contract`, preceding schema/implementation commits `0407c72` and `4f7ddf1`. |
| 4 | A host can enable/disable capture through an immutable Android-free policy with a 64 KiB default and 1 MiB ceiling. | ✓ VERIFIED | `DiagnosticModels.kt:43-64` provides serializable immutable configuration, disabled default, and bounded normalization; public client exposes `updateDiagnosticsConfiguration` at `AppFunctionClient.kt:39`. |
| 5 | A host can express exact metadata filters and inclusive time bounds and receives a typed page or `InvalidCursor`. | ✓ VERIFIED | `DiagnosticHistoryQuery`/`DiagnosticHistoryResult` at `DiagnosticModels.kt:125-165` and Android implementation at `DiagnosticHistoryStorage.kt:50-87` normalize, decode, query, and return typed cursor results. |
| 6 | Existing Android-free fakes remain usable with no-op policy/history defaults. | ✓ VERIFIED | `AppFunctionClient.kt:39-60` supplies a no-op update and an empty normalized page default; this remains source-compatible and is not affected by 16-05. |
| 7 | Existing v1 envelopes migrate to v2 without loss and new v2 records preserve safe payload provenance through reopen. | ✓ VERIFIED | `DiagnosticHistoryDatabase.kt:19-36` registers `MIGRATION_1_2`; exported v2 schema exists and previous API-36 persistence/reopen verification passed. 16-05 changes only client test scheduling and the held-path regression. |
| 8 | History remains read-only: no SDK deletion, expiry, retention, health, export, or content-search operation exists. | ✓ VERIFIED | Public client only exposes retrieval/configuration updates; production diagnostic sources contain no deletion or retention operation. The only `search` hits are unrelated App Function discovery and a prohibition comment. |

**Score:** 8/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` | Serializable capture, filter, page, and payload contracts | ✓ VERIFIED | Exists, substantive (182 lines), and consumed by API client/storage. |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` | Source-compatible paged diagnostics seam | ✓ VERIFIED | Exists, substantive default/query overloads, and implemented by `AppFunctionSdk`. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt` | Registered v1→v2 Room migration | ✓ VERIFIED | Exists, substantive explicit migration, and Room builder calls `addMigrations(MIGRATION_1_2)`. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt` | All-or-nothing persistence and snapshot paging | ✓ VERIFIED | Exists, substantive sanitization/query logic, and wired from terminal observer and client history methods. |
| `agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/2.json` | Exported v2 Room schema | ✓ VERIFIED | Exists and matches the two nullable payload columns plus envelope/sequence fields. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticCursorCodec.kt` | Private versioned authenticated opaque cursor | ✓ VERIFIED | Exists, substantive HMAC/version/fingerprint codec, and wired through `DiagnosticHistoryStorage`. |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | Internal deterministic diagnostics scheduling for the test factory | ✓ VERIFIED | `createForDiagnostics` injects only internal test dispatcher/storage; public factories retain `Dispatchers.IO`. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` | Held-invocation runtime-policy transition regression | ✓ VERIFIED | Named regression calls `createForDiagnostics`, public `invoke`, policy update, and public durable history retrieval; it passed fresh. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionClient.diagnosticHistory(query)` | `DiagnosticHistoryStorage.history(query)` | typed normalized query | ✓ WIRED | `AppFunctionSdk.kt:120-122` delegates; storage normalizes before cursor decode/query at lines 50-56. |
| `AppFunctionSdk.invoke` | `AndroidInvocationBridge.TerminalObserver` | immutable invocation-start `CapturePlan` | ✓ WIRED | `AppFunctionSdk.kt:144-162` snapshots under `configurationLock`, builds one plan, and passes it to coordinator. |
| terminal winner | `DiagnosticHistoryStorage.enqueue` | one fail-open terminal observation | ✓ WIRED | `AndroidInvocationBridge.kt:120-149` chooses the terminal winner; `AppFunctionSdk.kt:177-200` launches `enqueue` fail-open. |
| `DiagnosticCursorCodec` | `DiagnosticRecordDao` | authenticated fingerprint, snapshot sequence, and seek tuple | ✓ WIRED | Storage decodes/encodes cursors and passes snapshot/seek/filter parameters to `newestFirstInSnapshot`. |
| held-path regression | `AppFunctionSdk.createForDiagnostics` | test-controlled dispatcher and injected Room storage | ✓ WIRED | `AndroidInvocationBridgeTest.kt:259-308` invokes the internal factory and then reads the real storage via public `diagnosticHistory`. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `DiagnosticHistoryStorage` | `records` | Room DAO `newestFirstInSnapshot` | Durable `diagnostic_records` rows mapped to public records | ✓ FLOWING |
| `AndroidInvocationBridge` | request/result JSON | start-time portable arguments and `InvocationOutcome.Success.result` | Canonical JSON retained only after successful bounded paired capture | ✓ FLOWING |
| held-path regression | `records` | uniquely named real Room storage through `client.diagnosticHistory(10)` | Test asserts both durable records after terminal enqueue settlement | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Prospective policy update, durable capture provenance, and exact dispatch count | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest.heldInvocationKeepsStartTimePolicyWhileLaterInvocationCapturesThroughDurableHistory'` | `BUILD SUCCESSFUL`; named test executed | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDKH-02 | 16-02, 16-04 | Exact metadata/time filtering with cursor bound to normalized filters and ordering | ✓ SATISFIED | Query/codec/DAO wiring and prior focused storage plus API-36 persistence evidence; 16-05 leaves these files untouched. |
| SDKP-02 | 16-01, 16-02, 16-03, 16-05 | Explicit prospective bounded success-only payload capture with truthful provenance | ✓ SATISFIED | Fresh named held-path test proves disabled A remains payload-free after enablement; later B captures both payloads and both calls dispatch once. |

No orphaned Phase 16 requirements were found in `REQUIREMENTS.md`.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `DiagnosticCursorCodec.kt` | 48-64 | `return null` on malformed cursor | ℹ️ Intentional | Decoder maps malformed/tampered/version/filter-invalid tokens to typed `InvalidCursor`; not a stub. |

No `TBD`, `FIXME`, or `XXX` debt markers were found in Phase 16 production artifacts. No prohibited history-management operation was found.

### Disconfirmation Pass

- **Former partial requirement:** closed. The test changes configuration only after A has dispatched and validates its persisted record, rather than supplying a prebuilt `CapturePlan`.
- **Misleading-test check:** avoided. The fresh named test exercises `AppFunctionSdk` → coordinator → bridge → terminal observer → Room, then reads records through `AppFunctionClient`.
- **Error-path observation:** serialization/storage remain fail-open by design. The behavior is separately guarded by existing `SafelySkipped` persistence tests; no regression was introduced by 16-05's test-only scheduling hook.

### Gaps Summary

No gaps remain. The prior human-verification item is now covered by a passing, deterministic behavioral regression.

---

_Verified: 2026-07-31T07:07:33Z_
_Verifier: the agent (gsd-verifier)_
