# Project Research Summary

**Project:** Functions Todo
**Domain:** Android 16+ App Functions provider and Todo verification application
**Researched:** 2026-07-20
**Confidence:** HIGH

## Executive Summary

Functions Todo should be built as a small native Kotlin application with two equal entry points: a Compose UI for human interaction and a service-backed App Functions surface for an authorized external Agent. Both must use one Room-backed repository so Agent calls work when the activity is closed, survive process death, and appear immediately in the UI. The App Function boundary should contain only supported serializable DTOs, ISO calendar-date strings, opaque IDs, rich metadata descriptions, and typed exceptions.

The largest risk is API churn. App Functions is still an experimental preview, and the July 2026 `1.0.0-alpha10` release introduced `@AppFunctionServiceEntryPoint` and changed provider structure while the main integration guide still shows alpha09. The roadmap should therefore prove code generation, manifest wiring, installed discovery, and one cold-start execution before investing in the full UI. A second major risk is confusing a successful unit test with a working system integration; API 36 adb and real Agent verification are mandatory release criteria.

## Key Findings

### Recommended Stack

Use Android SDK 36 as the minimum/target contract, Kotlin with AGP 9.3.0, Gradle 9.5, JDK 17, AppFunctions 1.0.0-alpha10, stable Compose/Material 3, Room 2.8.4, KSP, coroutines/Flow, and both Robolectric and instrumented tests. Isolate App Functions code because its alpha API may change.

**Core technologies:**
- Jetpack AppFunctions 1.0.0-alpha10: typed provider surface and generated service/metadata
- Room 2.8.4: process-safe persisted Todo and invocation state
- Compose 1.11.4 / Material 3 1.4.0: interactive Todo and diagnostics UI
- AppFunctionTestRule + API 36 device tests: local speed plus authoritative system verification

### Expected Features

**Must have (table stakes):**
- Persisted interactive Todo create, view, complete, reschedule, and delete
- Six discoverable Agent functions with the agreed exact semantics
- Stable IDs returned from creation and both query functions
- Typed validation/not-found errors and deterministic query ordering
- Rich function/parameter/result descriptions for Agent reasoning
- Persistent success/failure invocation history
- Cold-start, installed-metadata, and end-to-end execution verification

**Should have (competitive):**
- Diagnostics history with visible payloads/outcomes and copyable IDs
- In-app contract help mirroring generated metadata
- Metadata self-check if cross-app troubleshooting proves difficult

**Defer (v2+):**
- Accounts/sync, reminders, recurrence, collaboration, expanded filters, and runtime enable/disable controls

### Architecture Approach

Use a single app module initially, organized by `appfunctions`, `domain`, `data/local`, and `ui`. The generated service and Compose ViewModels call the same repository. Transport DTOs, domain models, and Room entities remain distinct. Each App Function wraps repository work with persistent audit recording while preserving typed results and errors.

**Major components:**
1. Generated App Function service — discovery, deserialization, execution, and structured response
2. Todo repository — stable IDs, validation, mutations, deadline query, and text search
3. Room database — Todo and invocation persistence
4. Compose UI — direct Todo operations and visible diagnostics
5. Verification suite — repository tests, AppFunctionTestRule tests, UI tests, adb/device UAT

### Critical Pitfalls

1. **Stale alpha examples** — implement against alpha10 reference/release notes, not copied alpha09 imports.
2. **Compile success mistaken for discovery** — inspect KSP output, merged manifest, adb metadata, and Agent discovery.
3. **Unsupported boundary types** — use required strings/primitives/nested serializable DTOs; validate ISO dates.
4. **Activity/in-memory coupling** — use service-backed global functions and Room as the source of truth.
5. **Weak Agent metadata** — explicitly describe stable IDs, exclusive date boundary, pending-only list, and completed-inclusive partial search.
6. **Destructive deletion ambiguity** — require stable ID, return deleted identity, and retain an audit record.

## Implications for Roadmap

### Phase 1: App Functions Foundation
**Rationale:** Retire the highest technical risk first.
**Delivers:** Buildable API 36 app, alpha10 KSP generation, generated service/manifest wiring, one discoverable smoke function, and local/device proof.
**Addresses:** Platform integration and metadata foundation.
**Avoids:** Building the product on stale or non-discoverable APIs.

### Phase 2: Persisted Todo Domain
**Rationale:** Both entry points require one correct source of truth.
**Delivers:** Room schema, stable IDs, date validation, repository CRUD/query semantics, invocation storage foundation, and tests.
**Uses:** Room, coroutines, Flow.
**Implements:** Domain and persistence boundaries.

### Phase 3: Interactive Todo Experience
**Rationale:** Makes the underlying behavior visible and independently usable.
**Delivers:** Compose Todo list/editor operations, deterministic state rendering, ID visibility, and UI tests.

### Phase 4: Complete App Function Contract
**Rationale:** Build all six functions on already-tested repository semantics.
**Delivers:** Serializable DTOs, rich metadata, typed errors, mutations, queries, and AppFunctionTestRule coverage.

### Phase 5: Diagnostics and End-to-End Verification
**Rationale:** The product is not done until humans and the intended Agent can prove discovery and execution.
**Delivers:** Persistent invocation UI, cold-start and failure-path verification, adb metadata checks, and external Agent UAT.

### Phase Ordering Rationale

- Prove the experimental platform seam before deeper implementation.
- Establish persistence/domain semantics before either UI or full App Function surface.
- Build the UI before full service wiring so every later function has visible feedback.
- Finish with cross-process/system verification because it depends on every preceding component.

### Research Flags

Phases likely needing deeper research during planning:
- **Phase 1:** AppFunctions alpha API may change again; re-check official reference and KSP/manifest contract immediately before implementation.
- **Phase 4:** Confirm exact alpha version exception hierarchy, metadata instructions, generated IDs, and test-rule APIs.
- **Phase 5:** Validate the intended external Agent's privileges and discovery behavior in the target Android build.

Phases with standard patterns:
- **Phase 2:** Room repository, stable IDs, date validation, and deterministic queries are established Android patterns.
- **Phase 3:** Compose CRUD UI with ViewModel/Flow is well documented.

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Current official release/reference pages checked on 2026-07-20 |
| Features | HIGH | Product contract is explicit and aligns with official App Function guidance |
| Architecture | HIGH | Standard Android repository/Room/Compose structure with isolated experimental boundary |
| Pitfalls | HIGH | Derived from current API/reference constraints and official integration/security guidance |

**Overall confidence:** HIGH

### Gaps to Address

- **Agent privilege/environment:** Cross-app discovery and execution are for trusted/system-privileged Agents; verify the intended Agent on the actual Android 16 build during Phase 1.
- **Preview churn:** Re-check AppFunctions release notes at the start of Phases 1 and 4.
- **Delete confirmation:** Direct deletion is acceptable for this controlled verification fixture, but broader distribution should revisit the official recommendation for explicit destructive-action confirmation.
- **Exact stable dependency set:** Resolve Compose BOM, Lifecycle, KSP, and test versions together when the project is scaffolded and verify with a clean build.

## Sources

### Primary (HIGH confidence)

- Context7 `/websites/developer_android` — platform discovery/execution and provider documentation
- https://developer.android.com/jetpack/androidx/releases/appfunctions
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint
- https://developer.android.com/reference/androidx/appfunctions/AppFunction
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction
- https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule
- https://developer.android.com/ai/appfunctions/add-appfunctions
- https://developer.android.com/reference/android/app/appfunctions/package-summary
- https://developer.android.com/build/releases/agp-9-3-0-release-notes
- https://developer.android.com/jetpack/androidx/releases/compose
- https://developer.android.com/jetpack/androidx/releases/room

### Secondary (MEDIUM confidence)

- https://github.com/android/architecture-samples — official Google Android Todo architecture example

---
*Research completed: 2026-07-20*
*Ready for roadmap: yes*
