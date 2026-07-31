---
phase: 16
slug: runtime-policy-filtered-viewports
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-31
---

# Phase 16 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric, coroutines-test, and Android instrumented tests |
| **Config file** | Module Gradle scripts; Room schemas are exported and packaged as Android test assets |
| **Routine diagnostic smoke command** | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' && ./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |
| **Estimated runtime** | Targeted tests: <=60 seconds after a warm incremental build; connected tests require an API 36+ emulator/device |

## Sampling Rate

- **After every task commit:** Run that task's command in the verification map. Run the routine smoke command after a task changes both portable contracts and Android persistence/bridge code.
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`.
- **Before `$gsd-verify-work`:** Run the full suite. An unavailable API 36+ target is an unresolved acceptance risk, never a passing substitute.
- **Max routine feedback latency:** 60 seconds after a warm incremental build.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 16-01-01 | 01 | 1 | SDKP-02 | T-16-01 | Blocking human confirmation fixes the irreversible all-or-nothing durable payload contract: success-only capture, safe skip otherwise, 64 KiB default, and 1 MiB ceiling. | Decision checkpoint | N/A — executor records explicit approval before changing the schema | ✅ Plan checkpoint | ⬜ pending |
| 16-02-01 | 02 | 2 | SDKP-02, SDKH-02 | T-16-02, T-16-03 | Portable serializable policy defaults to disabled/64 KiB, caps at 1 MiB, represents three truthful provenance states, and returns typed pages or invalid cursor results. | API unit | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest'` | ✅ extend existing | ⬜ pending |
| 16-02-02 | 02 | 2 | SDKP-02, SDKH-02 | T-16-02 | Public contracts remain Android/Room/Explorer/Todo/transport/exception-free and existing fakes remain source-compatible. | API boundary/compatibility | `./gradlew :agent-sdk-api:test` | ✅ extend existing | ⬜ pending |
| 16-03-01 | 03 | 3 | SDKP-02 | T-16-04, T-16-06 | Only an enabled successful terminal result captures both canonical payloads; disabled, non-success, serialization-failed, and either-oversize outcomes store neither and report the correct provenance; start-time policy remains prospective and dispatch stays single-shot. | Robolectric bridge + Room integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*DiagnosticHistoryStorageTest'` | ✅ extend existing | ⬜ pending |
| 16-03-02 | 03 | 3 | SDKP-02 | T-16-05 | The v1-to-v2 migration preserves every envelope field, v2 reopen preserves all provenance states and authorized payload columns, and public Android ABI remains compatible. | ABI unit + instrumented migration/reopen | `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-android:compileDebugAndroidTestKotlin`; phase gate: `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ✅ extend existing | ⬜ pending |
| 16-04-01 | 04 | 4 | SDKH-02 | T-16-07, T-16-09 | A package-filtered newest-first sequence is keyset-paged against a fixed insertion snapshot; late rows cannot enter and an altered cursor cannot validate. | Robolectric Room integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*DiagnosticHistoryStorageTest'` | ✅ extend existing | ⬜ pending |
| 16-04-02 | 04 | 4 | SDKH-02, SDKP-02 | T-16-07, T-16-08, T-16-09 | Exact AND filters and inclusive bounds work; malformed/tampered/version/filter/limit-mismatched cursors return `InvalidCursor`; ties plus storage/client re-creation, reopen, and migration avoid duplicates or skips without payload predicates or dispatch changes. | API + Robolectric + instrumented compile | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:compileDebugAndroidTestKotlin`; phase gate: `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ✅ extend existing | ⬜ pending |

## Wave 0 Requirements

- [ ] Extend `InvocationModelsTest` with disabled/64 KiB default, 1 MiB ceiling, provenance, query normalization, and page/invalid-cursor serialization tests.
- [ ] Extend `ApiBoundaryTest` with all Phase 16 portable contract and fake-compatibility assertions.
- [ ] Extend `AndroidInvocationBridgeTest` and `DiagnosticHistoryStorageTest` with the success-only/non-success-safe-skip truth table, exact UTF-8 shared-limit edges, policy snapshot timing, migration, filters, cursor abuse, keyset ties, and snapshot isolation.
- [ ] Extend `DiagnosticHistoryPersistenceTest` with `MigrationTestHelper` semantic preservation and v2 reopen/continuation proof on API 36+.

## Manual-Only Verifications

None. The Phase 16 decision checkpoint is explicitly recorded by Plan 16-01; all implementation behavior is automated. The API 36+ connected suite is an environment gate, not a manual verification.

## Validation Sign-Off

- [x] Every executable implementation task has an automated verification command; Plan 16-01 is a deliberately blocking human decision checkpoint.
- [x] Sampling continuity: no three consecutive implementation tasks lack automated verification.
- [x] Wave 0 names every existing test file requiring Phase 16 coverage.
- [x] No watch-mode flags; routine feedback targets <=60 seconds after a warm build.
- [x] Plan 16-03 intentionally retains its one migration-boundary tracer: splitting its CapturePlan-to-Room-v2 production edges would overlap the same files and defer the first real capture path; ABI and connected migration proof remain isolated in Task 2.
- [x] `nyquist_compliant: true` is set in frontmatter.

**Approval:** pending
