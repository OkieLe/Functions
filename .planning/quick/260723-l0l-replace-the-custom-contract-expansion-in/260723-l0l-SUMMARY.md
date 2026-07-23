---
phase: quick
plan: 260723-l0l
subsystem: ui
tags: [android, compose, material-icons, accessibility, instrumentation]
requires:
  - phase: quick-260723-kpt
    provides: 32dp by 24dp Contract expansion slot with card-owned touch and accessibility semantics
provides:
  - Standard Material ExpandMore and ExpandLess indicators for every Contract card
  - Native 24dp icon geometry centered in the retained 32dp by 24dp trailing slot
  - Connected geometry, touch-delegation, and decorative-semantics regression coverage
affects: [android-ui, diagnostics, contract-reference]
tech-stack:
  added:
    - androidx.compose.material:material-icons-extended:1.7.8
  patterns:
    - Size the decorative indicator container while leaving the Material Icon geometry unmodified
key-files:
  created: []
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts
    - app/src/main/java/io/github/ole/todo/ui/ContractReference.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt
key-decisions:
  - "Pin Material Icons Extended 1.7.8 directly in the existing version catalog because it is the published artifact containing both requested vectors."
  - "Apply only a test tag to the Material Icon and keep all geometry on the centered 32dp by 24dp parent Box."
patterns-established:
  - "Decorative Material indicators retain native Icon sizing and delegate touch and state semantics to their owning control."
requirements-completed: [QUICK-260723-L0L]
coverage:
  - id: D1
    description: "Collapsed and expanded Contract cards use native-size Material ExpandMore and ExpandLess icons centered in the retained trailing slot."
    requirement: QUICK-260723-L0L
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#contractExpansionIndicatorHasStableGeometryAndDelegatesTouchAndSemanticsToCard"
        status: pass
      - kind: manual_procedural
        ref: "API 36 emulator collapsed and expanded Contract-card screenshot inspection"
        status: pass
    human_judgment: false
  - id: D2
    description: "Touches inside the indicator still toggle the card while decorative descendants expose no click, content-description, or state-description semantics."
    requirement: QUICK-260723-L0L
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#contractExpansionIndicatorHasStableGeometryAndDelegatesTouchAndSemanticsToCard"
        status: pass
    human_judgment: false
  - id: D3
    description: "The custom Canvas implementation is absent and the pinned Material icon dependency assembles successfully."
    requirement: QUICK-260723-L0L
    verification:
      - kind: other
        ref: "! rg -n '\\bCanvas\\b' app/src/main/java/io/github/ole/todo/ui/ContractReference.kt"
        status: pass
      - kind: integration
        ref: "./gradlew :app:assembleDebug"
        status: pass
    human_judgment: false
duration: 7min
completed: 2026-07-23
status: complete
---

# Quick Task 260723-l0l: Material Contract Expansion Icons Summary

**Every Contract card now uses native 24dp Material ExpandMore and ExpandLess icons centered in the existing 32dp-wide trailing slot while the card remains the sole interactive and accessible expansion control.**

## Performance

- **Duration:** 7 min
- **Started:** 2026-07-23T07:14:48Z
- **Completed:** 2026-07-23T07:21:48Z
- **Tasks:** 1
- **Files modified:** 4

## Accomplishments

- Replaced the custom Canvas chevron with standard `Icons.Filled.ExpandMore` and `Icons.Filled.ExpandLess` vectors.
- Preserved the icon's native 24dp geometry by applying no size, width, height, padding, scale, or other geometry modifier to `Icon`.
- Retained the centered 32dp by 24dp outer slot, whole-card touch behavior, localized expansion state, on-surface-variant tint, and decorative child semantics.
- Added a pinned Material Icons Extended 1.7.8 dependency through the existing version catalog.

## Task Commits

1. **Task 1 RED: Add failing Material icon regression** - `21ea9be` (test)
2. **Task 1 GREEN: Use Material Contract expand icons** - `680457f` (feat)

## Files Created/Modified

- `gradle/libs.versions.toml` - Pins Material Icons Extended 1.7.8 and exposes its catalog alias.
- `app/build.gradle.kts` - Adds the single Material icon dependency to the app.
- `app/src/main/java/io/github/ole/todo/ui/ContractReference.kt` - Renders state-specific Material icons in the established trailing slot and removes custom drawing code.
- `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` - Verifies native child geometry and decorative semantics in collapsed and expanded states.

## Decisions Made

- Used the extended icon artifact because both locked vectors are published there and not in the core icon set.
- Kept the per-function child test tag as the icon's only modifier so its default Material 24dp sizing remains authoritative.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The plan's separate `class` and `method` instrumentation arguments did not narrow the RED run, so Android executed all five Diagnostics tests; the intended indicator test failed on the missing child tag while the other four passed. The exact `Class#method` filter was used for the GREEN focused gate and ran one test.
- A combined source-gate/build shell invocation could not acquire Gradle's lock under the filesystem sandbox. Running the already-approved `assembleDebug` command independently succeeded without any code or configuration change.

## Verification

- RED connected run - EXPECTED FAIL on missing `contract_expand_icon_createTodo`; the other four Diagnostics tests passed.
- Focused GREEN connected test - PASS (1 test, Android 16/API 36 emulator).
- Full `DiagnosticsScreenTest` connected suite - PASS (5 tests, Android 16/API 36 emulator).
- `! rg -n '\bCanvas\b' app/src/main/java/io/github/ole/todo/ui/ContractReference.kt` - PASS.
- Source audit proving no explicit `Icon` geometry modifier - PASS.
- `./gradlew :app:assembleDebug` - PASS.
- Collapsed and expanded API 36 screenshot inspection - PASS; both icons are centered, unclipped, correctly state-directed, and retain title clearance and on-surface-variant tint.
- `git diff --check` - PASS.

## TDD Gate Compliance

- RED commit `21ea9be` precedes GREEN commit `680457f`.
- The RED test failed for the intended missing Material icon child.
- The focused regression and complete Diagnostics suite passed after production implementation.

## Known Stubs

None. `contentDescription = null` is intentional for the decorative icon because the containing Card owns the expansion meaning and state.

## Threat Flags

None. The change adds a local UI artifact dependency and does not introduce a network endpoint, authentication path, file-access boundary, or schema change.

## User Setup Required

None.

## Self-Check: PASSED

- All four planned modified files exist.
- TDD commits `21ea9be` and `680457f` exist in git history.
- No tracked files were deleted by either task commit.
- `PLAN.md`, this `SUMMARY.md`, `STATE.md`, and `ROADMAP.md` were not committed or modified.

---
*Quick task: 260723-l0l*
*Completed: 2026-07-23*
