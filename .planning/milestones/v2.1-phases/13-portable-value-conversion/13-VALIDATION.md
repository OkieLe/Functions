---
phase: 13
slug: portable-value-conversion
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-30
---

# Phase 13 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4; Robolectric for `agent-sdk-android` |
| **Config file** | none — Gradle defaults |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` |
| **Estimated runtime** | ~2 minutes |

---

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest`
- **Before `$gsd-verify-work`:** Full suite must be green.
- **Max feedback latency:** 3 minutes.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 13-01-01 | 01 | 1 | SDKC-01, SDKC-03 | T-13-01, T-13-02 | Canonical values, limits, pointers, and ResultEnvelope preserve object payload shape while root loss is pointer-addressed and redacted. | unit | `./gradlew :agent-sdk-api:test --tests '*PortableValueTest'` | ❌ W0 | ⬜ pending |
| 13-01-02 | 01 | 1 | SDKC-01, SDKC-03 | T-13-01, T-13-02, T-13-SC | Serializable API models and public-boundary checks remain Android/product-free; released AAR inspection is read-only. | unit / boundary | `./gradlew :agent-sdk-api:test --tests '*PortableValueTest' --tests '*ApiBoundaryTest'` | ❌ W0 | ⬜ pending |
| 13-02-01 | 02 | 2 | SDKC-01, SDKC-02 | T-13-01, T-13-02, T-13-03 | Schema fixtures prove deterministic exact-kind validation, redacted diagnostics, and canonical explicit-null preservation until Android conversion. | unit | `./gradlew :agent-sdk-api:test --tests '*ValueSchemaValidatorTest' --tests '*DiscoveryModelsTest'` | ❌ W0 | ⬜ pending |
| 13-02-02 | 02 | 2 | SDKC-01, SDKC-02 | T-13-01, T-13-02, T-13-03 | ArgumentPreflightResult and the fakeable client seam report whole-tree preflight without adding dispatch. | unit / boundary | `./gradlew :agent-sdk-api:test --tests '*ValueSchemaValidatorTest' --tests '*DiscoveryModelsTest' --tests '*ApiBoundaryTest'` | ❌ W0 | ⬜ pending |
| 13-03-01 | 03 | 3 | SDKC-01, SDKC-02 | T-13-01, T-13-02, T-13-03, T-13-SC | Issuer-bound alpha10 encoding preserves omission, rejects explicit null at Android conversion, and protects raw metadata/AAR authority. | Robolectric / ABI | `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidArgumentEncoderTest' --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` | ❌ W0 | ⬜ pending |
| 13-03-02 | 03 | 3 | SDKC-01, SDKC-02 | T-13-01, T-13-02, T-13-03, T-13-SC | The Android client returns Android-free ArgumentPreflightResult and retains no prepared transport for Phase 14. | Robolectric / boundary | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidArgumentEncoderTest' --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` | ❌ W0 | ⬜ pending |
| 13-04-01 | 04 | 4 | SDKC-03 | T-13-01, T-13-02, T-13-04 | Descriptor-directed fixtures prove exact numeric restoration, local loss retention, and root-loss object envelope behavior. | Robolectric | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidResultDecoderTest'` | ❌ W0 | ⬜ pending |
| 13-04-02 | 04 | 4 | SDKC-03 | T-13-01, T-13-02, T-13-04, T-13-SC | Internal decoding, Android-free API boundaries, ABI isolation, and read-only released-AAR checks stay intact. | Robolectric / ABI / boundary | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidResultDecoderTest' --tests '*ApiBoundaryTest' --tests '*AndroidSdkAbiTest'` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/PortableValueTest.kt` — representation, ordering, pointer, limits, and serialization.
- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ValueSchemaValidatorTest.kt` — schema, null/omission, numeric, and budget validation.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidArgumentEncoderTest.kt` — typed setter, explicit-null rejection, and discovery-witness association.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidResultDecoderTest.kt` — physical numeric storage, null/absence, loss, and sibling retention.
- [ ] Extend API-boundary and ABI tests to reject public AndroidX transport exposure and any artifact-rewrite Gradle task.

---

## Manual-Only Verifications

All Phase 13 conversion behaviors have automated unit, Robolectric, and release-AAR boundary coverage.

---

## Validation Sign-Off

- [x] All anticipated tasks have an automated verify or Wave 0 dependency.
- [x] Sampling continuity: every task has an automated verification command.
- [x] Wave 0 identifies all currently missing test references.
- [x] No watch-mode flags.
- [x] Feedback latency is under 3 minutes.
- [x] `nyquist_compliant: true` is set in frontmatter.

**Approval:** pending execution
