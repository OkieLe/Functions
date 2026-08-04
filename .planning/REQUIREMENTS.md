# Requirements: Functions Todo

**Defined:** 2026-08-04
**Milestone:** v2.4 SDK Cleanup & Explorer Migration
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.4 Requirements

### SDK Cleanup

- [ ] **SDK-01**: Maintainers can use one staged public SDK workflow with all pre-release direct-operation compatibility interfaces, adapters, migration-only guidance, and tests removed.
- [ ] **SDK-02**: SDK consumers receive only public host contracts organized by discovery, selection, preparation, invocation, and diagnostics; the API artifact exposes no capability-minting seam.
- [ ] **SDK-03**: Android-private code alone mints authentic staged authority and keeps raw metadata, exact-target witnesses, transport, Room, and test-only controls inaccessible to Explorer and ordinary consumers.
- [ ] **SDK-04**: The oversized Android SDK implementation is decomposed into focused private components without changing exact recheck, cancellation, at-most-once dispatch, typed outcome, or fail-open diagnostic behavior.
- [ ] **SDK-05**: Release/API boundary tests prove public consumers cannot mint authority, invoke Android internals, or depend on unsupported implementation visibility.

### Clean-Slate Diagnostics

- [ ] **DIA-01**: SDK diagnostics use a new private version-1 Room store with no legacy migration graph, legacy fixtures, or unpublished history import.
- [ ] **DIA-02**: Removing obsolete SDK/Explorer diagnostic stores never affects Todo persistence; fresh SDK history remains privacy-safe, bounded, queryable, and restart-safe.

### Explorer Migration

- [ ] **EXP-01**: A verifier enters an exact package name and explicitly discovers that package’s functions through the SDK, with distinct empty and typed failure states.
- [ ] **EXP-02**: Explorer renders supported SDK metadata/forms, prepares portable arguments through the SDK, and displays an immutable SDK confirmation snapshot.
- [ ] **EXP-03**: One Explorer approval consumes exactly one prepared SDK invocation; all closed SDK outcomes have accessible recovery UI without retry, replay, fallback selection, or reconstructed authority.
- [ ] **EXP-04**: Explorer uses SDK diagnostic history directly and retires its caller-side Room history, direct platform gateway, and parallel dispatch path.
- [ ] **EXP-05**: Build and source guards prove Explorer depends only on supported public SDK APIs, never SDK internals, Android App Functions transport, Room, or raw metadata.

### Release and Privileged Acceptance

- [ ] **REL-01**: Artifact-style consumer checks prove the final SDK public API/AAR boundary supports the migrated Explorer workflow.
- [ ] **AOSP-01**: Repository AOSP integration assets and validation reflect the migrated Explorer package, dependency, permissions, and scoped discovery model.
- [ ] **AOSP-02**: On an authorized Android 16+/AOSP image, a verifier completes package entry → discovery → review → exactly one Todo invocation → visible result and reopened SDK history.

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
| SDK-01 | Unmapped | Pending |
| SDK-02 | Unmapped | Pending |
| SDK-03 | Unmapped | Pending |
| SDK-04 | Unmapped | Pending |
| SDK-05 | Unmapped | Pending |
| DIA-01 | Unmapped | Pending |
| DIA-02 | Unmapped | Pending |
| EXP-01 | Unmapped | Pending |
| EXP-02 | Unmapped | Pending |
| EXP-03 | Unmapped | Pending |
| EXP-04 | Unmapped | Pending |
| EXP-05 | Unmapped | Pending |
| REL-01 | Unmapped | Pending |
| AOSP-01 | Unmapped | Pending |
| AOSP-02 | Unmapped | Pending |

**Coverage:**
- v2.4 requirements: 15 total
- Mapped to phases: 0
- Unmapped: 15 (roadmap pending)

---
*Requirements defined: 2026-08-04*
*Last updated: 2026-08-04 after initial v2.4 definition*
