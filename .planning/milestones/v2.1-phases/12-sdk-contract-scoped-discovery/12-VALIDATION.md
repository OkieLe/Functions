---
phase: 12
slug: sdk-contract-scoped-discovery
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-29
---

# Phase 12 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4; Android Gradle unit tests; Robolectric where Android framework seams are needed |
| **Config file** | `build.gradle.kts`, module `build.gradle.kts` files, `gradle/libs.versions.toml` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` |
| **Estimated runtime** | ~90 seconds |

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest`
- **Before `$gsd-verify-work`:** Full suite must be green.
- **Max feedback latency:** 90 seconds.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 12-01-01 | 01 | 1 | SDKI-05 | — | Pure API module cannot expose Android, AndroidX, Todo, or Explorer types. | compile/API-surface | `./gradlew :agent-sdk-api:compileKotlin` | ❌ W0 | ⬜ pending |
| 12-01-02 | 01 | 1 | SDKD-01, SDKD-03 | — | Immutable serializable contract deterministically orders descriptors, selects only enabled global functions, and reports stale fingerprints. | unit | `./gradlew :agent-sdk-api:test` | ❌ W0 | ⬜ pending |
| 12-01-03 | 01 | 1 | SDKD-01, SDKD-03 | — | Canonical metadata graph/fingerprint preserves markers and rejects ambiguity without silent loss. | unit | `./gradlew :agent-sdk-api:test` | ❌ W0 | ⬜ pending |
| 12-02-01 | 02 | 2 | SDKD-01, SDKD-02, SDKI-05 | T-12-01 | Android factory keeps platform objects internal and maps invalid/unavailable/ambiguous packages to closed portable outcomes. | Robolectric/unit | `./gradlew :agent-sdk-android:testDebugUnitTest` | ❌ W0 | ⬜ pending |
| 12-02-02 | 02 | 2 | SDKD-01, SDKD-02 | T-12-02 | API-37 scope is authoritative; API-36 standard service functions are global; API-37 activity/unknown descriptors are unselectable; visible empty package succeeds. | Robolectric/unit | `./gradlew :agent-sdk-android:testDebugUnitTest` | ❌ W0 | ⬜ pending |
| 12-02-03 | 02 | 2 | SDKD-01, SDKD-02, SDKD-03, SDKI-05 | T-12-03 | Bounded normalizer reports truncation/cycles/unknown fields and deterministic package snapshots rather than leaking platform types. | unit/integration | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

## Wave 0 Requirements

- [ ] `agent-sdk-api/src/test/kotlin/...` — public contract, canonicalization, fingerprint, selection, and revalidation test fixtures.
- [ ] `agent-sdk-android/src/test/kotlin/...` — package visibility/outcome, API-level scope, and adapter isolation tests.
- [ ] Gradle settings/version catalog/module build wiring for the two new modules.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Privileged caller discovery against an installed third-party provider | SDKD-02 | Requires an AOSP/privileged host image, deferred host-hardening scope. | Do not claim this as phase proof; record it for the later hardening milestone. |
| Published Maven artifacts and binary consumer compatibility | SDKI-05 | Publishing/release contract is deferred. | Verify module dependency direction and public API compile boundary only. |

## Validation Sign-Off

- [x] All tasks have an automated verification command or Wave 0 dependency.
- [x] Sampling continuity: no 3 consecutive tasks without automated verification.
- [x] Wave 0 identifies all missing test roots.
- [x] No watch-mode flags.
- [x] Feedback latency < 90 seconds.
- [x] `nyquist_compliant: true` set in frontmatter.

**Approval:** approved 2026-07-29
