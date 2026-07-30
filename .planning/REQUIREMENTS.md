# Requirements: Functions Todo

**Defined:** 2026-07-29
**Milestone:** v2.1 App Functions Agent SDK
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.1 Requirements

### Discovery

- [x] **SDKD-01**: A privileged host can request the visible App Functions for one explicit package and receive deterministic, serializable descriptors.
- [x] **SDKD-02**: Discovery distinguishes unsupported platform, missing privilege, package-visibility restriction, package/function absence, and successful empty results.
- [x] **SDKD-03**: A host can create an immutable explicit selection only from a discovered descriptor, including its package, function identity, scope, and metadata fingerprint.

### Conversion

- [x] **SDKC-01**: A host can submit a bounded serializable value tree for a selected function without public AndroidX, Bundle, Parcelable, Room, Explorer, or Todo types.
- [x] **SDKC-02**: The SDK converts supported request values to platform data while preserving omitted versus explicit-null semantics and rejecting unsupported or out-of-budget values with field-path diagnostics.
- [x] **SDKC-03**: The SDK converts platform results into bounded serializable result values with explicit loss or unsupported markers where exact conversion is unavailable.

### Invocation

- [x] **SDKI-01**: A host can invoke only an immutable, explicitly selected discovered function with canonical serializable arguments.
- [x] **SDKI-02**: Before dispatch, the SDK rejects stale, disabled, unsupported, malformed, or foreign selections without executing a function.
- [x] **SDKI-03**: A confirmed invocation dispatches at most once and never selects an alternative target, retries, replays, or batches calls. This is a behavioral contract; it does not require a factory-only or otherwise strictly closed implementation ABI.
- [x] **SDKI-04**: A host receives a closed serializable outcome taxonomy that distinguishes local validation, availability or policy, provider or system, cancellation, and uncertain-after-dispatch outcomes.
- [x] **SDKI-05**: The SDK remains independent of Functions Todo and Explorer, while exposing an API seam suitable for a later Explorer integration.

## Future Requirements

### Diagnostics

- **SDKH-01**: The SDK persists bounded invocation-history envelopes for future diagnosis.
- **SDKH-02**: Full serialized request and result capture is disabled by default and can be explicitly enabled or disabled by the host.
- **SDKH-03**: The host can query invocation history through bounded, newest-first viewports and clear retained diagnostic data.

### Host Hardening

- **SDKX-01**: A privileged host receives installed Android 16/AOSP integration guidance and proof for required permission and package-visibility configuration.
- **SDKX-02**: The SDK release contract verifies alpha API compatibility, dependency isolation, and a future Explorer-adoption seam.

## Out of Scope

| Feature | Reason |
|---------|--------|
| Autonomous function selection or natural-language intent matching | The caller explicitly chooses a discovered function. |
| Retry, replay, batching, scheduling, or fallback targets | Cross-app calls may be consequential and must remain host-controlled. |
| Strictly closed implementation ABI or package-spoof resistance for Android transport internals | The SDK's supported host contract remains portable, but internal implementation symbols in the Android AAR are not a security boundary or v2.1 acceptance criterion. |
| Persistent diagnostics, payload capture, and history viewports | Deferred from v2.1 by milestone scope. |
| Privileged-host/AOSP hardening and Explorer migration | Deferred until the core SDK contract is established. |
| Explorer, Todo, UI, provider, network, account, or telemetry dependencies | The SDK must stay independent and UI-neutral. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| SDKD-01 | Phase 12 | Complete |
| SDKD-02 | Phase 12 | Complete |
| SDKD-03 | Phase 12 | Complete |
| SDKC-01 | Phase 13 | Complete |
| SDKC-02 | Phase 13 | Complete |
| SDKC-03 | Phase 13 | Complete |
| SDKI-01 | Phase 14 | Complete |
| SDKI-02 | Phase 14 | Complete |
| SDKI-03 | Phase 14 | Complete |
| SDKI-04 | Phase 14 | Complete |
| SDKI-05 | Phase 12 | Complete |

**Coverage:**

- v2.1 requirements: 11 total
- Mapped to phases: 11
- Unmapped: 0

---
*Requirements defined: 2026-07-29*
*Last updated: 2026-07-29 after roadmap mapping*
