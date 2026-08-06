# Requirements: Functions Todo

**Defined:** 2026-08-04
**Milestone:** v2.4 SDK Cleanup & Explorer Migration
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.4 Requirements

### SDK Cleanup

- [x] **SDK-01**: Maintainers can use one staged public SDK workflow with all pre-release direct-operation compatibility interfaces, adapters, migration-only guidance, and tests removed.
- [x] **SDK-02**: SDK consumers receive only public host contracts organized by discovery, selection, preparation, invocation, and diagnostics; the API artifact exposes no capability-minting seam.
- [x] **SDK-03**: Android-private code alone mints authentic staged authority and keeps raw metadata, exact-target witnesses, transport, Room, and test-only controls inaccessible to Explorer and ordinary consumers.
- [x] **SDK-04**: The oversized Android SDK implementation is decomposed into focused private components without changing exact recheck, cancellation, at-most-once dispatch, typed outcome, or fail-open diagnostic behavior.
- [x] **SDK-05**: Release/API boundary tests prove public consumers cannot mint authority, invoke Android internals, or depend on unsupported implementation visibility.

### Clean-Slate Diagnostics

- [x] **DIA-01**: SDK diagnostics use a new private version-1 Room store with no legacy migration graph, legacy fixtures, or unpublished history import.
- [x] **DIA-02**: Removing obsolete SDK/Explorer diagnostic stores never affects Todo persistence; fresh SDK history remains privacy-safe, bounded, queryable, and restart-safe.

### Explorer Migration

- [x] **EXP-01**: A verifier enters an exact package name and explicitly discovers that package’s functions through the SDK, with distinct empty and typed failure states.
- [x] **EXP-02**: Explorer renders supported SDK metadata/forms, prepares portable arguments through the SDK, and displays an immutable SDK confirmation snapshot.
- [x] **EXP-03**: One Explorer approval consumes exactly one prepared SDK invocation; all closed SDK outcomes have accessible recovery UI without retry, replay, fallback selection, or reconstructed authority.
- [x] **EXP-04**: Explorer uses SDK diagnostic history directly and retires its caller-side Room history, direct platform gateway, and parallel dispatch path.
- [x] **EXP-05**: Build and source guards prove Explorer depends only on supported public SDK APIs, never SDK internals, Android App Functions transport, Room, or raw metadata.

### Release and Privileged Acceptance

- [x] **REL-01**: A staged public SDK API JAR/AAR consumer-contract test, using a deterministic test-local fake, proves the final public boundary supports the migrated Explorer workflow without source or internal SDK dependencies. This artifact-only evidence does not prove privileged Android runtime behavior; that proof remains exclusively AOSP-02.
- [x] **AOSP-01**: Repository AOSP integration assets and validation reflect the migrated Explorer package, dependency, permissions, and scoped discovery model.
- [x] **AOSP-02 (waived for Phase 26 closeout)**: On an authorized Android 16+/AOSP image, a verifier completes package entry → discovery → review → exactly one Todo invocation → visible result and reopened SDK history. Target-identity and immutable-output proof are explicitly waived; existing evidence remains historical/context only.

## Deferred Requirements

- **CAT-01**: Explorer discovers every installed package without a package filter.
- **SCH-01**: Explorer renders arbitrary recursive App Functions schemas.
- **HIS-01**: SDK or Explorer imports, migrates, dual-writes, retains, or clears unpublished historical diagnostic records.
- **AUT-01**: Explorer selects, confirms, retries, replays, or batches invocations autonomously.

## Out of Scope

| Feature | Reason |
|---------|--------|
| Global cross-package catalog discovery | Explorer deliberately accepts a package filter so the SDK remains package-scoped. |
| Compatibility bridges and migration-only documentation | The SDK has not been published; v2.4 intentionally removes pre-release baggage. |
| Legacy diagnostic migration or history import | v2.4 starts a fresh private SDK diagnostic store and must not create a dual-history bridge. |
| Toolchain or App Functions upgrade | Boundary cleanup and Explorer adoption do not require version churn. |
| Accounts, cloud services, telemetry, or a DI framework | They do not advance the local privileged verification objective. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| SDK-01 | Phase 22 | Complete |
| SDK-02 | Phase 22 | Complete |
| SDK-03 | Phase 23 | Complete |
| SDK-04 | Phase 23 | Complete |
| SDK-05 | Phase 22 | Complete |
| DIA-01 | Phase 24 | Complete |
| DIA-02 | Phase 24 | Complete |
| EXP-01 | Phase 25 | Complete |
| EXP-02 | Phase 25 | Complete |
| EXP-03 | Phase 25 | Complete |
| EXP-04 | Phase 25 | Complete |
| EXP-05 | Phase 25 | Complete |
| REL-01 | Phase 26 | Complete |
| AOSP-01 | Phase 26 | Complete |
| AOSP-02 | Phase 26 | Waived |

**Coverage:**

- v2.4 requirements: 15 total
- Mapped to phases: 15
- Unmapped: 0

---
*Requirements defined: 2026-08-04*
*Last updated: 2026-08-04 after v2.4 roadmap creation*
