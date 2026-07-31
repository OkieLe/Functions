# Project Milestones: Functions Todo

## v2.2 SDK Diagnostics & Explorer Adoption Seams (Shipped: 2026-07-31)

**Phases completed:** 3 phases, 11 plans, 20 tasks

**Key accomplishments:**

- Android-free, serializable diagnostic envelopes with a strict D-03 allowlist and fake-safe one-shot history defaults.
- Private Room v1 storage persists only the approved diagnostic envelope with restart-safe bounded ordering and silent fail-open behavior.
- Android terminal diagnostics now record one privacy-safe D-03 envelope only after exact platform dispatch, without changing callback, timeout, cancellation, or retry semantics.
- Explicit approval locks opt-in, all-or-nothing durable request and successful-result JSON capture before the Room v2 migration.
- Android-free capture policy, filtered paged history, and compatibility defaults make diagnostic capture explicit, bounded, and safe for existing SDK fakes.
- Prospective capture plans now persist only bounded canonical request/result pairs after successful single dispatch, with a lossless Room v1-to-v2 history upgrade.
- Durable Android diagnostic history now supports exact metadata filters and snapshot-bound newest-first pages through private HMAC-authenticated continuation cursors.
- A deterministic held-callback regression now proves that a disabled invocation remains payload-free after a runtime enablement, while the next successful invocation captures a bounded JSON pair through Room history.
- A public-only Android host fixture and adoption guide now define explicit discovery, selection, one invocation, diagnostics, and typed history pagination for future Explorer owners.
- Host-fixture isolation regressions and an API-36 release matrix now protect the portable SDK seam, normal AAR inspection, cursor behavior, exact dispatch, and migration proof.
- API-36 public-factory construction proof and a future-host guide that begins with the configured AppFunctionSdk entry point.

---

## v2.1 App Functions Agent SDK (Shipped: 2026-07-30)

**Phases completed:** 3 phases, 21 plans, 14 tasks

**Key accomplishments:**

- Android-free Kotlin SDK contract with serializable scoped discovery, immutable global selections, explicit stale revalidation, and deterministic loss-aware metadata fingerprints.
- Android App Functions adapter with package-scoped discovery, conservative availability evidence, guarded platform scope authority, and bounded portable metadata snapshots.
- Snapshot-provenance selection, bounded loss-aware metadata normalization, and auditable API-37 scope reconciliation.
- SDK-issued discovery provenance for production selection, plus bounded canonical metadata candidates with collision-safe enum loss evidence.
- Android-client identity-bound selection authority and a strict terminal budget for normalized metadata evidence.
- Terminal loss-aware metadata normalization and a release-AAR Java boundary that permits production client construction only through `AppFunctionSdk.create(Context)`.
- Bounded provider-text exhaustion evidence and a release-AAR construction boundary that leaves `AppFunctionSdk.create(Context)` as the production entry point.
- 1. [Rule 1 - Bug] Corrected false-positive same-owner bytecode edges
- Java-private factory nestmates make `AppFunctionSdk.create(Context)` the only normal JVM route to the Android discovery client, with release-AAR access checks and exact-package adversary coverage.
- Android-free canonical request/result value models with deterministic object identity, fixed conversion budgets, and redacted RFC-6901 loss diagnostics.
- Portable, schema-directed argument preflight with exact scalar matching, fixed all-or-nothing limits, and redacted deterministic rejection diagnostics.
- Issuer-bound alpha10 preflight preserves exact portable types, omitted fields, and explicit-null rejection without retaining prepared transport data.
- Android AppSearch responses now decode into bounded, Android-free result objects with exact numeric semantics and locally retained redacted conversion loss.
- Factory-authorized portable invocation now reaches one direct callback bridge and returns a closed, serializable Android-free outcome.
- Invocation now rechecks only the originally selected target, issues at most one platform call, and makes every post-dispatch uncertainty explicit.
- Kotlin’s supported `AppFunctionSdk.create(Context)` now owns the bounded discovery witness path while preserving exact one-dispatch invocation behavior and read-only release-AAR validation.
- The Android SDK now proves factory-issued exact callback dispatch, closed zero-dispatch rejections, and pre-boundary system failure mapping through a controllable internal platform.
- Factory-issued Android invocations now have deterministic proof of post-dispatch cancellation, callback-race, decode-failure, exact-watchdog, and later-call-only behavior.

---

## v2.0 App Functions Explorer (Shipped: 2026-07-28)

**Phases completed:** 6 phases, 43 plans, 41 tasks

**Key accomplishments:**

- Independent Android Explorer and smoke-provider applications with a Compose launcher and executable anti-coupling contract
- Fail-closed six-stage Android readiness pipeline with bounded diagnostics and an isolated alpha10 App Functions gateway
- Always-visible Material readiness dashboard with immutable refresh state, exact copyable evidence, semantic status, and aggregate-ready fixed smoke gating
- Independent protected alpha10 smoke provider with one zero-argument function returning an immutable bounded marker
- Fixed alpha10 zero-argument smoke dispatch with immutable review, consumed one-call authorization, refresh-safe exactly-once state, and bounded stage evidence
- Exact-contract host and installed validators that fail closed without turning host checks into product proof
- Pinned BP4A product image with exact `/product` authorization, indexed cross-package metadata, and one human-reviewed Binder smoke result
- Pinned Android 16 QPR2 BP4A product authority with approved user, App Functions viability, integration, and bounded indexing contracts
- Product-neutral AOSP `/product` bundle with deterministic unsigned staging, exact privileged allowlisting, and clean-image-aware integration guidance
- Immutable Explorer catalog contracts and a deterministic alpha10 normalizer now preserve every advertised detail while bounding untrusted recursive schema graphs.
- One unfiltered alpha10 search now becomes a complete, deterministic Explorer-owned catalog snapshot with package-safe labels, coherent enabled state, and fail-closed bounded errors.
- A pure literal filter/diff reducer and cancellation-safe immutable ViewModel now keep the last authoritative catalog browsable while explicit refreshes replace it atomically.
- An accessible application-grouped catalog and summary-first read-only detail flow now expose every normalized function state and metadata distinction through runnable host Compose contracts.
- A readiness-authorized activity route now opens one retained provider-neutral catalog, navigates to current-snapshot details by FunctionKey, and returns normally without hidden refresh or execution paths.
- PASS.
- 1. [Rule 3 - Blocking setup] Permission setup was replaced by the approved reversible disabled-provider setup.
- Three independently approved installed interactions preserved one authoritative catalog snapshot; typing, continuity return, and a 30-second idle wait produced no silent discovery or polling.
- Permission-revocation setup was rejected as non-changeable on the target image; the user nevertheless reported `pass` against the separately approved stale-state checklist, while the exact installed failure category remains unobserved.
- Three separately approved installed interactions verified detail metadata, 1.3 large-font reachability, and landscape rotation without function execution or Refresh.
- Explorer-owned alpha10 form schemas now support scalar/string-enum and one shallow object inputs while fail-closing unsupported metadata with exact paths and reasons.
- Pure form validation now preserves tri-state presence, strictly parses supported scalars/enums, validates shallow objects, and returns canonical typed fields or exact bounded errors.
- Validated canonical form fields now encode through a provider-neutral alpha10 `AppFunctionData.Builder` seam, including approved shallow objects and fail-closed null behavior.

---

## v1.0 MVP (Shipped: 2026-07-23)

**Delivered:** A native Android 16+ Todo provider whose six standard App Functions can be discovered, invoked, audited, and visibly verified through the installed authorized-adb boundary.

**Phases completed:** 1–5 plus inserted Phase 05.1 (28 plans, 66 tasks)

**Key accomplishments:**

- Built a persistent Android 16+ Todo application with stable IDs, strict calendar dates, deterministic ordering, and a complete Material UI.
- Exposed six typed App Functions for creation, exact-ID mutations, deadline listing, and partial-description search.
- Verified installed discovery, cold-start execution, typed failures, and stable-ID lifecycle behavior through authorized API 36 `adb`.
- Added durable invocation auditing, newest-first diagnostics, and an in-app Contract reference driven by the same six-function catalog.
- Hardened mutation/audit atomicity, privacy-safe feedback, deterministic UI behavior, and fixed-build human verification.
- Completed final UI polish with a custom launcher icon, a single title bar, and standard Material expansion indicators.

**Stats:**

- 199 files changed
- 8,108 lines of Kotlin
- 6 phases, 28 plans, 66 tasks
- 3 days from first implementation commit to final feature commit

**Git range:** `4bf5d5e` → `680457f`

**Closeout:** Verified closeout; all 52 milestone requirements and all six phase verifications passed.

**Residual proof boundaries:**

- End-to-end discovery and invocation through the intended separate AI Agent application.
- Real TalkBack speech, focus order, and live-region timing.
- Phase 5 retains its exact `PASS WITH EXECUTION-HISTORY CAVEAT` evidence status.

**What's next:** Define fresh requirements for the next milestone, with verification controls, safety/scale, external-Agent proof, and real TalkBack proof as candidate directions.

---
