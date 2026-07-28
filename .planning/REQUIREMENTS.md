# Requirements: Functions Todo — App Functions Explorer

**Defined:** 2026-07-23
**Milestone:** v2.0 App Functions Explorer
**Core Value:** An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## v2.0 Requirements

### AOSP Foundation

- [x] **AOSP-01**: A platform developer can build the Explorer as an independent app that has no code dependency on Functions Todo.
- [x] **AOSP-02**: A platform developer can add the Explorer to a generic AOSP 16 product using the supplied prebuilt-app, permission-allowlist, and product-package integration files.
- [x] **AOSP-03**: A platform developer can inspect in-app diagnostics for App Functions availability, execution permission, and package-visibility failures.
- [x] **AOSP-04**: A platform developer can prove cross-package discovery and execution through an Explorer smoke test on a clean Android 16 image.

### Discovery

- [x] **DISC-01**: A developer can browse visible installed App Functions grouped by owning application.
- [x] **DISC-02**: A developer can search or filter the catalog by application label, package, function identifier, or description.
- [x] **DISC-03**: A developer can manually refresh the catalog and receive live updates when installed App Functions change.
- [x] **DISC-04**: A developer can inspect a function's identifiers, descriptions, parameters, response schema, scope, deprecation information, and enabled state.
- [x] **DISC-05**: A developer sees distinct loading, empty, permission, visibility, stale-metadata, and platform-error states.

### Schemas and Forms

- [x] **FORM-01**: A developer can enter string, boolean, `Int`, `Long`, `Float`, and `Double` arguments using metadata-derived controls.
- [x] **FORM-02**: A developer can select string-enum arguments only from values advertised by the function metadata.
- [x] **FORM-03**: A developer can distinguish omitted, explicit-null, and entered values for optional or nullable arguments.
- [x] **FORM-04**: A developer can enter one shallow object layer whose fields use supported scalar or enum types.
- [x] **FORM-05**: A developer receives local validation for required values, numeric syntax and ranges, finite numbers, enum membership, and serialization bounds before review.
- [x] **FORM-06**: A developer can inspect a blocked function's exact unsupported schema path and reason, and cannot execute it.

### Confirmation and Execution

- [x] **EXEC-01**: A developer must review the exact target package, function, and canonical arguments before every invocation.
- [x] **EXEC-02**: A developer is required to review again if fresh metadata or enabled-state validation shows that the function contract changed.
- [x] **EXEC-03**: The invocation executes only the immutable target and canonical arguments that the developer confirmed.
- [x] **EXEC-04**: A developer cannot start duplicate or concurrent invocations from repeated taps or restored UI state.
- [x] **EXEC-05**: A developer can inspect structured success values, including explicit unsupported or truncated result nodes.
- [x] **EXEC-06**: A developer sees typed failure categories, and the Explorer never automatically retries an uncertain invocation.

### History and Privacy

- [x] **HIST-01**: A developer can inspect persisted invocation identities, target packages, function identifiers, timestamps, and outcome categories after restarting the Explorer.
- [x] **HIST-02**: Persisted argument evidence contains only presence, type, and shape summaries, never raw argument values.
- [x] **HIST-03**: Explorer storage never retains raw results, provider messages, exception extras, or stack traces.
- [x] **HIST-04**: A pre-dispatch attempt interrupted by process death is recovered as an `unknown` outcome and is never replayed.
- [x] **HIST-05**: A developer can browse newest-first history, filter it, inspect details, clear it, and rely on a bounded retention policy.
- [x] **HIST-06**: Explorer history is excluded from Android backup, and production logs contain no cross-app request or response payloads.

### Independent Verification

- [x] **VERI-01**: A developer can discover and inspect all six Functions Todo functions without Explorer code containing Todo-specific package, function, or DTO knowledge.
- [x] **VERI-02**: A developer can execute a successful Todo mutation, a Todo query, and a provider-generated typed failure through the complete form-to-confirmation UI flow.
- [x] **VERI-03**: A developer can correlate Explorer results and sanitized history with visible Functions Todo state and provider invocation history.

## Future Requirements

### Execution

- **EXEC-07**: A developer can cancel an in-flight invocation while the Explorer accurately communicates that cancellation does not guarantee provider rollback.

### History Hardening

- [x] **HIST-07**: A developer retains valid sanitized history across database upgrades through explicit Room migration coverage. — validated by `HistoryDatabaseTest.migratesVersionOneDatabaseAndAddsResultSummaries`.
- [x] **HIST-08**: A verifier can prove with adversarial secret values that Explorer databases and production logs contain no raw cross-app payloads. — validated by `HistoryIntegrationTest.adversarialSecretsDoNotReachPersistedRows` and the production-log scan.

### Extended Verification

- [x] **VERI-04**: A platform developer can reproduce the complete integration from a clean generic AOSP 16 build and capture installed permission and package-visibility evidence. — validated by the Phase 6 clean-image installed report and `.planning/VERI-04-EVIDENCE.md`.
- [x] **VERI-05**: A verifier can bind installed evidence to the AOSP build fingerprint and hashes of the Explorer APK, provider APK, and integration assets. — validated in `.planning/VERI-05-EVIDENCE.md`.
- [x] **VERI-06**: A verifier can complete the extended reboot, provider-update/stale-metadata, light/dark, rotation, large-font, keyboard, and accessibility matrix. — validated by `.planning/VERI-06-EVIDENCE.md`; all seven checks PASS.

### Expanded Schemas

- **FORM-07**: A developer can safely construct supported recursive objects, arrays, references, unions, compositions, bytes, Parcelables, and activity-scoped invocations.

## Out of Scope

| Feature | Reason |
|---------|--------|
| Autonomous AI planning or natural-language function selection | v2.0 is a deterministic, human-operated developer tool. |
| Instant, remembered, batched, scripted, or background execution | Every v2.0 call requires one explicit confirmation for one immutable request. |
| Raw payload or `AppFunctionData` editor | It would bypass the closed schema policy and make unsupported inputs appear supported. |
| Guessed defaults or silent value coercion | The Explorer must preserve caller intent and fail locally when encoding is ambiguous. |
| Function enable/disable controls for other apps | The Explorer is a caller and inspector, not a provider administration surface. |
| Todo-specific screens, adapters, package names, or DTOs | Functions Todo is a black-box acceptance fixture, not a production dependency. |
| Persistent raw arguments, results, provider messages, or exception details | Cross-app content may contain credentials, personal data, or provider internals. |
| Cloud synchronization, export, or sharing of history | v2.0 keeps sanitized diagnostics local and bounded. |

## Traceability

| Requirement | Phase | Status |
|-------------|-------|--------|
| AOSP-01 | Phase 6 | Complete |
| AOSP-02 | Phase 6 | Complete |
| AOSP-03 | Phase 6 | Complete |
| AOSP-04 | Phase 6 | Complete |
| DISC-01 | Phase 7 | Complete |
| DISC-02 | Phase 7 | Complete |
| DISC-03 | Phase 7 | Complete |
| DISC-04 | Phase 7 | Complete |
| DISC-05 | Phase 7 | Complete |
| FORM-01 | Phase 8 | Complete |
| FORM-02 | Phase 8 | Complete |
| FORM-03 | Phase 8 | Complete |
| FORM-04 | Phase 8 | Complete |
| FORM-05 | Phase 8 | Complete |
| FORM-06 | Phase 8 | Complete |
| EXEC-01 | Phase 9 | Complete |
| EXEC-02 | Phase 9 | Complete |
| EXEC-03 | Phase 9 | Complete |
| EXEC-04 | Phase 9 | Complete |
| EXEC-05 | Phase 9 | Complete |
| EXEC-06 | Phase 9 | Complete |
| HIST-01 | Phase 10 | Complete |
| HIST-02 | Phase 10 | Complete |
| HIST-03 | Phase 10 | Complete |
| HIST-04 | Phase 10 | Complete |
| HIST-05 | Phase 10 | Complete |
| HIST-06 | Phase 10 | Complete |
| VERI-01 | Phase 11 | Complete |
| VERI-02 | Phase 11 | Complete |
| VERI-03 | Phase 11 | Complete |

**Coverage:**

- v2.0 requirements: 30 total
- Mapped to phases: 30
- Unmapped: 0

---
*Requirements defined: 2026-07-23*
*Last updated: 2026-07-23 after v2.0 scope confirmation*
