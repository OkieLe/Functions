---
phase: 07
slug: provider-neutral-function-catalog
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-24
---

# Phase 07 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, coroutines-test 1.10.2, Robolectric 4.16.1, Compose UI test 1.11.4 |
| **Config file** | `explorer/build.gradle.kts` |
| **Quick run command** | `./gradlew :explorer:testDebugUnitTest --tests 'io.github.ole.funcexplorer.catalog.*'` |
| **Full suite command** | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug` |
| **Estimated runtime** | ~120 seconds after Gradle warm-up |

The full local suite compiles but does not execute Android tests. Any AOSP,
emulator, device, ADB, or installed-behavior verification requires a separate
direct user approval under D-21.

---

## Sampling Rate

- **After every task commit:** Run the narrowest affected catalog unit-test class.
- **After every plan wave:** Run `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug`.
- **Before `$gsd-verify-work`:** The full local suite must be green, then pause and ask before each installed AOSP/device verification step.
- **Max feedback latency:** 120 seconds for the local full-suite sample.

---

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 07-W0-01 | TBD | 0 | DISC-01 | T-07-01 | Package name remains visible and authoritative when labels collide | unit + Robolectric | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogRepositoryTest'` | ❌ W0 | ⬜ pending |
| 07-W0-02 | TBD | 0 | DISC-02 | Filter text is handled as a literal local substring, never executed or re-queried | unit + runnable Robolectric Compose | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogReducerTest' --tests '*CatalogScreenTest'` | ❌ W0 | ⬜ pending |
| 07-W0-03 | TBD | 0 | DISC-03 | Refresh atomically replaces a complete snapshot or retains an explicit stale snapshot | unit/ViewModel | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` | ❌ W0 | ⬜ pending |
| 07-W0-04 | TBD | 0 | DISC-04 | Provider metadata is rendered as inert data with bounded cycle handling | unit + runnable Robolectric Compose | `./gradlew :explorer:testDebugUnitTest --tests '*MetadataNormalizerTest' --tests '*FunctionDetailScreenTest'` | ❌ W0 | ⬜ pending |
| 07-W0-05 | TBD | 0 | DISC-05 | Permission and visibility failures never degrade to a misleading empty result | unit/ViewModel | `./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'` | ❌ W0 | ⬜ pending |
| 07-W0-06 | TBD | 0 | DISC-01, DISC-05 | Provider neutrality and scoped package visibility remain fail closed | source contract | `./gradlew :explorer:testDebugUnitTest --tests '*ExplorerIndependenceTest'` | ✅ extend | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/MetadataNormalizerTest.kt` — every alpha10 metadata type, paths, absence, unknowns, and cycles.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogRepositoryTest.kt` — unfiltered search, labels, ordering, stable keys, and bounded failure mapping.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogReducerTest.kt` — literal filtering, expansion, diff, and no-match semantics.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogViewModelTest.kt` — initial-load, refresh, stale, terminal, and cancellation transitions.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogScreenTest.kt` — runnable API-36 Robolectric Compose coverage for grouped catalog, state surfaces, refresh, badges, row navigation, large-font and landscape reachability.
- [ ] `explorer/src/test/java/io/github/ole/funcexplorer/catalog/FunctionDetailScreenTest.kt` — runnable API-36 Robolectric Compose coverage for ordered sections, hierarchical schemas, absent metadata, deprecation, and back navigation.
- [ ] Extend `explorer/src/test/java/io/github/ole/funcexplorer/ExplorerIndependenceTest.kt` for the new catalog sources and manifest invariants.

The existing test infrastructure covers the phase; no framework installation is required.

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed Explorer discovers only the App Functions visible under the integrated AOSP image and displays live metadata changes after manual refresh | DISC-01, DISC-03, DISC-04, DISC-05 | Host tests cannot prove platform indexing, scoped visibility, installed permission state, or integrated metadata behavior | Pause and ask the user directly before each AOSP/device verification step; after approval, execute only that named step and record the result |
| Catalog/detail presentation remains usable on the integrated emulator across rotation and large-font configurations | DISC-01, DISC-04, DISC-05 | Compose compilation and host tests do not replace human verification of the installed UI | Pause and ask the user directly before each emulator interaction; provide exact expected markers for that single step |

---

## Validation Sign-Off

- [x] All planned requirement slices have an automated local verification command or Wave 0 dependency.
- [x] Sampling continuity forbids three consecutive tasks without an automated verification sample.
- [x] Wave 0 covers every currently missing test reference.
- [x] Commands use no watch-mode flags.
- [x] Local feedback latency target is under 120 seconds.
- [x] `nyquist_compliant: true` is set in frontmatter.
- [ ] Wave 0 tests exist and pass.
- [ ] Installed verification was performed only after direct per-step approval.

**Approval:** pending
