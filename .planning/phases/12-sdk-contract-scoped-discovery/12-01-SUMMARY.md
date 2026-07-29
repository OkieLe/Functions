---
phase: 12-sdk-contract-scoped-discovery
plan: "01"
subsystem: api
tags: [kotlin, kotlinx-serialization, discovery, metadata, sha-256]
requires:
  - phase: 11
    provides: Android 16+ provider verification baseline
provides:
  - Android-free serializable discovery, selection, and revalidation API
  - Deterministic normalized metadata algebra and SHA-256 contract fingerprints
  - Executable one-way SDK module and public-import boundary guard
affects: [12-02, agent-sdk-android, phase-13, phase-14]
tech-stack:
  added: [Kotlin JVM module, Kotlinx Serialization]
  patterns: [closed serializable outcomes, explicit target selection, canonical length-prefixed fingerprinting]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt
key-decisions:
  - "API 36 standard service App Functions are represented as global; API 37 scope metadata is authoritative."
  - "Fresh caller-supplied snapshots can only classify a selection as Valid or Stale; they never refresh or substitute it."
patterns-established:
  - "Use typed loss markers instead of silently dropping cyclic, truncated, or unsupported metadata."
  - "Fingerprint normalized callable fields with fixed tags and sorted collections before selecting a target."
requirements-completed: [SDKD-01, SDKD-02, SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: Portable, deterministic discovery and selection contract with explicit stale revalidation.
    requirement: SDKD-01
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt
        status: pass
    human_judgment: false
  - id: D2
    description: Loss-aware metadata model and canonical callable-contract SHA-256 fingerprints.
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprintTest.kt
        status: pass
    human_judgment: false
  - id: D3
    description: Pure Kotlin API module with Android and product import/dependency isolation guards.
    requirement: SDKI-05
    verification:
      - kind: unit
        ref: agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
        status: pass
    human_judgment: false
duration: 29min
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 01: SDK API Contract Summary

**Android-free Kotlin SDK contract with serializable scoped discovery, immutable global selections, explicit stale revalidation, and deterministic loss-aware metadata fingerprints.**

## Performance

- **Duration:** 29 min
- **Started:** 2026-07-29T05:02:00Z
- **Completed:** 2026-07-29T05:30:57Z
- **Tasks:** 3/3
- **Files modified:** 13

## Accomplishments

- Created pure Kotlin/JVM API and Android adapter module boundaries, with tests rejecting reverse/product dependency edges and Android/product imports.
- Defined closed discovery outcomes, package snapshots, minimal eligible global selections, and caller-supplied stale-only revalidation.
- Added a typed metadata graph that retains bounded truncation, cycles, and unknown shapes, plus sorted canonical SHA-256 fingerprints.

## Task Commits

1. **Task 1: Add a pure Kotlin API module and executable independence boundary** — `f8cdedd` (RED), `34316bd` (GREEN)
2. **Task 2: Define the completed portable discovery and selection contract** — `4b4ad54` (RED), `9bd3fce` (GREEN)
3. **Task 3: Build the bounded metadata-node algebra and canonical fingerprint** — `8af8975` (RED), `c438fa0` (GREEN)

## Files Created/Modified

- `agent-sdk-api/build.gradle.kts` — pure Kotlin/JVM API configuration.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — fakeable discovery-only suspending client surface.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt` — closed outcomes, snapshots, descriptors, and package validation.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — minimal immutable selection and stale-only comparison.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt` — typed normalized metadata and explicit loss markers.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt` — deterministic fixed-tag SHA-256 encoder.

## Decisions Made

- API 36 standard service declarations are global; only API 37 platform metadata determines activity or unknown scope.
- Canonical fingerprinting includes every normalized callable field and loss marker while excluding display-only application data.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The sandbox could not create Gradle's shared distribution lock; verification was rerun with approved shared-cache access.
- Kotlin required explicit `Unit` return types for recursive canonical writer methods; the encoder was adjusted and tests passed.

## Known Stubs

None - nullable metadata fields model optional provider data rather than unwired placeholders.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 12-02 can implement the Android adapter against this API without exposing AndroidX or product types. It must preserve the API 36 global-service and API 37 scope-authority distinction.

## Self-Check: PASSED

- Required API sources and unit tests exist.
- Task commits `f8cdedd`, `34316bd`, `4b4ad54`, `9bd3fce`, `8af8975`, and `c438fa0` exist.

---
*Phase: 12-sdk-contract-scoped-discovery*
*Completed: 2026-07-29*
