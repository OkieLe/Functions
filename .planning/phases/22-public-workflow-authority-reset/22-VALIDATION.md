---
phase: 22
slug: public-workflow-authority-reset
status: draft
nyquist_compliant: false
wave_0_complete: true
created: 2026-08-05
---

# Phase 22 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Kotlin ABI validation, Robolectric, and isolated Gradle artifact-consumer checks |
| **Config file** | `agent-sdk-api/build.gradle.kts`, `agent-sdk-host-fixture/build.gradle.kts` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi` |
| **Full suite command** | `./gradlew releaseReadinessCheck` |
| **Estimated runtime** | ~90 seconds |

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi`
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-test-support:test`
- **Before `$gsd-verify-work`:** Run `./gradlew releaseReadinessCheck`
- **Max feedback latency:** 120 seconds

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 22-01-01 | 01 | 1 | SDK-01, SDK-02 | T-22-01 | Public staged handles have no API-side issuer, constructor, token, or Android control. | unit/source | `./gradlew :agent-sdk-api:test` | ✅ | ⬜ pending |
| 22-01-02 | 01 | 1 | SDK-01, SDK-05 | T-22-02 | Compatibility interfaces, adapters, migration-only docs, and stale source assertions are absent. | unit/source | `./gradlew :agent-sdk-api:test` | ✅ | ⬜ pending |
| 22-02-01 | 02 | 2 | SDK-02, SDK-05 | T-22-03 | Android-private issued handles preserve the public staged route while fake public interfaces cannot enter dispatch. | Robolectric/artifact | `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` | ✅ | ⬜ pending |
| 22-02-02 | 02 | 2 | SDK-05 | T-22-04 | The reviewed v2.4 ABI baseline and staged 2.4.0 artifacts expose only the supported surface. | ABI/artifact | `./gradlew releaseReadinessCheck` | ✅ | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

## Wave 0 Requirements

- Existing infrastructure covers all phase requirements.

## Manual-Only Verifications

All phase behaviors have automated verification. The ABI diff itself requires maintainer review before its new baseline is accepted.

## Validation Sign-Off

- [ ] All tasks have automated verification or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all missing references
- [ ] No watch-mode flags
- [ ] Feedback latency < 120 seconds
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
