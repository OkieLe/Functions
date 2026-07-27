---
phase: 08-bounded-metadata-driven-forms
plan: "02"
subsystem: forms-validation
tags: [forms, validation, canonical-arguments, nullable, enums]
requires:
  - phase: 08-bounded-metadata-driven-forms
    plan: "01"
    provides: closed normalized form schema and unsupported-path model
provides:
  - transient omitted/null/entered argument draft model
  - pure deterministic scalar, enum, shallow-object, requiredness, nullability, and unsupported validation
  - canonical typed field output for later serialization
affects: [08-03-serialization, 08-04-form-ui]
tech-stack:
  added: []
  patterns: [tri-state presence, strict parsers, deterministic path errors, canonical typed values]
key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/forms/ArgumentDraft.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/forms/FormValidator.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/forms/FormValidatorTest.kt
  modified: []
key-decisions:
  - "Treat omitted, explicit-null, and entered values as distinct transient states; empty strings remain entered values."
  - "Validate shallow-object children recursively only when the parent object is present; omitted optional objects do not produce child errors."
requirements-completed: [FORM-01, FORM-02, FORM-03, FORM-04, FORM-05, FORM-06]
coverage:
  - id: D1
    description: "Scalar drafts preserve presence and strict typed parsing for supported controls."
    requirement: FORM-01
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*FormValidatorTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Enums, nullability, requiredness, and shallow-object children validate deterministically."
    requirement: FORM-03
    verification:
      - kind: unit
        ref: "FormValidatorTest#shallowObjectValidatesChildrenInSchemaOrder"
        status: pass
    human_judgment: false
  - id: D3
    description: "Unsupported schema results remain blocked and cannot become canonical arguments."
    requirement: FORM-06
    verification:
      - kind: unit
        ref: "FormValidatorTest#unsupportedSchemaIsNotConvertedIntoValidArguments"
        status: pass
    human_judgment: false
metrics:
  duration: "~12 min"
  completed: "2026-07-27"
status: complete
---

# Phase 8 Plan 02: Draft Presence and Validation Summary

**Pure form validation now preserves tri-state presence, strictly parses supported scalars/enums, validates shallow objects, and returns canonical typed fields or exact bounded errors.**

## Accomplishments

- Added transient `ArgumentDraft` and `ArgumentPresence` with explicit Omitted, ExplicitNull, and Entered states.
- Added typed `CanonicalValue`, `CanonicalField`, and `CanonicalArguments` output for serializer consumption.
- Added deterministic validation for required values, nullability, strict booleans, integer syntax/ranges, finite Float/Double values, exact string-enum membership, and shallow-object child order.
- Propagated unsupported schema path/reason without rendering a partial valid result.
- Added focused validation tests and ran the full Explorer unit suite successfully.

## Verification

- `./gradlew :explorer:testDebugUnitTest --tests '*FormValidatorTest' --tests '*FormSchemaNormalizerTest'` — **BUILD SUCCESSFUL**.
- `./gradlew :explorer:testDebugUnitTest` — **BUILD SUCCESSFUL**.
- No emulator, ADB, AOSP, device, or installed verification performed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected optional object child validation**
- **Found during:** Validator implementation review.
- **Issue:** Flattening all fields would report required child errors even when an optional object was omitted.
- **Fix:** Validate object children only when the parent object is present and entered.
- **Files modified:** `explorer/src/main/java/io/github/ole/funcexplorer/forms/FormValidator.kt`
- **Verification:** Full focused and Explorer unit suites pass.

## Known Stubs

None.

## Threat Flags

None. Validation is pure and introduces no platform, network, persistence, or execution surface.

## Self-Check: PASSED

- Draft, validator, and test files exist.
- Focused and full unit suites pass.
- Unsupported schemas cannot produce `Valid` results.
- Raw drafts remain transient and no logging/history integration was added.

---
*Phase: 08-bounded-metadata-driven-forms*
*Completed: 2026-07-27*
