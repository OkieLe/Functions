---
phase: 08-bounded-metadata-driven-forms
plan: "03"
subsystem: forms-serialization
tags: [app-functions, alpha10, AppFunctionData, serialization, shallow-object]
requires:
  - phase: 08-bounded-metadata-driven-forms
    plan: "01"
    provides: closed form schema and shallow-object metadata
  - phase: 08-bounded-metadata-driven-forms
    plan: "02"
    provides: canonical typed arguments and pure validation
provides:
  - typed alpha10 AppFunctionData.Builder serializer for validated canonical fields
  - fail-closed explicit-null and unsupported object serialization behavior
  - Robolectric API-36 serializer coverage including nested shallow objects
affects: [08-04-form-ui, phase-09-confirmation]
tech-stack:
  added: []
  patterns: [canonical-to-builder seam, typed schema matching, nested AppFunctionData builder]
key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializer.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializerTest.kt
  modified: []
key-decisions:
  - "Keep alpha10 builder calls in a standalone serializer; the UI and fixed smoke execution path remain unaware of builder methods."
  - "Reject explicit null because alpha10 exposes no verified generic null setter; do not coerce or rely on provider exceptions."
  - "Require canonical runtime value type to match normalized schema kind before writing any builder field."
requirements-completed: [FORM-01, FORM-03, FORM-04, FORM-05]
coverage:
  - id: D1
    description: "Validated scalar canonical values serialize through typed alpha10 setters."
    requirement: FORM-01
    verification:
      - kind: integration
        ref: "AppFunctionArgumentSerializerTest#scalarCanonicalValuesUseTypedAlpha10Setters"
        status: pass
    human_judgment: false
  - id: D2
    description: "Omitted fields remain absent and explicit null fails closed."
    requirement: FORM-03
    verification:
      - kind: integration
        ref: "AppFunctionArgumentSerializerTest#omittedFieldsAreAbsentAndExplicitNullFailsClosed"
        status: pass
    human_judgment: false
  - id: D3
    description: "Approved one-level objects serialize through nested AppFunctionData builders."
    requirement: FORM-04
    verification:
      - kind: integration
        ref: "AppFunctionArgumentSerializerTest#shallowObjectUsesNestedBuilderAndDeterministicChildPaths"
        status: pass
    human_judgment: false
metrics:
  duration: "~15 min"
  completed: "2026-07-27"
status: complete
---

# Phase 8 Plan 03: Typed Alpha10 Serialization Summary

**Validated canonical form fields now encode through a provider-neutral alpha10 `AppFunctionData.Builder` seam, including approved shallow objects and fail-closed null behavior.**

## Accomplishments

- Added `AppFunctionArgumentSerializer` with typed String/Boolean/Int/Long/Float/Double setters.
- Preserved omitted fields as absent and rejected explicit null because no verified generic alpha10 null setter exists.
- Added nested `AppFunctionData.Builder` encoding for one-level object fields using supplied object metadata/components.
- Added schema/runtime type matching so unvalidated or mismatched canonical values cannot reach the builder.
- Kept the fixed smoke execution path unchanged and provider-neutral.
- Added Robolectric API-36 tests for scalars, omission/null, shallow objects, and missing typed values.

## Verification

- `./gradlew :explorer:testDebugUnitTest --tests '*AppFunctionArgumentSerializerTest' --tests '*SmokeStateMachineTest'` — **BUILD SUCCESSFUL**.
- `./gradlew :explorer:testDebugUnitTest` — **BUILD SUCCESSFUL**.
- No emulator, ADB, AOSP, device, or installed verification performed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Added Robolectric harness for AppSearch-backed builder tests**
- **Found during:** First serializer test run.
- **Issue:** Plain JVM tests hit unmocked `GenericDocument.Builder` methods used by alpha10 `AppFunctionData.Builder`.
- **Fix:** Ran serializer tests under the project-standard `RobolectricTestRunner` API-36 harness.
- **Files modified:** `explorer/src/test/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializerTest.kt`
- **Verification:** Focused and full Explorer unit suites pass.

**2. [Rule 2 - Missing critical guard] Added canonical schema-kind matching**
- **Found during:** Serializer review.
- **Issue:** A caller could supply a typed canonical value inconsistent with the schema.
- **Fix:** Reject mismatched runtime/schema kinds before builder writes.
- **Files modified:** `explorer/src/main/java/io/github/ole/funcexplorer/forms/AppFunctionArgumentSerializer.kt`
- **Verification:** Serializer tests and full unit suite pass.

## Known Stubs

None.

## Threat Flags

None. The serializer adds no execution route; it only constructs local argument data for later Phase 9 confirmation.

## Self-Check: PASSED

- Serializer and test files exist.
- Typed scalar, omission/null, nested object, and mismatch protections are tested.
- Existing smoke state tests remain green.
- No provider-specific package/function literals were introduced.

---
*Phase: 08-bounded-metadata-driven-forms*
*Completed: 2026-07-27*
