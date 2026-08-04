# Requirements: Functions Todo

**Milestone:** v2.3 SDK Quality & Migration Readiness  
**Defined:** 2026-08-03  
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.3 Requirements

### Public Contract

- [x] **API-01**: A host can use one Android-free public workflow to discover a package, explicitly choose an offered function, prepare arguments, and invoke only after its own confirmation.
- [x] **API-02**: A host can render closed, serializable outcomes for discovery, selection, argument rejection, availability, provider failure, stale selection, and uncertain-after-dispatch states without parsing exceptions.
- [x] **API-03**: A host can retain immutable function snapshots for presentation while only SDK-issued opaque handles authorize selection and invocation.
- [x] **API-04**: A host migrating from v2.2 can follow a documented v2.3 breaking-change guide with before/after examples and no ambiguous compatibility shims.

### Android Runtime Reliability

- [x] **RUN-01**: The SDK revalidates the exact originally selected function immediately before a confirmed invocation and reports staleness without selecting a replacement.
- [x] **RUN-02**: One confirmed host action causes at most one platform dispatch; post-dispatch failures produce explicit uncertainty rather than automatic retry or replay.
- [x] **RUN-03**: Host coroutine cancellation reaches the Android invocation boundary while preserving a single, deterministic terminal result.
- [x] **RUN-04**: The Android implementation confines platform permissions, metadata witnesses, callbacks, and transport details behind private testable seams.

### Diagnostics and Internal Quality

- [x] **DIA-01**: A host can own SDK diagnostics for its lifecycle without diagnostics changing invocation outcomes or leaking Android or Room implementation types.
- [x] **DIA-02**: A host can query bounded, privacy-safe diagnostic history after terminal invocation outcomes; storage failures remain fail-open.
- [x] **DIA-03**: The SDK proves supported Room history migrations and reopen behavior without exposing storage internals.

### Consumer Release Readiness

- [x] **REL-01**: SDK maintainers can detect unintended public API or ABI changes after the intentional v2.3 redesign baseline.
- [x] **REL-02**: A standalone host fixture can compile and run using only the released, minified SDK artifact and public APIs.
- [x] **REL-03**: Maintainers can distinguish local, Robolectric, API-36 device/emulator, and privileged-AOSP runtime evidence in a release reliability matrix.
- [x] **REL-04**: Explorer owners can assess the revised SDK's fit for catalog, confirmation, invocation, diagnostics, and history flows without any production Explorer migration.

## Future Requirements

- **EXP-01**: Explorer production migration adopts the revised SDK after v2.3's public, runtime, and release-quality gates pass.

## Out of Scope

| Feature | Reason |
|---------|--------|
| Explorer production migration | Keep SDK-quality work isolated before coupling it to product UI behavior. |
| Public Explorer adapters or UI dependencies | Preserve the SDK's host-neutral boundary. |
| Automatic retries, replay, batching, or fallback targeting | Post-dispatch failure can be uncertain and must not duplicate consequential calls. |
| Automatic ranking, selection, or natural-language planning | Hosts retain explicit human selection and confirmation authority. |
| General schema rendering or form UI | This is future Explorer product scope, not SDK scope. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| API-01 | Phase 18 | Complete |
| API-02 | Phase 18 | Complete |
| API-03 | Phase 18 | Complete |
| API-04 | Phase 18 | Complete |
| RUN-01 | Phase 19 | Complete |
| RUN-02 | Phase 19 | Complete |
| RUN-03 | Phase 19 | Complete |
| RUN-04 | Phase 19 | Complete |
| DIA-01 | Phase 20 | Complete |
| DIA-02 | Phase 20 | Complete |
| DIA-03 | Phase 20 | Complete |
| REL-01 | Phase 21 | Complete |
| REL-02 | Phase 21 | Complete |
| REL-03 | Phase 21 | Complete |
| REL-04 | Phase 21 | Complete |

**Coverage:**

- v2.3 requirements: 15 total
- Mapped to phases: 15
- Unmapped: 0 ✓

---
*Requirements defined: 2026-08-03*
*Last updated: 2026-08-03 after v2.3 roadmap creation*
