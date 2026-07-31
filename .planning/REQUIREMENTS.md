# Requirements: Functions Todo

**Defined:** 2026-07-30
**Milestone:** v2.2 SDK Diagnostics & Explorer Adoption Seams
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.2 Requirements

### Diagnostic History

- [x] **SDKH-01**: A privileged SDK host can retrieve restart-safe, newest-first, bounded viewports of diagnostic records for explicit App Function invocation attempts.
- [x] **SDKH-02**: A host can filter diagnostic history by exact package, exact function, outcome category, and documented time bounds; an opaque continuation cursor remains bound to the same normalized filters and ordering.
- [x] **SDKH-03**: Default diagnostic records retain only an allowlisted envelope—selection identity, outcome category/code, timing, and capture provenance—never request/result values, platform transport values, exception text, or provider text.

### Diagnostics Policy and Retention

- [x] **SDKP-01**: `AppFunctionSdk` accepts an immutable diagnostics configuration at construction and exposes a runtime configuration-update API whose privacy-safe defaults disable full payload capture.
- [x] **SDKP-02**: When a host explicitly enables full capture, the SDK stores bounded, canonical serialized request and result content only for later invocation attempts; each record truthfully reports whether payload capture occurred, was disabled, or was safely skipped.

### Explorer Adoption Seam

- [x] **SDKE-01**: A future Explorer adopter has an explicit integration guide that maps SDK discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation/state.
- [x] **SDKE-02**: The SDK exposes and verifies a stable adapter-facing seam for that future adoption while retaining no dependency on Explorer, Functions Todo, Compose, or Todo/Explorer persistence and without migrating Explorer in v2.2.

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
| Automatic history expiry, SDK-managed retention limits, and a manual history clear/delete API | Diagnostic history persists until external application-data removal. |
| Default request/result payload retention | Sensitive content must remain disabled until an explicit runtime policy enables it. |
| Payload-content search, raw database export, cloud telemetry, or logging | These broaden the privacy boundary beyond local diagnosis. |
| Retry, replay, batching, scheduling, or fallback target selection | Exact host-controlled invocation semantics remain unchanged. |
| Persisting SDK diagnostics policy across SDK recreation | Runtime policy is per client; durable policy storage is deferred. |
| Privileged Android 16+/AOSP host device acceptance proof | Deferred host-hardening scope. |
| Diagnostics-health reporting for storage or serialization failures | v2.2 keeps diagnostics failures silent and fail-open. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| SDKH-01 | Phase 15 | Complete |
| SDKH-02 | Phase 16 | Complete |
| SDKH-03 | Phase 15 | Complete |
| SDKP-01 | Phase 15 | Complete |
| SDKP-02 | Phase 16 | Complete |
| SDKE-01 | Phase 17 | Complete |
| SDKE-02 | Phase 17 | Complete |

**Coverage:**

- v2.2 requirements: 7 total
- Mapped to phases: 7
- Unmapped: 0

---
*Requirements defined: 2026-07-30*
*Last updated: 2026-07-30 after v2.2 roadmap creation*
