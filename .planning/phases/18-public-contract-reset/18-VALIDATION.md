---
phase: 18
slug: public-contract-reset
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-03
---

# Phase 18 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, kotlinx-coroutines-test, Robolectric where Android construction is exercised |
| **Config file** | Gradle module build files and root version catalog |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-host-fixture:test` |
| **Estimated runtime** | ~60 seconds |

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test`
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-host-fixture:test`
- **Before `$gsd-verify-work`:** Run the full suite plus API-boundary and ABI-baseline checks.
- **Max feedback latency:** 90 seconds

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 18-01-01 | 01 | 1 | API-01, API-02, API-03 | T-18-01 | Only issued opaque capabilities advance the staged workflow; snapshots/outcomes stay Android-free and serializable. | unit/API-boundary | `./gradlew :agent-sdk-api:test` | ✅ | ⬜ pending |
| 18-01-02 | 01 | 1 | API-01, API-02 | T-18-02 | Preparation yields immutable confirmation data; consumed calls return a closed outcome without a second dispatch path. | unit | `./gradlew :agent-sdk-api:test` | ✅ | ⬜ pending |
| 18-02-01 | 02 | 2 | API-01, API-03 | T-18-03 | Android implementation retains private witnesses and adapts the new public capability flow without raw metadata leakage. | Robolectric/unit | `./gradlew :agent-sdk-android:test` | ✅ | ⬜ pending |
| 18-02-02 | 02 | 2 | API-04 | T-18-04 | A public-only fixture uses the documented staged API and test support cannot import Android/internal authority types. | unit/consumer | `./gradlew :agent-sdk-host-fixture:test :agent-sdk-api:test` | ✅ | ⬜ pending |
| 18-03-01 | 03 | 3 | API-04 | T-18-05 | ABI baseline represents only the intentionally redesigned public surface and migration documentation names retired operations. | build/source | `./gradlew checkLegacyAbi` | ❌ W0 | ⬜ pending |

## Wave 0 Requirements

- [ ] Verify the existing Kotlin Gradle ABI task wiring and baseline directory before plans depend on `dumpLegacyAbi`, `updateLegacyAbi`, or `checkLegacyAbi`.
- [ ] Add staged-workflow and scripted-test-support test fixtures alongside the public API change.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Migration guide readability | API-04 | The guide’s operation mapping and host flow need a human source review. | Compare every retired `AppFunctionClient` operation to the documented v2.3 staged equivalent; confirm no compatibility shim is advertised. |

## Validation Sign-Off

- [ ] All planned tasks have automated verification or Wave 0 dependencies.
- [ ] Sampling continuity has no three consecutive tasks without automated verification.
- [ ] Wave 0 resolves ABI-task uncertainty.
- [ ] No watch-mode flags are used.
- [ ] Feedback latency remains below 90 seconds.
- [ ] `nyquist_compliant: true` is set after plan validation.

**Approval:** pending
