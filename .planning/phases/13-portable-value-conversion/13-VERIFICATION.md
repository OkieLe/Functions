---
phase: 13-portable-value-conversion
verified: 2026-07-30T03:13:03Z
status: passed
score: 10/10 must-haves verified
behavior_unverified: 0
overrides_applied: 0
deferred:
  - truth: "A production invocation path calls the private result decoder and returns ResultEnvelope to the host."
    addressed_in: "Phase 14"
    evidence: "Phase 14 goal and success criterion 4 add exact invocation and the closed serializable outcome; Phase 13 explicitly excludes dispatch."
---

# Phase 13: Portable Value Conversion Verification Report

**Phase Goal:** Hosts can exchange bounded serializable values with a selected function while preserving value meaning and seeing exactly where unsupported conversion occurs.
**Verified:** 2026-07-30T03:13:03Z
**Status:** passed
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Host can submit bounded, Android-free canonical arguments for a selected function. | ✓ VERIFIED | `PortableValue` is serializable and has no Android/product types; `AppFunctionClient.validateArguments` accepts `SelectedFunction` plus `PortableValue.Object`. `ApiBoundaryTest` guards source/module isolation. |
| 2 | Omission, explicit null, bytes, and exact numeric kinds remain distinct. | ✓ VERIFIED | Object map membership represents omission; `Null`, `BytesValue`, and `Int/Long/Float/Double` are separate variants. The validator requires exact `ScalarKind` matches. |
| 3 | Invalid, malformed, non-finite, unsupported, and over-budget requests fail before Android conversion with redacted escaped paths. | ✓ VERIFIED | `ValueSchemaValidator` validates the complete schema and fixed budgets before `AppFunctionSdk` invokes `AndroidArgumentEncoder`; diagnostics contain pointer/reason/type/limit only. |
| 4 | Android conversion preserves omissions and rejects explicit null rather than changing it into omission. | ✓ VERIFIED | Encoder scans for null before creating `AppFunctionData.Builder`, omits absent map keys, and returns `PLATFORM_NULL_UNREPRESENTABLE` at the original pointer. |
| 5 | Only the issuing client’s bounded discovery witness can authorize raw Android metadata conversion. | ✓ VERIFIED | `AppFunctionSdk` uses identity maps, associates raw metadata during discovery, and evicts it with the 64-snapshot witness lifecycle. |
| 6 | Results are always object envelopes, preserving null/absence and exact logical numeric kinds. | ✓ VERIFIED | `ResultEnvelope` requires an object payload; `AndroidResultDecoder` interprets physical long/double values through `MetadataNode`/`ScalarKind`, returning root loss only for a non-object root. |
| 7 | Unsupported, malformed, non-finite, mismatched, and over-budget result branches become one redacted local loss at their escaped path while safe siblings survive. | ✓ VERIFIED | Decoder emits `ResultValue.Loss` with structural data only and performs deterministic bounded traversal; direct decoder tests cover sibling retention, escaping, range, non-finite, and limit cases. |
| 8 | Public SDK contracts remain free of AndroidX, Bundle, Parcelable, Room, Explorer, and Todo types. | ✓ VERIFIED | API module imports and project dependencies are checked by `ApiBoundaryTest`; AndroidX/AppSearch conversion code is under the Android module’s `internal` package. |
| 9 | Release artifact construction exposes only the factory route and does not rewrite assembled AARs. | ✓ VERIFIED | `AndroidSdkAbiTest`/`PackageSpoofAdversaryTest` inspect the assembled AAR read-only; `agent-sdk-android/build.gradle.kts` has no archive rewrite task. |
| 10 | Fixed V1 limits are host-visible and UTF-8-aware. | ✓ VERIFIED | `ConversionLimits.V1`, `utf8ByteCount`, and validator/decoder budget accounting cover depth, nodes, entries, key/string UTF-8 bytes, bytes, and total payload. |

**Score:** 10/10 truths verified (0 present, behavior-unverified)

### Deferred Items

| # | Item | Addressed In | Evidence |
|---|---|---|---|
| 1 | Production dispatch-to-result-decoder wiring | Phase 14 | Invocation is explicitly excluded from Phase 13; Phase 14 owns exact dispatch and serializable terminal outcomes. |

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../PortableValues.kt` | Canonical request algebra | ✓ VERIFIED | Substantive sealed variants, canonical objects, defensive byte values, and accounting helpers. |
| `agent-sdk-api/.../ValueConversionModels.kt` | Limits, diagnostics, loss/result envelope | ✓ VERIFIED | Fixed V1 values, closed reason/limit enums, redacted diagnostics, enforced object envelope. |
| `agent-sdk-api/.../JsonPointer.kt` | RFC-6901 path construction | ✓ VERIFIED | Escapes `~` then `/`; supports indexes and root. |
| `agent-sdk-api/.../ValueSchemaValidator.kt` | Android-free validation | ✓ VERIFIED | Descriptor-directed all-or-nothing traversal with exact type and budget checks. |
| `agent-sdk-api/.../AppFunctionClient.kt` | Portable preflight seam | ✓ VERIFIED | Public Android-free `validateArguments` contract with fake-compatible default. |
| `agent-sdk-android/.../internal/AndroidArgumentEncoder.kt` | Private typed request conversion | ✓ VERIFIED | Uses typed `AppFunctionData.Builder` setters and has no public transport output. |
| `agent-sdk-android/.../AppFunctionSdk.java` | Bounded metadata witness/preflight | ✓ VERIFIED | Factory-owned identity witness resolves raw metadata only after portable validation. |
| `agent-sdk-android/.../internal/AndroidResultDecoder.kt` | Private loss-aware result conversion | ✓ VERIFIED | Descriptor-directed `GenericDocument` traversal produces only `ResultEnvelope`/`ResultValue`. |
| `agent-sdk-android/.../AndroidResultDecoderTest.kt` | Result conversion coverage | ✓ VERIFIED | Exercises numeric restoration, null/absence, local loss, root loss, escaping, and limits. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- |
| `PortableValues.kt` | `ValueConversionModels.kt` | portable/result conversion contract | ✓ WIRED | Shared types and fixed limits drive validation and result conversion. |
| `ValueSchemaValidator.kt` | `MetadataNodes.kt` | schema-directed validation | ✓ WIRED | Exhaustive `MetadataNode`/`ScalarKind` handling and reference resolution. |
| `AppFunctionSdk.java` | `ValueSchemaValidator.kt` | portable validation before transport | ✓ WIRED | `validateArguments` calls validator before raw metadata/encoder access. |
| `AppFunctionSdk.java` | `AndroidArgumentEncoder.kt` | issuer-owned conversion | ✓ WIRED | Only selected identity witness obtains raw metadata for preflight conversion. |
| `AndroidResultDecoder.kt` | `MetadataNodes.kt` | descriptor-directed physical decoding | ✓ WIRED | `resolve`, object/array/scalar dispatch, and `ScalarKind` map storage to logical types. |
| `AndroidResultDecoder.kt` | `ValueConversionModels.kt` | loss-aware output | ✓ WIRED | Returns `ResultEnvelope` and local `ResultValue.Loss` nodes. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `AndroidArgumentEncoder.kt` | `PortableValue.Object` | issuer-witnessed selected descriptor + host arguments | Typed `AppFunctionData` builder; discarded after compatibility preflight | ✓ FLOWING |
| `AndroidResultDecoder.kt` | `ResultEnvelope.payload` | `GenericDocument` properties plus normalized response descriptor | Physical transport values decode to portable nodes/losses | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Portable value/validation contract | `./gradlew :agent-sdk-api:test --tests PortableValueTest --tests ValueSchemaValidatorTest --rerun-tasks` | BUILD SUCCESSFUL; test task executed | ✓ PASS |
| Focused SDK build, AAR, and Android test suite | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` | BUILD SUCCESSFUL (59 tasks up-to-date, including test task) | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- |
| SDKC-01 | 13-01, 13-02, 13-03 | Bounded Android-free selected-function value tree | ✓ SATISFIED | Portable sealed algebra, public preflight seam, API boundary checks, and private typed encoder. |
| SDKC-02 | 13-02, 13-03 | Preserve omission/null distinction and reject invalid input with paths | ✓ SATISFIED | Exact schema/budget validator and pre-builder null rejection; omission has no setter call. |
| SDKC-03 | 13-01, 13-04 | Bounded serializable results with explicit losses | ✓ SATISFIED | Object-envelope model and descriptor-directed local-loss decoder tests. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| — | — | No TODO/FIXME/XXX, placeholder, empty implementation, or AAR-rewrite task found in Phase 13 implementation files. | ℹ️ Info | No completion blocker. |

### Gaps Summary

No Phase 13 gaps found. The decoder’s production invocation caller is intentionally absent because Phase 13 excludes dispatch; the roadmap assigns that integration to Phase 14 and it is recorded above as deferred.

---

_Verified: 2026-07-30T03:13:03Z_
_Verifier: the agent (gsd-verifier)_
