# Phase 5: Verify End to End - Context

**Gathered:** 2026-07-22
**Status:** Ready for planning

<domain>
## Phase Boundary

Phase 5 proves the completed six-function Todo provider through a requirement-mapped automated suite, deterministic installed verification on a freshly reset API 36 emulator, and explicit human inspection of the Todo and Diagnostics UIs. Authorized `adb shell cmd app_function` discovery and execution is the final end-to-end caller boundary for this milestone.

The current roadmap and VERI-07 wording require the intended external AI Agent. That requirement is superseded for Phase 5 by the decision above: planning must reconcile the project artifacts so the milestone does not claim external-Agent proof. End-to-end UAT through the intended external Agent is deferred. This phase does not add provider functions or change the established Todo contract.

</domain>

<decisions>
## Implementation Decisions

### Verification Environment

- **D-01:** Treat authorized `adb shell cmd app_function` discovery and execution as the final Phase 5 end-to-end caller boundary; do not require or claim invocation by a separate Agent application.
- **D-02:** Reconcile the roadmap and requirement wording during planning so external-Agent UAT is explicitly deferred rather than silently marked complete.
- **D-03:** Require one Android 16/API 36 emulator as the installed verification target; a physical device and later Android versions are not required.
- **D-04:** Begin installed verification from cleared application data and a fresh debug APK installation so Todo and diagnostics state are deterministic.

### End-to-End Scenario

- **D-05:** Exercise all six successful calls as one chained Todo lifecycle, passing the stable ID returned by `createTodo` into later operations.
- **D-06:** Use the coherent success order `createTodo` → `changeTodoDueDate` → `listTodosBefore` → `completeTodo` → `searchTodos` → `deleteTodo`. This proves pending deadline inclusion before completion and completed-inclusive search afterward.
- **D-07:** Force-stop the app before every function call and invoke with no activity open, proving that every function independently executes through the service-backed provider boundary.
- **D-08:** After each mutation—create, reschedule, complete, and delete—open the Todo UI and visually verify the exact committed state, then close it before the next App Function call.
- **D-09:** After all six calls, inspect Diagnostics once and verify that the six newest invocation records appear in exact call order with their inputs, structured outcomes, timestamps, and stable-ID continuity.

### Coverage and Pass Criteria

- **D-10:** Build a requirement-to-test matrix for VERI-01 through VERI-03, map existing repository, generated-service, migration, reactive, and Compose tests, and add focused automated tests only for uncovered behavior.
- **D-11:** The installed verifier must execute every documented typed failure: blank create description, invalid create date, unknown IDs for complete/delete/reschedule, invalid reschedule date, invalid list date, and blank search query. Each failure must assert its documented error category and absence of unintended mutation.
- **D-12:** Installed verification must also cover every contract-defining edge: duplicate descriptions with distinct stable IDs, exclusive deadline filtering, pending-only deadline results, completed-inclusive search, successful empty query results, and deterministic due-date-then-ID ordering.
- **D-13:** Phase 5 passes only after one clean, full run with zero failures and no retries: unit tests, connected tests, debug build/install, exact six-function metadata inspection, installed success/error/edge verification, and manual UI/Diagnostics checks must all pass.

### Verification Evidence

- **D-14:** Commit one deterministic, non-interactive Phase 5 shell verifier and a requirement-to-proof matrix. Reuse the established installed-verifier patterns rather than leaving a loose command transcript.
- **D-15:** Commit a concise normalized verification report containing the target/API identity, exact function inventory, inputs, structured results or error categories, stable-ID continuity, assertions, and final status. Do not commit volatile raw command logs.
- **D-16:** Retain human-visible proof as a separate manual UAT checklist with explicit pass/fail observations for each mutation state and final Diagnostics history. Screenshots and screen recordings are not required.
- **D-17:** Keep the shell verifier non-interactive. Human UI inspection happens after automation through the separate UAT checklist, not through prompts embedded in the script.

### the agent's Discretion

- Exact Phase 5 script filename, helper-function structure, JSON parsing implementation, deterministic fixture descriptions/dates, and normalized report layout.
- Exact requirement-matrix format and placement, provided every VERI-01–08 disposition is explicit and external-Agent proof is not misrepresented.
- Exact test classes and test organization used to close automated gaps, provided existing focused coverage is reused and the one-clean-run gate remains enforceable.
- Exact manual checklist wording and navigation instructions, provided all four mutations and the final six-call Diagnostics evidence are individually observable.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product, Scope, and Verification Contract

- `.planning/PROJECT.md` — Current core value, Android 16 boundary, integration boundary, and the active external-Agent verification wording that must be reconciled.
- `.planning/REQUIREMENTS.md` — VERI-01 through VERI-08 and the existing v1 traceability table; VERI-07 must reflect the approved `adb` boundary/deferment.
- `.planning/ROADMAP.md` § Phase 5 — Fixed verification goal, three intended slices, and success criteria whose external-Agent language must be reconciled before execution.
- `.planning/STATE.md` — Current Phase 5 position and the known trusted/system-privileged external-caller concern.
- `.planning/phases/04-discover-and-diagnose/04-CONTEXT.md` — Locked six-function contract, persistent audit behavior, Diagnostics UI rules, and explicit prior deferral of final E2E certification.
- `.planning/phases/04-discover-and-diagnose/04-VERIFICATION.md` — Most recent automated and installed verification evidence to reuse rather than duplicate blindly.
- `.planning/phases/04-discover-and-diagnose/04-UAT.md` — Established conversational UAT style and the installed six-function/Diagnostics checks already observed in Phase 4.

### Existing Verification Infrastructure

- `AGENTS.md` — Repository build/test commands, API 36 device assumptions, and required `adb shell cmd app_function` verification conventions.
- `scripts/verify-installed-phase1.sh` — Existing deterministic API 36 device validation, fresh install, metadata polling, force-stop invocation, structured JSON parsing, stable-ID assertion, and normalized evidence-output pattern.
- `app/build.gradle.kts` — Unit/instrumentation test configuration, App Functions KSP generation, Room schemas, and Compose test dependencies.
- `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt` — Exhaustive shared contract and generated metadata assertions.
- `app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt` — Six-function success/failure dispatch and persistent audit patterns.
- `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt` — Create metadata, structured execution, validation, and stable-result coverage.
- `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` — Exact-ID mutations, structured responses, and typed error coverage.
- `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt` — Deadline/search metadata, results, empty cases, and typed query-error coverage.
- `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — Direct mutation, stable-ID, and visible Todo UI instrumentation patterns.
- `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` — History, detail, contract, copy, and diagnostics UI instrumentation patterns.
- `app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt` — Installed Room invocation-history persistence proof.

No external specifications or ADRs were referenced during discussion.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `scripts/verify-installed-phase1.sh`: Extend its strict environment checks, metadata polling, force-stop execution, structured JSON parsing, and normalized evidence conventions to all six functions and their error/edge matrices.
- Existing JVM App Function tests: Use their generated inventory/service dispatch helpers and typed-response decoders when the VERI matrix exposes focused gaps.
- Existing Android tests: Reuse Room persistence/migration and Compose Todo/Diagnostics coverage rather than creating a duplicate monolithic E2E instrumentation suite.
- Persistent invocation history and Diagnostics UI: Use the production audit trail as the human-visible cross-check for every installed call.

### Established Patterns

- The repository currently contains one `:app` module; the external Agent is deliberately outside this repository.
- Installed proof targets exactly one authorized API 36 emulator and uses platform `cmd app_function` metadata and execution commands.
- All six functions are global, service-backed, and expected to work after `am force-stop` with no activity open.
- Shell verification treats structured returned JSON and typed errors as authoritative machine evidence, while Compose UI and Diagnostics provide separate human-visible evidence.
- Focused repository, service, migration, reactive, and UI tests already exist; Phase 5 should map and fill gaps rather than rebuild the suite.

### Integration Points

- Add a Phase 5 installed verifier under `scripts/`, using `io.github.ole.todo` and the six generated `BaseTodoAppFunctionService` IDs.
- Add the requirement matrix and normalized run report to the Phase 5 planning/verification artifacts selected by the planner.
- Add only missing JVM or Android tests revealed by the VERI-01–03 mapping.
- Reconcile `.planning/PROJECT.md`, `.planning/REQUIREMENTS.md`, and `.planning/ROADMAP.md` before claiming Phase 5 completion so deferred external-Agent UAT remains visible.

</code_context>

<specifics>
## Specific Ideas

- The success path should read as one auditable story: create an identifiable Todo, reschedule it, see it in the pending exclusive-deadline query, complete it, recover it through completed-inclusive search, then delete that exact stable ID.
- Every call starts from a forced-stopped process; each mutation is reopened and inspected before proceeding.
- The final Diagnostics view should expose six newest records whose reverse-chronological display corresponds exactly to the scripted invocation sequence.
- Evidence should be concise and reviewable: normalized assertions and explicit human observations, without raw logs or binary screenshots.

</specifics>

<deferred>
## Deferred Ideas

- End-to-end discovery and invocation through the intended external AI Agent is deferred beyond Phase 5. The milestone must not claim that proof from `adb` execution.

</deferred>

---

*Phase: 5-verify-end-to-end*
*Context gathered: 2026-07-22*
