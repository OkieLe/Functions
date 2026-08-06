# Functions Todo

## What This Is

Functions Todo is an Android 16+ App Functions verification workspace. It contains the shipped Todo provider, an independent privileged App Functions Explorer, and a UI-neutral Kotlin/Android App Functions Agent SDK for privileged hosts.

The shipped v1.0 provider exposes a complete six-function contract with stable identifiers, strict calendar dates, deterministic ordering, shared Room persistence, typed failures, persistent invocation history, and in-app diagnostics and contract reference surfaces. Milestone v2.0 closes the independent-caller boundary with a human-operated, metadata-driven Explorer plus the AOSP build and permission integration needed to run it as an authorized system application.

## Core Value

An authorized independent application can reliably discover and invoke installed App Functions, and a human can clearly verify each call and its result.

## Current State

**Shipped:** v2.4 SDK Cleanup & Explorer Migration on 2026-08-06; v2.3 SDK Quality & Migration Readiness on 2026-08-04; v2.2 SDK Diagnostics & Explorer Adoption Seams on 2026-07-31; v2.1 App Functions Agent SDK on 2026-07-30; v2.0 App Functions Explorer on 2026-07-28; v1.0 MVP shipped on 2026-07-23

- Six service-backed App Functions cover create, complete, delete, due-date change, deadline listing, and partial-description search.
- Room persists Todo state and complete success/typed-failure invocation audits across process restarts.
- The Material Todo and Diagnostics UI visibly verifies exact stable-ID lifecycle changes and the shared function contract.
- All 52 v1 and hardening requirements, 28 plans, and six phase verifications passed at the approved authorized-adb provider boundary.
- The codebase contains approximately 8,108 lines of Kotlin and targets Android 16+.
- The independent privileged Explorer now provides readiness, provider-neutral Functions catalog, bounded forms, confirmed invocation, sanitized durable History, and installed Todo correlation.
- All 30 v2.0 requirements, six phase verifications, and 43 plans passed; the remaining audit note is that history IDs are not rendered in the UI and were captured through read-only database inspection.
- The independent SDK provides package-scoped serializable discovery, immutable explicit selections, bounded serializable conversion, and exact at-most-once invocation outcomes without Todo or Explorer dependencies.
- All 11 v2.1 requirements, three phase verifications, and 21 plans passed. Installed privileged-host proof is deferred because this repository does not yet contain a privileged Android 16+ SDK host application.
- The SDK now provides restart-safe, privacy-safe diagnostic history, explicit prospective payload-capture policy, deterministic filtered cursor viewports, and a public-only future Explorer adoption seam.
- All seven v2.2 requirements, three phase verifications, and 11 plans passed. Explorer production migration and privileged installed-host validation remain future work.
- Phase 21 validated the v2.3 consumer release boundary: checked ABI/facade contracts, direct API-JAR and minified-AAR artifact-only consumption, and a claim-by-environment evidence matrix. Confirmation and invocation remain explicitly deferred until an authorized provider runtime exposes a public discoverable descriptor; Explorer migration and privileged-AOSP proof remain future work.
- All 15 v2.3 requirements, four phase verifications, 24 plans, and the cross-phase integration audit passed. The durable-diagnostics failure-injection investigation was resolved with API-36 migration/reopen coverage.
- Phase 22 completed the v2.4 public-workflow authority reset: the SDK now exposes interface-only staged handles, Android privately issues authentic authority by descriptor identity, scripted one-shot behavior is concurrency-safe, and staged v2.4 artifacts prove legal fakes versus separately denied private issuers/minters.
- v2.4 shipped the staged public SDK boundary, Android-private authority/decomposition, clean SDK-owned diagnostics, and the package-scoped public-SDK Explorer journey. Release-consumer and AOSP bundle checks passed; the AOSP-02 target-runtime proof is an explicit accepted waiver.

## Next Milestone Goals

No next milestone is defined. Candidate follow-ups are the DIA-02 and EXP-04 automated behavior proofs from the v2.4 audit; AOSP-02 remains optional unless its accepted waiver is revisited.

## Requirements

### Validated

- ✓ A user or authorized App Function caller can create a valid dated Todo and see the same Room-persisted item in the Android UI — Phase 1.
- ✓ Each Todo has an opaque stable ID, description, calendar due date, and completion status; duplicate descriptions receive distinct IDs — Phase 1.
- ✓ `createTodo(description, dueDate)` is discoverable and executable while the activity is closed and returns the created Todo with its stable ID — Phase 1.
- ✓ Blank descriptions and invalid ISO calendar dates fail without persisting partial data — Phase 1.
- ✓ Agent-created Todos appear reactively in deterministic order with transient, non-replaying visual feedback — Phase 1.
- ✓ A user can create, view, complete, reschedule, and delete persisted Todos through the Android UI — Phase 2.
- ✓ An Agent can complete, reschedule, or delete exactly the intended Todo by stable ID and receive authoritative Todo details — Phase 2.
- ✓ Unknown stable IDs and invalid reschedule dates return typed App Function errors without changing another Todo — Phase 2.
- ✓ App Function lifecycle mutations persist and become visibly attributable in the open Todo UI — Phase 2.
- ✓ An Agent can discover and invoke `listTodosBefore(date)` to receive pending Todos due strictly before the supplied calendar date, including their stable IDs — Phase 3.
- ✓ An Agent can discover and invoke `searchTodos(query)` to perform a Unicode-aware, case-insensitive partial-description search across pending and completed Todos — Phase 3.
- ✓ Query App Function calls return structured successes or actionable invalid-argument errors, with deterministic due-date-then-ID results — Phase 3.
- ✓ A persistent invocation history records each App Function name, exact inputs, outcome or typed error, and timestamp across process restarts — Phase 4.
- ✓ A developer can inspect newest-first invocation details and the complete shared six-function contract in the Android diagnostics UI — Phase 4.
- ✓ Installed end-to-end verification through authorized `adb shell cmd app_function` covers all six functions, documented results and errors, closed-activity execution, and visible Todo/Diagnostics evidence on Android 16/API 36 — Phase 5, with the retained execution-history caveat.
- ✓ Successful Todo mutations and their invocation audits commit atomically, while typed failures remain caller-visible and auditable — Phase 05.1.
- ✓ Foreground App Function feedback is privacy-safe, one-shot, non-replaying, and visibly recoverable after an invalid call — Phase 05.1.
- ✓ Light/dark, portrait/landscape, large-font, keyboard, direct-retry, History, and six-function Contract surfaces passed the SHA-bound Android 16 human matrix — Phase 05.1.
- ✓ Installed end-to-end verification proves provider-independent discovery, successful Todo mutation/query correlation, typed failure handling, sanitized history behavior, reopen persistence, and no automatic replay — Phase 11, with history-ID and artifact-identity caveats.
- ✓ A platform developer can browse installed App Functions by owning application and inspect their metadata and enabled state — v2.0.
- ✓ A platform developer can enter supported common argument types through metadata-derived forms and is clearly warned when a schema is unsupported — v2.0.
- ✓ Every invocation requires explicit confirmation of the target application, function, and arguments — v2.0.
- ✓ The Explorer displays structured successes and typed failures and retains a sanitized invocation history across restarts — v2.0.
- ✓ A generic AOSP 16 build can include and authorize the Explorer using repository-supplied integration assets and instructions — v2.0.
- ✓ A privileged AI-agent app can list App Functions for a specific package through an independent SDK — v2.1.
- ✓ A privileged AI-agent app can explicitly invoke a selected App Function with serializable requests and results — v2.1.
- ✓ A privileged SDK host can inspect persisted invocation history through bounded newest-first viewports filtered by package, function, outcome, and time — v2.2.
- ✓ A host can configure and update SDK diagnostics at runtime, including payload-capture behavior — v2.2.
- ✓ The SDK captures full serialized request/result values only when payload capture is explicitly enabled and retains a safe envelope by default — v2.2.
- ✓ A future Explorer adopter has a documented, stable SDK adapter seam while the SDK remains independent of Explorer and Functions Todo — v2.2.
- ✓ SDK maintainers can protect the v2.3 public ABI/facade, independently consume the released API JAR and Android AAR, and assess the five Explorer flows through behavior-backed or explicitly deferred public evidence — Phase 21.
- ✓ Hosts have an Android-free explicit workflow, exact one-dispatch Android reliability, privacy-safe durable diagnostics, and a verified release-consumer contract — v2.3.
- ✓ Explorer uses only the public SDK for a package-scoped discovery-to-history workflow — Phase 25.
- ✓ The SDK now exposes one staged public workflow while Android-private implementation exclusively issues authority and preserves exact one-shot invocation behavior — v2.4.
- ✓ Explorer uses the supported public SDK boundary for package-scoped discovery, immutable review, terminal recovery, and SDK-owned diagnostic history — v2.4.
- ✓ Release artifacts and generic AOSP bundle policy are validated for the migrated Explorer boundary — v2.4; target-runtime AOSP-02 proof is explicitly waived.

### Active

No active requirements until the next milestone is defined.

### Out of Scope

- Natural-language AI planning or autonomous function selection — v2.0 is a human-operated developer Explorer.
- Complete rendering of every recursive App Functions schema — v2.0 supports common scalar, enum, and simple-object inputs and reports unsupported complex schemas.
- Autonomous function selection or natural-language intent matching — callers explicitly select the function after discovery.
- Cross-package global catalog discovery — Explorer accepts an explicit package filter so the SDK remains package-scoped.
- Accounts, authentication, and cloud synchronization — local end-to-end App Functions verification is the v1 goal.
- Reminders and notifications — not required to verify the Todo function contract.
- Recurring Todos — adds scheduling semantics unrelated to the core verification scenario.
- Shared lists and collaboration — multi-user behavior is outside the local verification scenario.
- Automatic diagnostic-history expiry, SDK-managed retention limits, and a host clear/delete API — v2.2 keeps durable history until external application-data removal.

## Context

- v1.0 shipped on 2026-07-23 with six verified phases, 28 plans, and 66 implementation tasks.
- v2.0 targets platform developers and verification engineers working with a generic Android 16 AOSP build.
- The Explorer is independent of Functions Todo; the Todo provider serves as its deterministic installed test fixture.
- The Explorer is expected to be built into the system image and receive restricted App Functions permissions through AOSP product configuration.
- The application targets Android 16 and newer because it provides functions through the standard Android App Functions API.
- The primary consumer is a separate AI Agent application that discovers the app and its advertised functions through the platform API.
- The UI must also support normal Todo operations directly so the application remains useful as a standalone test fixture and provides visible proof of mutations.
- Due dates are local calendar dates without time-of-day or time-zone semantics.
- `listTodosBefore(date)` uses an exclusive boundary and returns pending items only.
- `searchTodos(query)` searches descriptions using case-insensitive partial matching and includes both pending and completed items.
- Search and list results include stable Todo IDs so the Agent can address later mutation calls unambiguously.
- Duplicate descriptions are allowed because stable IDs, rather than descriptions, identify Todos.
- v2.1 shipped an Android-free public SDK contract; its Android adapter is verified by 80 local tests, while privileged installed-host validation remains future work.
- v2.2 focuses on diagnostic history and future Explorer adoption preparation; it does not include an Explorer migration or privileged installed-host proof.
- v2.2 shipped 2026-07-31 with seven validated requirements, 11 plans, and three verified phases; the archive is the authoritative milestone record.
- v2.4 begins from the unpublished v2.3 SDK boundary: breaking cleanup is allowed, but Explorer must consume only supported public SDK APIs and must not depend on SDK-private transport, authority, Room, or friend seams.
- v2.4 shipped on 2026-08-06 with five phases and 27 plans. The milestone audit records two focused automated behavior follow-ups (DIA-02 and EXP-04) and the accepted AOSP-02 waiver.

## Constraints

- **Platform**: Android 16+ — required for the standard App Functions API being verified.
- **Storage**: Todo state and invocation history must persist locally — verification must survive closing and reopening the app.
- **Identity**: Existing Todo mutations accept only opaque stable IDs — avoids ambiguity and decouples callers from storage internals.
- **Date semantics**: Due dates are calendar dates only — keeps the verification contract deterministic and avoids time-zone edge cases.
- **Explorer integration**: Ship generic AOSP 16 integration assets rather than binding to one device product — keeps the deliverable reusable by platform builders.
- **Authorization**: The Explorer may rely on system-image placement and device-controlled restricted permissions — ordinary third-party APK installation is not an acceptance path.
- **Invocation safety**: Every execution requires an explicit human confirmation screen — arbitrary installed functions can perform consequential actions.
- **Schema scope**: Render common scalar, enum, and simple-object arguments; mark unsupported complex schemas without executing — keeps the first generic caller bounded and truthful.

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Build a fully interactive Todo UI in addition to App Functions | Human verification should be immediate, and the app should work as a standalone test fixture | ✓ Create-and-view slice validated in Phase 1 |
| Use opaque stable IDs for all existing-item mutations | Descriptions may be duplicated or changed; IDs provide deterministic addressing | ✓ Identity model validated in Phase 1 |
| Return IDs from creation and query functions | The Agent needs a supported way to obtain IDs before mutations | ✓ Creation validated in Phase 1; query results validated in Phase 3 |
| Use calendar-only due dates | Simpler, deterministic contract without time-zone ambiguity | ✓ Strict ISO boundary and localized display validated in Phase 1 |
| Make `listTodosBefore` exclusive and pending-only | Matches the function name literally and focuses on outstanding work | ✓ Validated in Phase 3 |
| Use case-insensitive partial matching for `searchTodos` | Lets the Agent recover IDs without knowing an exact full description | ✓ Unicode-aware literal matching validated in Phase 3 |
| Keep a persistent App Function invocation history | Makes execution, inputs, results, failures, and timing visibly verifiable | ✓ Persistence, diagnostics, and installed closed-activity UAT validated in Phase 4 |
| Compile against SDK 37 while retaining minSdk/targetSdk 36 | App Functions alpha10 and Lifecycle require the API 37 compile surface without changing the Android 16+ runtime floor | ✓ Build and installed API 36 execution validated in Phase 1 |
| Keep durable rows in Room Flow and creation origin in a replay-0 event | Persistence must survive recreation while transient Agent styling must not replay | ✓ Reactive and no-replay behavior validated in Phase 1 |
| Keep Agent mutation feedback in a sequential replay-0 event stream | Every committed mutation needs visible attribution without replacing earlier feedback or polluting durable state | ✓ Live completion, reschedule, delete, and failure UAT validated in Phase 2 |
| Own query selection and due-date-then-ID ordering in Room, then apply NFC/full Unicode case-folded literal search without reordering candidates | Query results must be deterministic while matching Unicode descriptions consistently | ✓ Deadline and search semantics validated in Phase 3 |
| Return query results through one `TodoQueryResult` wrapper containing full Todo snapshots and count | Both query functions need one stable, typed result shape that exposes IDs | ✓ Installed calls validated in Phase 3 |
| Carry only closed operation/outcome values through replay-0 query feedback | Live proof must be visible without retaining caller inputs, Todo IDs, or row presentation state | ✓ Live feedback and no-replay behavior validated in Phase 3 |
| Use authorized `adb shell cmd app_function` as the Phase 5 caller boundary | The repository can prove the installed provider on API 36 without misrepresenting an unavailable separate Agent application | ✓ Phase 5 installed and human-visible verification passed with its execution-history caveat; intended external-Agent UAT remains deferred |
| Commit successful Todo mutations and invocation audits through one Room transaction | A caller-visible success must never outlive a missing or partial audit record | ✓ Forced-failure and full-suite evidence validated in Phase 05.1 |
| Bind corrected human evidence to one fully tested APK SHA-256 | Failed attempts and corrected runs must remain distinguishable and reproducible | ✓ All 16 blocking foreground/configuration rows passed in Phase 05.1; external-Agent and real TalkBack proof remain residual |
| Build v2.0 as an independent privileged Explorer plus generic AOSP integration | Device-wide discovery and execution require platform authorization and must remain reusable across products | ✓ Shipped in v2.0 |
| Require confirmation before every Explorer invocation | A generic caller can trigger consequential behavior in arbitrary providers | ✓ Shipped in v2.0 |
| Support common metadata-derived inputs before recursive schemas | Scalar, enum, and simple-object coverage delivers a useful generic caller while unsupported complexity remains explicit | ✓ Shipped in v2.0 |
| Capture diagnostics only after the platform dispatch boundary and keep failures fail-open | Diagnostic history must not alter the one-attempt invocation contract or expose payloads by default | ✓ Shipped in v2.2 |
| Make payload capture prospective, success-only, bounded, and all-or-nothing | A policy change must never alter an in-flight attempt or persist partial sensitive content | ✓ Shipped in v2.2 |
| Keep Explorer adoption as a documented public-only seam | The SDK must remain independent until Explorer has an intentional production migration | ✓ Shipped in v2.2 |
| Make Explorer package-scoped for SDK adoption | The public SDK discovers an explicit package; a package filter preserves a provider-neutral UI without adding global SDK discovery | ✓ Validated in Phase 25 |
| Remove unpublished SDK compatibility and diagnostic-schema migration baggage | No released SDK consumer or persistent published schema requires preserving pre-release transitions | ✓ Shipped in v2.4 |
| Keep Explorer package-scoped and public-SDK-only | The verifier should own presentation, while SDK-private transport authority and duplicate persistence remain unavailable | ✓ Shipped in v2.4 |

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition** (via `$gsd-transition`):
1. Requirements invalidated? → Move to Out of Scope with reason
2. Requirements validated? → Move to Validated with phase reference
3. New requirements emerged? → Add to Active
4. Decisions to log? → Add to Key Decisions
5. "What This Is" still accurate? → Update if drifted

**After each milestone** (via `$gsd-complete-milestone`):
1. Full review of all sections
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state

---
*Last updated: 2026-08-06 after shipping v2.4 SDK Cleanup & Explorer Migration*
