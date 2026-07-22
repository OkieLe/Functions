# Phase 4: Discover and Diagnose - Context

**Gathered:** 2026-07-22
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 4 makes the existing six-function App Functions contract fully discoverable and auditable. Every authorized App Function attempt records its exact inputs, success result or typed failure, and timestamp in persistent local history. A dedicated Diagnostics screen lets a human inspect that newest-first history and read an in-app reference whose semantics match the Agent-readable metadata.

This phase does not change the six functions' established behavior, add new functions, record direct UI operations as Agent calls, add history retention/clearing/export controls, or certify the intended external Agent end to end. Those items are already fixed, deferred to v2, or assigned to Phase 5.

</domain>

<decisions>
## Implementation Decisions

### Invocation History Rows

- **D-01:** Each collapsed history row shows the function name, explicit success or failure status, timestamp, and a one-line input summary.
- **D-02:** Show relative time in the history row, such as “2 minutes ago,” and show the exact local date and time in invocation details.
- **D-03:** Distinguish success and failure with a status icon, an explicit **Success** or **Failed** label, and semantic color; do not rely on color alone.
- **D-04:** Tapping a history row opens a detail sheet with its complete inputs, result or error, and exact timestamp.

### Input and Outcome Details

- **D-05:** Present inputs as labeled fields using the function's parameter names and preserve their exact values; do not substitute a raw payload or paraphrase.
- **D-06:** Display every stable Todo ID in full monospaced text with a dedicated Copy button, consistent with the existing Todo ID sheet.
- **D-07:** Successful details show every returned field. Todo results include the full Todo snapshot; query results include every returned Todo and the result count.
- **D-08:** Failed details show the typed error category and actionable error message as separate labeled fields.

### Diagnostics Navigation

- **D-09:** Add a diagnostics icon to the Todo list's top app bar. It opens a dedicated Diagnostics screen rather than an overflow destination or persistent bottom navigation.
- **D-10:** The Diagnostics screen has two top tabs: **History** and **Contract**.
- **D-11:** Diagnostics always opens on History; do not remember the last selected tab across navigation or process restarts.
- **D-12:** An empty History tab says **No App Function calls yet** and guides the user to invoke a function through an authorized Agent. Do not display sample rows.

### In-App Contract Reference

- **D-13:** Present one expandable card per function. Its collapsed state shows the function name and purpose.
- **D-14:** An expanded card shows the purpose, typed signature, labeled parameters, result fields, possible errors, and all function-specific rules.
- **D-15:** Include one valid input and an abbreviated success result example for each of the six functions.
- **D-16:** The contract may use human-friendly structure and wording, but every rule and field must remain semantically identical to the advertised Agent-readable metadata.

### the agent's Discretion

- Exact icons, spacing, card styling, tab styling, semantic colors, relative-time wording thresholds, and detail-sheet layout, provided accessibility and the decisions above are preserved.
- Invocation-record schema, Room migration structure, serialization format, and interception/decorator shape used to persist both returned results and thrown typed failures.
- Exact one-line input-summary formatting and example fixture values, provided summaries are unambiguous and full exact values remain available in details.
- How metadata and in-app contract content share a source or validation mechanism, provided semantic drift is prevented and tested.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product and Scope

- `.planning/PROJECT.md` — Core value, Android 16 boundary, persistent-history requirement, and established six-function semantics.
- `.planning/REQUIREMENTS.md` — Phase 4 requirements DISC-01–05 and DIAG-01–07, including persistent attempts, typed failures, dedicated UI, and contract reference.
- `.planning/ROADMAP.md` § Phase 4 — Fixed goal, dependency, three planned slices, and five success criteria.
- `.planning/STATE.md` — Current Phase 4 position and preview App Functions / trusted-caller concerns.
- `.planning/phases/03-find-and-list/03-CONTEXT.md` — The final query contracts, sanitized transient feedback rules, and Phase 4 diagnostics deferral carried into this phase.

### Existing Implementation

- `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` — All six annotated service methods, current instructions, repository delegation, and typed error mapping.
- `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` — Shared repository boundary and the distinction between durable Todo state and replay-zero live feedback.
- `app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt` — Current Room database definition and schema version where persistent invocation storage must integrate.
- `app/src/main/java/io/github/ole/todo/ui/MainActivity.kt` — Current single-screen Compose entry point and ViewModel construction.
- `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` — Existing top app bar, scaffold, snackbar host, sheets, and Todo presentation patterns.
- `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt` — Stable typed single-Todo result fields that history and contract details must represent.
- `app/src/main/java/io/github/ole/todo/appfunctions/TodoQueryResult.kt` — Typed query result wrapper containing ordered Todo snapshots and count.

No external specifications or ADRs were referenced during discussion.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `BaseTodoAppFunctionService`: Its six thin generated-provider methods are the single boundary around which audit persistence and complete metadata validation can be applied.
- `TodoDatabase` and the Application-lifetime repository wiring: Extend the existing local Room source of truth with durable invocation records that survive process death.
- `TodoScreen` Material patterns: Reuse its top app bar, scaffold, modal sheet, typography, semantic colors, and accessibility conventions for Diagnostics.
- `TodoFunctionResult` and `TodoQueryResult`: Reuse these authoritative transport shapes when recording and rendering successful outcomes and contract result fields.

### Established Patterns

- All App Functions are service-backed, suspendable, and executable without an activity; diagnostics recording must preserve that cold-start behavior.
- Repository/domain code owns validated behavior while the service boundary translates failures to typed App Function exceptions.
- Room persists durable data; replay-zero flows are reserved for live attribution and must not become the history store.
- Stable IDs are opaque exact strings, ISO dates are calendar-only values, and query order and matching rules are already locked.

### Integration Points

- Add invocation persistence to the Room database with a migration from the current Todo-only schema.
- Wrap all six service executions so every success and every typed failure is persisted without mislabeling direct repository calls from the UI.
- Add reactive newest-first history observation and Diagnostics UI state alongside the current Todo screen flow.
- Add top-app-bar navigation from `TodoScreen` into a dedicated Diagnostics destination with History and Contract tabs.
- Validate generated metadata and the in-app contract model together so function names, parameter/result fields, errors, and special semantics cannot drift.

</code_context>

<specifics>
## Specific Ideas

- A collapsed history row should read like a concise audit event: function, status, relative time, and one-line input summary.
- Invocation details should feel structured rather than developer-raw: labeled exact fields, monospaced copyable IDs, complete returned records, and distinct error category/message fields.
- The empty-state wording is specifically **No App Function calls yet**, followed by authorized-Agent guidance.
- Contract cards balance scanning and depth: name/purpose when collapsed, full typed rules plus one successful example when expanded.

</specifics>

<deferred>
## Deferred Ideas

- Clearing history, configurable retention, and exporting/copying diagnostics remain v2 requirements SAFE-02 and CTRL-03.
- End-to-end discovery and invocation through the intended external AI Agent remains Phase 5.

</deferred>

---

*Phase: 4-discover-and-diagnose*
*Context gathered: 2026-07-22*
