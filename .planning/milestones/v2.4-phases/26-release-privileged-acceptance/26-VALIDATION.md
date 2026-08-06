---
phase: 26
slug: release-privileged-acceptance
status: planned
nyquist_compliant: true
wave_0_complete: true
created: 2026-08-06
---

# Phase 26 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit + Robolectric API 36; shell refusal-contract tests |
| **Config file** | Module Gradle scripts; no separate test config |
| **Quick run command** | `./scripts/test-phase6-validators.sh` |
| **Full suite command** | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest` |
| **Estimated runtime** | ~120 seconds, excluding qualified AOSP acceptance |

---

## Sampling Rate

- **After every task commit:** Run `./scripts/test-phase6-validators.sh` plus the affected module test.
- **After every plan wave:** Run `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :explorer:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest`.
- **Before `$gsd-verify-work`:** Full suite must be green and the qualified AOSP acceptance report must pass, or a D-12 blocked record must state why it cannot run.
- **Max feedback latency:** 120 seconds for local feedback; authorized AOSP execution is a manual environment gate.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 26-01-01 | 01 | 1 | REL-01 | T-26-01 | Permitted deterministic test-local fake implements only staged public contracts and cannot claim Android runtime authority | Robolectric/integration | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | ✅ planned | ⬜ pending |
| 26-01-02 | 01 | 1 | REL-01 | T-26-01 | Staged-only artifact fixture has no source/internal SDK dependency and strict source/build guards | Robolectric/integration | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | ✅ planned | ⬜ pending |
| 26-01-03 | 01 | 1 | REL-01 | T-26-02 | Release matrix cannot misrepresent artifact proof as AOSP acceptance | Robolectric + document assertion | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | ✅ planned | ⬜ pending |
| 26-02-01 | 02 | 1 | AOSP-01 | T-26-03 | Generic privileged configuration retains scoped authority | shell/refusal | `./scripts/validate-phase6-aosp-bundle.sh` | ✅ planned | ⬜ pending |
| 26-02-02 | 02 | 1 | AOSP-01 | T-26-04 | Generic bundle rejects broad visibility and stale/tracked generated APKs | shell/refusal | `./scripts/validate-phase6-aosp-bundle.sh && ./scripts/test-phase6-validators.sh` | ✅ planned | ⬜ pending |
| 26-03-01 | 03 | 2 | AOSP-02 | T-26-10 | One-dispatch evidence contract is approved before parser implementation | blocking decision | N/A — checkpoint | ✅ planned gate | ⬜ pending |
| 26-03-02 | 03 | 2 | AOSP-02 | T-26-06 to T-26-09 | Verifier fails closed and publishes only eligible PASS/BLOCKED evidence | shell/refusal | `./scripts/test-phase6-validators.sh && ./scripts/validate-phase6-aosp-bundle.sh` | ⚠️ extend script/tests | ⬜ pending |
| 26-03-03 | 03 | 2 | AOSP-02 | T-26-10 | One reviewed Todo search and reopened history are mandatory | machine + manual UAT | evolved `scripts/verify-installed-phase6.sh` | ✅ planned checkpoint | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [x] All planned implementation tasks have a concrete automated command; the Plan 01 deterministic test-local fake is permitted only for the staged artifact public-contract test and has strict source/build guards.
- [x] The Plan 03 refusal suite covers Todo metadata/preflight, missing history, mismatched correlation, result count other than one, and evidence leakage; its human journey remains a separate checkpoint.
- [x] Release/readiness coverage separates mandatory Todo acceptance from D-12 blocked evidence and does not promote a blocked record to success.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Authorized AOSP Todo journey | AOSP-02 | Requires an authorized Android 16+/AOSP image and human confirmation/review | Run the evolved installed verifier with the qualified image and review evidence. Confirm exact Todo package, one `searchTodos` approval, visible Todo row, then relaunch Explorer and match SDK correlation history. |
| Blocked-environment evidence | AOSP-02 | An unavailable privileged image cannot be simulated honestly | Run preflight; preserve failed stage/message, available identity, source/artifact hashes, command, and concrete rerun prerequisite in a separate blocked record. |

---

## Validation Sign-Off

- [x] All implementation tasks have `<automated>` verification; blocking checkpoints explicitly halt or require human action
- [x] Sampling continuity: no 3 consecutive implementation tasks without automated verification
- [x] Wave 0 has no unplanned validation-reference gaps
- [x] No watch-mode flags
- [x] Feedback latency < 120 seconds for local feedback
- [x] `nyquist_compliant: true` set in frontmatter

**Approval:** planned coverage reviewed; execution results remain pending.
