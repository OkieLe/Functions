# Requirements: Functions Todo

**Defined:** 2026-07-30
**Milestone:** v2.2 SDK Diagnostics & Explorer Adoption Seams
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.2 Requirements

### Diagnostic History

- [ ] **SDKH-01**: A privileged SDK host can retrieve restart-safe, newest-first, bounded viewports of diagnostic records for explicit App Function invocation attempts.
- [ ] **SDKH-02**: A host can filter diagnostic history by exact package, exact function, outcome category, and documented time bounds; an opaque continuation cursor remains bound to the same normalized filters and ordering.
- [ ] **SDKH-03**: Default diagnostic records retain only an allowlisted envelope—selection identity, outcome category/code, timing, capture provenance, and bounded health category—never request/result values, platform transport values, exception text, or provider text.

### Diagnostics Policy and Retention

- [ ] **SDKP-01**: `AppFunctionSdk` accepts an immutable diagnostics configuration at construction and exposes a runtime configuration-update API whose privacy-safe defaults disable full payload capture.
- [ ] **SDKP-02**: When a host explicitly enables full capture, the SDK stores bounded, canonical serialized request and result content only for later invocation attempts; each record truthfully reports whether payload capture occurred, was disabled, or was safely skipped.
- [ ] **SDKP-03**: The SDK automatically expires diagnostic records according to caller-configured maximum count and maximum age limits, enforcing retention transactionally on writes, tightened configuration updates, and history queries without exposing a clear/delete API.
- [ ] **SDKP-04**: A host can read a bounded diagnostics-health signal for local storage or safe-serialization failures without that failure changing an invocation outcome, causing a retry/replay, or exposing payloads, exception text, or provider text.

### Explorer Adoption Seam

- [ ] **SDKE-01**: A future Explorer adopter has an explicit integration guide that maps SDK discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation/state.
- [ ] **SDKE-02**: The SDK exposes and verifies a stable adapter-facing seam for that future adoption while retaining no dependency on Explorer, Functions Todo, Compose, or Todo/Explorer persistence and without migrating Explorer in v2.2.

## Future Requirements

### Host Hardening

- **SDKX-01**: A privileged host receives installed Android 16+/AOSP integration guidance and proof for required permission and package-visibility configuration.
- **SDKX-02**: The SDK release contract verifies alpha API compatibility and dependency isolation against an installed privileged host.

### Explorer Migration

- **EXPM-01**: Explorer adopts the SDK for production discovery, invocation, and diagnostic-history paths while preserving its explicit confirmation UX.
- **EXPM-02**: Explorer retires or reconciles superseded caller-side history storage after its SDK migration is verified.

## Out of Scope

| Feature | Reason |
|---------|--------|
| Explorer production migration or UI/history redesign | v2.2 prepares the stable adoption seam only. |
| Manual history clear/delete API | Records expire solely through configured automatic count and age retention. |
| Default request/result payload retention | Sensitive content must remain disabled until an explicit runtime policy enables it. |
| Payload-content search, raw database export, cloud telemetry, or logging | These broaden the privacy boundary beyond local diagnosis. |
| Retry, replay, batching, scheduling, or fallback target selection | Exact host-controlled invocation semantics remain unchanged. |
| Persisting SDK diagnostics policy across SDK recreation | Runtime policy is per client; durable policy storage is deferred. |
| Privileged Android 16+/AOSP host device acceptance proof | Deferred host-hardening scope. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| SDKH-01 | Phase 15 | Pending |
| SDKH-02 | Phase 16 | Pending |
| SDKH-03 | Phase 15 | Pending |
| SDKP-01 | Phase 15 | Pending |
| SDKP-02 | Phase 16 | Pending |
| SDKP-03 | Phase 16 | Pending |
| SDKP-04 | Phase 16 | Pending |
| SDKE-01 | Phase 17 | Pending |
| SDKE-02 | Phase 17 | Pending |

**Coverage:**

- v2.2 requirements: 9 total
- Mapped to phases: 9
- Unmapped: 0

---
*Requirements defined: 2026-07-30*
*Last updated: 2026-07-30 after v2.2 roadmap creation*
