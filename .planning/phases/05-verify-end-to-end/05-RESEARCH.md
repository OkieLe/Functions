# Phase 5: Verify End to End - Research

**Researched:** 2026-07-22
**Domain:** Android 16 App Functions verification, installed-device automation, and UAT evidence
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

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

### Deferred Ideas (OUT OF SCOPE)

- End-to-end discovery and invocation through the intended external AI Agent is deferred beyond Phase 5. The milestone must not claim that proof from `adb` execution.
</user_constraints>

## Summary

Phase 5 does not need another provider implementation or a monolithic instrumentation test. The repository already contains 52 local/Robolectric tests and 33 connected Android tests across persistence, CRUD, validation, query semantics, generated App Functions dispatch, reactive presentation, Diagnostics, and Contract UI. The research audit found substantive existing coverage for VERI-01 through VERI-03; the planner should first commit a traceability matrix and add tests only if a line-by-line mapping exposes a narrower omission. `[VERIFIED: codebase grep of app/src/test and app/src/androidTest on 2026-07-22]`

The material gap is installed verification. `scripts/verify-installed-phase1.sh` proves one `createTodo` call and supplies reusable device checks, metadata polling, force-stop behavior, Python JSON parsing, stable-ID validation, and normalized output, but it replace-installs and covers neither the complete six-function lifecycle nor the typed-failure/edge matrices. A new Phase 5 verifier should run the full Gradle gate, uninstall before installing the debug APK, inspect the exact installed inventory, invoke every call through one fail-closed helper that force-stops first, and normalize only asserted evidence. `[VERIFIED: scripts/verify-installed-phase1.sh; app/build.gradle.kts; 05-CONTEXT.md]`

The current environment is ready: `emulator-5554` is authorized, boot-complete, API 36, and its `app_function` shell advertises listing and execution; adb 37.0.0, JDK 17.0.19, Gradle wrapper 9.5.0, Python 3.14.6, `awk`, `grep`, `sed`, and `shasum` are available. The one-clean-run itself remains execution work, not research evidence. `[VERIFIED: read-only environment probes on 2026-07-22]`

**Primary recommendation:** Plan three sequential slices: reconcile the external-Agent wording and publish the VERI matrix; implement and run one strict installed verifier; then run a separate six-call visual UAT and commit normalized evidence without claiming external-Agent proof.

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| VERI-01 | Automated repository tests verify stable IDs, persistence, CRUD behavior, date validation, exclusive deadline filtering, pending-only deadline results, completed-inclusive partial search, and deterministic ordering. | Existing domain and Room tests cover every listed behavior; map them explicitly before adding anything. `[VERIFIED: TodoDateTest.kt; TodoPersistenceTest.kt; TodoMutationPersistenceTest.kt; TodoQueryRepositoryTest.kt; TodoSearchTextTest.kt]` |
| VERI-02 | App Function integration tests verify generated metadata, serializable request/response types, successful execution, and typed error mapping. | Existing alpha10 generated-inventory, dispatch, response-decoding, and audit tests cover this boundary. `[VERIFIED: TodoContractMetadataTest.kt; CreateTodoAppFunctionTest.kt; ManageTodoAppFunctionTest.kt; QueryTodoAppFunctionTest.kt; AppFunctionInvocationAuditTest.kt]` |
| VERI-03 | UI tests verify direct Todo operations, reactive Agent-originated updates, visible stable IDs, diagnostics history, and contract reference access. | Existing Compose tests cover the named UI behaviors, with repository reactive tests supporting the presentation seam. `[VERIFIED: TodoScreenTest.kt; TodoWalkingSkeletonTest.kt; TodoManagementScreenTest.kt; DiagnosticsScreenTest.kt; CreateTodoReactiveTest.kt; TodoMutationReactiveTest.kt; TodoQueryReactiveTest.kt]` |
| VERI-04 | An installed API 36 build exposes all six expected functions through `adb shell cmd app_function` metadata inspection. | Extend the existing installed script from substring checks to exact package-scoped set equality for the six generated IDs. `[VERIFIED: scripts/verify-installed-phase1.sh; TodoContractMetadataTest.kt]` |
| VERI-05 | Device or emulator tests verify successful App Function execution and typed failure paths on Android 16/API 36. | The new installed verifier must add the chained success story, eight documented invalid calls, state-preservation assertions, and six contract edges. `[VERIFIED: 05-CONTEXT.md D-05 through D-13]` |
| VERI-06 | Device or emulator tests verify App Functions execute after the app process is stopped and while no activity is open. | Centralize every shell invocation in a helper that executes `am force-stop` immediately before `cmd app_function execute-app-function`. `[VERIFIED: scripts/verify-installed-phase1.sh; current API 36 shell help]` |
| VERI-07 | End-to-end UAT verifies the intended external AI Agent discovers and invokes all six functions and receives the documented results and errors. | This text conflicts with D-01/D-02 and must be rewritten to the authorized-adb boundary; preserve external-Agent UAT explicitly as deferred, not passed. `[VERIFIED: 05-CONTEXT.md D-01 and D-02]` |
| VERI-08 | End-to-end UAT verifies every Agent mutation becomes visible in the Todo UI and every Agent call becomes visible in diagnostics history. | Reword “Agent” to the approved authorized App Functions caller, then use the separate mutation-by-mutation UAT and final six-record Diagnostics check. `[VERIFIED: 05-CONTEXT.md D-08, D-09, D-16, and D-17]` |
</phase_requirements>

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Requirement reconciliation and proof mapping | Planning/documentation | Test suites | The milestone contract must state what is actually proved before evidence can close it. `[VERIFIED: 05-CONTEXT.md D-02 and D-10]` |
| Repository and generated-service verification | JVM/Robolectric test tier | Room/domain tier | Fast focused tests already own data semantics, generated metadata, typed dispatch, and audit behavior. `[VERIFIED: app/src/test]` |
| Installed discovery and execution | Host verification script | Android system service | The host orchestrates an authorized API 36 shell caller; Android owns metadata indexing and service execution. `[CITED: https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing]` |
| Persistent state and diagnostics evidence | App provider/Room | Todo and Diagnostics Compose UI | Production repositories persist outcomes; the UIs provide separate human-visible confirmation. `[VERIFIED: BaseTodoAppFunctionService.kt; InvocationHistoryRepository.kt; TodoScreen.kt; DiagnosticsScreen.kt]` |
| Normalized machine report | Host verification script | Phase artifact | Only already-asserted values should cross from raw command output into committed evidence. `[VERIFIED: 05-CONTEXT.md D-14 and D-15]` |
| Manual visual UAT | Human verifier | Authorized adb caller | Automation and human inspection remain separate, while the latter repeats the fixed lifecycle and records observations. `[VERIFIED: 05-CONTEXT.md D-08, D-09, D-16, and D-17]` |

## Standard Stack

No new external packages are needed or recommended. Use the versions already locked in the repository. `[VERIFIED: gradle/libs.versions.toml; app/build.gradle.kts]`

### Core

| Tool/library | Version | Purpose | Why Standard Here |
|--------------|---------|---------|-------------------|
| Android SDK/runtime | compile 37, target/min 36; installed target API 36 | Build and authoritative installed App Functions boundary | Matches the implemented alpha10 provider and locked Android 16 target. `[VERIFIED: app/build.gradle.kts; device probe]` |
| AndroidX AppFunctions | 1.0.0-alpha10 | Generated provider, serializable transport, typed errors, and local test rule | It is the current repository contract; Phase 5 verifies rather than upgrades it. `[VERIFIED: gradle/libs.versions.toml]` |
| Gradle/AGP/JDK | Gradle 9.5.0, AGP 9.3.0, JDK 17 | Build and execute local/connected suites | These are the repository wrapper/plugin versions and supported build JDK already used by the project. `[VERIFIED: gradle-wrapper.properties; libs.versions.toml; JDK probe]` |
| adb | 37.0.0 against API 36 emulator | Install, inspect metadata, force-stop, invoke, and launch UI | Official Android guidance exposes App Functions testing through `cmd app_function`; the target currently supports it. `[CITED: https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing]` `[VERIFIED: device probe]` |

### Supporting

| Tool/library | Version | Purpose | When to Use |
|--------------|---------|---------|-------------|
| JUnit/Robolectric/AppFunctionTestRule | JUnit 4.13.2, Robolectric 4.16.1, AppFunctions alpha10 | Focused local repository and generated-service checks | Run the existing `:app:testDebugUnitTest` suite before device work. `[VERIFIED: libs.versions.toml; app/build.gradle.kts]` |
| AndroidJUnitRunner/Compose UI/Room testing | Runner 1.7.0, Compose 1.11.4, Room 2.8.4 | Installed persistence, migration, and UI checks | Run the existing `:app:connectedDebugAndroidTest` suite on the API 36 emulator. `[VERIFIED: libs.versions.toml; app/src/androidTest]` |
| Bash + Python standard library | Bash 3.2-compatible syntax; Python 3.14.6 available | Strict orchestration and fail-closed JSON parsing | Reuse the Phase 1 verifier approach without adding `jq` or another dependency. `[VERIFIED: scripts/verify-installed-phase1.sh; environment probe]` |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| One checked-in shell verifier | Loose Markdown command transcript | A transcript cannot enforce device identity, call order, parsing, or zero-failure behavior and is rejected by D-14. `[VERIFIED: 05-CONTEXT.md D-14]` |
| Existing focused suites plus a matrix | New monolithic E2E instrumentation suite | A monolith duplicates 85 existing tests and still cannot replace the installed system boundary. `[VERIFIED: codebase test count; official AppFunctionTestRule guidance]` |
| Python standard-library JSON parsing | Add `jq` or a custom Kotlin harness | Both add an unnecessary dependency or another caller boundary; Python is already established and available. `[VERIFIED: scripts/verify-installed-phase1.sh; environment probe]` |

**Installation:** No dependency installation is required. Build with the repository wrapper and the established JDK 17 path. `[VERIFIED: repository configuration and environment probe]`

## Architecture Patterns

### System Architecture Diagram

```text
one clean full gate
    |
    +--> Gradle local tests ----------------------------+
    |                                                   |
    +--> Gradle connected tests on API 36 --------------+--> fail on any nonzero result
    |                                                   |
    +--> assemble debug --> uninstall --> fresh install-+
                                  |
                                  v
                       poll installed metadata
                                  |
                    exact six-ID set equality?
                         no ------+------ yes
                         |                |
                       FAIL        force-stop per call
                                          |
                 errors/edges first --> machine assertions
                                          |
                               final chained lifecycle
                                          |
                                  normalized report

separate visual UAT after automation
    fresh deterministic state --> adb call --> open UI after each mutation
                              --> final Diagnostics six-record inspection
                              --> explicit pass/fail checklist
```

The broad automated matrix should run before the final visual UAT because its many calls populate Diagnostics. The UAT must start from fresh deterministic state so its six lifecycle calls are the six newest records inspected by the human. `[VERIFIED: 05-CONTEXT.md D-04, D-09, D-11, D-12, and D-17]`

### Recommended Project Structure

```text
scripts/
└── verify-installed-phase5.sh          # one non-interactive full installed verifier

.planning/phases/05-verify-end-to-end/
├── 05-TEST-MATRIX.md                   # VERI-01..08 -> exact proof and command
├── 05-INSTALLED-REPORT.md              # concise normalized result from one clean run
└── 05-UAT.md                           # canonical GSD manual observations, scaffolded pending then completed through verify-work-compatible checkpoints
```

Names are recommendations within the agent's discretion; the planner may choose equivalent names while keeping the roles separate. `[VERIFIED: 05-CONTEXT.md discretion and D-14 through D-17]`

### Pattern 1: One strict invocation choke point

Every installed call must pass through one helper that validates deterministic fixture JSON, force-stops `io.github.ole.todo`, invokes the exact generated ID, captures stdout/stderr and exit status, and sends JSON to a Python assertion routine. Never call `execute-app-function` directly elsewhere in the script. `[VERIFIED: 05-CONTEXT.md D-07; scripts/verify-installed-phase1.sh]`

```bash
# Source: official AppFunction ADB interaction guide; adapted to this repository.
adb -s "$serial" shell am force-stop "$PACKAGE_NAME"
adb -s "$serial" shell \
  "cmd app_function execute-app-function --package $PACKAGE_NAME --function '$function_id' --parameters '$parameters'"
```

Official guidance requires valid JSON and single quotes around the JSON passed through `adb shell`; use only script-owned fixtures and never `eval`. `[CITED: https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing]`

### Pattern 2: Fresh install, then metadata polling

Run connected tests first, then remove the package (tolerating only the documented not-installed state), install the debug APK without `-r`, and poll `list-app-functions` until the package is indexed. Parse package-scoped function IDs and assert exact set equality, not six independent substring matches. `[VERIFIED: 05-CONTEXT.md D-04 and D-13; scripts/verify-installed-phase1.sh]`

### Pattern 3: Errors and edges before the human lifecycle

The installed machine pass should create deterministic fixture groups for duplicate IDs, deadline boundary/completed exclusion, completed-inclusive search, empty results, and ordering. Run all eight invalid calls against a known snapshot and assert the snapshot remains unchanged. Do not leave these calls as human observations. `[VERIFIED: 05-CONTEXT.md D-11 and D-12]`

### Pattern 4: Separate machine and human evidence

The script must never pause. It prints or produces a normalized report only after every assertion passes. The later UAT starts clean, invokes the six-call story one call at a time, opens the UI after create/reschedule/complete/delete, and inspects Diagnostics after delete. `[VERIFIED: 05-CONTEXT.md D-05 through D-09 and D-14 through D-17]`

### Anti-Patterns to Avoid

- **Claiming external-Agent proof:** Authorized adb is the approved surrogate boundary; it is not evidence that the intended Agent discovered or invoked anything. `[VERIFIED: 05-CONTEXT.md D-01 and deferred section]`
- **Replace-installing over prior state:** `adb install -r` alone preserves data and makes counts/history nondeterministic; uninstall or otherwise prove both data clear and fresh install. `[VERIFIED: scripts/verify-installed-phase1.sh versus D-04]`
- **Grepping metadata/results as the main assertion:** Grep can accept extra functions, wrong nesting, or malformed payloads; parse JSON and compare exact typed values. `[VERIFIED: current Phase 1 script limitation; D-13 zero-failure gate]`
- **Running visual UAT after a noisy call matrix without reset:** The six expected lifecycle records will not be newest. Reset before the separate UAT. `[VERIFIED: D-09, D-11, D-12, and D-17]`
- **Retrying failures to manufacture green evidence:** Polling for asynchronous metadata indexing is setup, not a test retry; an invocation/assertion failure ends the one clean run. `[VERIFIED: 05-CONTEXT.md D-13]`
- **Committing raw logs or screenshots:** Retain normalized assertions and explicit observations only. `[VERIFIED: 05-CONTEXT.md D-15 and D-16]`

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Cross-app simulation | A second caller app or raw binder client | Authorized `adb shell cmd app_function` | It is the locked E2E boundary and uses the Android system service directly. `[VERIFIED: D-01]` |
| Local App Functions harness | Custom reflection/metadata loader | Existing generated inventory and AppFunctionTestRule tests | The official rule is designed for local simulated interactions, while system proof remains installed. `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]` |
| JSON parsing | Regex extraction | Python `json` with explicit schema assertions | Structured payloads and nested list wrappers require fail-closed parsing. `[VERIFIED: scripts/verify-installed-phase1.sh]` |
| UI state extraction | `uiautomator dump` as the evidence source | Human Todo/Diagnostics inspection plus existing Compose tests | The user locked explicit visual UAT and does not require screenshot automation. `[VERIFIED: D-08, D-09, D-16]` |
| New test framework | Another runner or E2E library | Existing Gradle/JUnit/Robolectric/Compose/Room suites | Current infrastructure already covers VERI-01–03. `[VERIFIED: app/build.gradle.kts; test audit]` |

**Key insight:** Phase 5 is an evidence-composition phase. The safest plan joins existing focused tests, one authoritative installed-system script, and one separate human-visible story rather than inventing another application layer. `[VERIFIED: codebase audit and 05-CONTEXT.md]`

## Current Coverage Audit

| Requirement area | Existing proof | Gap disposition |
|------------------|----------------|-----------------|
| Stable IDs, duplicates, persistence, CRUD, invalid dates | `TodoPersistenceTest`, `TodoMutationPersistenceTest`, `TodoDateTest` | Covered; matrix only. `[VERIFIED: named test methods]` |
| Exclusive/pending deadline, completed-inclusive literal search, empty results, ordering | `TodoQueryRepositoryTest`, `TodoSearchTextTest`, `QueryTodoAppFunctionTest` | Covered locally; repeat contract edges in installed script per D-12. `[VERIFIED: named test methods]` |
| Six-function generated inventory and semantic metadata | `TodoContractMetadataTest` | Covered locally; exact installed set remains missing. `[VERIFIED: TodoContractMetadataTest.kt]` |
| Serializable requests/results, successful dispatch, typed errors | Create/Manage/Query App Function tests plus `AppFunctionInvocationAuditTest` | Covered locally; installed complete matrix remains missing. `[VERIFIED: named test methods]` |
| Direct Todo UI operations and stable-ID copy | `TodoScreenTest`, `TodoWalkingSkeletonTest`, `TodoManagementScreenTest` | Covered. `[VERIFIED: named test methods]` |
| Reactive external-origin presentation | Create/mutation/query reactive tests and Agent UI feedback tests | Covered at repository/presentation seams; installed UAT supplies final visible proof. `[VERIFIED: CreateTodoReactiveTest.kt; TodoMutationReactiveTest.kt; TodoQueryReactiveTest.kt; TodoManagementScreenTest.kt]` |
| Diagnostics history/detail/copy and shared Contract reference | `InvocationPersistenceTest`, `InvocationPresentationTest`, `DiagnosticsScreenTest`, `AppFunctionInvocationAuditTest` | Covered locally/on-device; final six-call visual history remains UAT. `[VERIFIED: named test methods]` |

The audit found no mandatory new VERI-01–03 test class. The planner should still make the matrix a first task and allow a focused test addition only if execution discovers a real unmapped assertion. `[VERIFIED: line-by-line repository test audit]`

## Common Pitfalls

### Pitfall 1: Inconsistent function ordering

**What goes wrong:** Metadata, success calls, and Diagnostics expectations use different orders. **How to avoid:** Keep the canonical catalog order for inventory evidence, but use the locked lifecycle order for UAT; state both explicitly in the report. **Warning sign:** `deleteTodo` or `completeTodo` appears in the wrong story position. `[VERIFIED: TodoFunctionContract.kt; 05-CONTEXT.md D-06]`

### Pitfall 2: Random IDs make deterministic ordering look flaky

**What goes wrong:** Two same-date Todos are expected in creation order even though contract order is due-date then ID. **How to avoid:** Capture every returned ID and compute expected lexical ID order before comparing query results. `[VERIFIED: TODO-04; QURY-03; QURY-07; repository ordering tests]`

### Pitfall 3: Error checks validate category but not state preservation

**What goes wrong:** Typed errors pass while a partial row or date mutation survives. **How to avoid:** Take a canonical fixture snapshot through valid search/list calls before and after each invalid group and compare complete Todo fields. `[VERIFIED: D-11 and existing App Function error tests]`

### Pitfall 4: Metadata indexing race is mistaken for product failure

**What goes wrong:** Immediately listing after install returns stale or missing metadata. **How to avoid:** Use bounded metadata polling only; once calls begin, do not retry test failures. `[VERIFIED: scripts/verify-installed-phase1.sh; D-13]`

### Pitfall 5: Diagnostics evidence is polluted

**What goes wrong:** Automated edge/error calls push the six UAT calls out of the newest records. **How to avoid:** Reset and freshly install again before the separate visual UAT, then execute exactly the six locked calls. `[VERIFIED: D-04, D-09, D-11, D-12, D-17]`

### Pitfall 6: Shell quoting becomes code execution

**What goes wrong:** A JSON value containing shell metacharacters is interpolated into a remote command. **How to avoid:** Use fixed deterministic fixtures, validate allowed inputs, quote every host variable, single-quote JSON for the device shell, and never use `eval`. `[CITED: https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing]`

## Code Examples

### Exact six-function expectation

```python
# Source: repository TodoFunctionContract and generated inventory.
EXPECTED = {
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo",
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#completeTodo",
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#deleteTodo",
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#changeTodoDueDate",
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#listTodosBefore",
    "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos",
}
assert discovered_for_package == EXPECTED
```

The implementation must adapt traversal to the actual `list-app-functions` JSON shape and fail on missing, extra, duplicate, or malformed IDs. `[VERIFIED: TodoContractMetadataTest.kt; official ADB listing contract]`

### One clean Gradle gate

```bash
# Source: official Android command-line testing guide, specialized to :app/debug.
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  ./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug
```

Official Android guidance maps local tests to `test...UnitTest` and installed tests to `connected...AndroidTest`; this repository already uses those exact variant tasks. `[CITED: https://developer.android.com/studio/test/command-line]` `[VERIFIED: prior phase commands and app configuration]`

### Stable-ID handoff assertion

```python
# Source: scripts/verify-installed-phase1.sh result shape and D-05 lifecycle.
created_id = create_result["todoId"]
assert reschedule_result["todoId"] == created_id
assert list_result["todos"][0]["todoId"] == created_id
assert complete_result["todoId"] == created_id
assert any(todo["todoId"] == created_id for todo in search_result["todos"])
assert delete_result["todoId"] == created_id
```

The real parser must decode the platform's `androidAppfunctionsReturnValue` wrapper before applying these normalized assertions. `[VERIFIED: scripts/verify-installed-phase1.sh; D-05 and D-06]`

## State of the Art

| Older/local-only approach | Current Phase 5 approach | Impact |
|---------------------------|--------------------------|--------|
| Treat `AppFunctionTestRule` as final proof | Use it for fast simulated cross-app coverage, then require installed API 36 shell proof | Matches official guidance to prefer real system-level testing. `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]` |
| Phase 1 single-function grep-and-create script | Exact six-ID parsing plus full success/error/edge matrices | Closes VERI-04–06 and the approved adb form of VERI-07. `[VERIFIED: scripts/verify-installed-phase1.sh; D-05 through D-14]` |
| Intended external Agent as v1 gate | Authorized adb as Phase 5 caller, external-Agent UAT explicitly deferred | Prevents a false milestone claim while retaining the future proof obligation. `[VERIFIED: D-01 and D-02]` |

**Deprecated/outdated for this phase:** alpha09 examples and `getAppFunctionManagerCompat()` snippets do not match the repository's alpha10 API; keep the pinned alpha10 generated service and `getAppFunctionManager()` tests. `[VERIFIED: libs.versions.toml; current repository tests]` `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]`

## Requirement Reconciliation

The planner should make reconciliation an explicit first task, before a plan can claim requirement coverage. Recommended edits are: `[VERIFIED: 05-CONTEXT.md D-01 and D-02]`

1. Rewrite Phase 5's ROADMAP goal, success criterion 4, and plan 05-03 description so authorized adb discovery/execution is the milestone E2E caller boundary.
2. Rewrite VERI-07 to require authorized `adb shell cmd app_function` discovery/invocation of all six functions and documented results/errors on API 36.
3. Clarify VERI-08 as mutations/calls made through that authorized App Functions boundary.
4. Add an explicit deferred item for intended external-AI-Agent UAT; do not mark the former wording complete or imply adb proves Agent behavior.
5. Update PROJECT.md's active milestone wording while preserving the repository boundary that the provider app, not an Agent app, is implemented here.

The exact prose is planning work, but all five artifacts—PROJECT, REQUIREMENTS, ROADMAP, STATE, and the final matrix/report—must tell the same story. `[VERIFIED: canonical references in 05-CONTEXT.md]`

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| — | None. All planning-relevant claims were verified against the repository/current device or cited from official Android documentation. | — | — |

## Open Questions (RESOLVED)

**RESOLVED:** No question requires user input. During verifier implementation, capture the platform typed-error JSON field once from the API 36 boundary, encode that observed shape in the fail-closed parser, and assert only the fixed D-11 categories already established by the alpha10 tests. Any absent, renamed, malformed, or unexpected category field fails the run instead of triggering a fallback parser. `[VERIFIED: D-11; AppFunctionInvocationAuditTest.kt]`

## Environment Availability

| Dependency | Required By | Available | Version/state | Fallback |
|------------|-------------|-----------|---------------|----------|
| API 36 emulator | VERI-04–08 | ✓ | `emulator-5554`, authorized, API 36, boot complete | None required. `[VERIFIED: adb probe 2026-07-22]` |
| App Functions shell service | Installed discovery/execution | ✓ | Help exposes `list-app-functions` and `execute-app-function` | No fallback; fail before build/install evidence if absent. `[VERIFIED: device shell help]` |
| adb | Device orchestration | ✓ | 37.0.0-14910828 | None required. `[VERIFIED: adb version]` |
| JDK 17 | Gradle build | ✓ | 17.0.19 at established Homebrew path | Set `JAVA_HOME` explicitly. `[VERIFIED: JDK probe]` |
| Gradle wrapper | Automated suites/build | ✓ | 9.5.0 distribution configured | None required. `[VERIFIED: gradle-wrapper.properties]` |
| Python 3 | JSON parsing | ✓ | 3.14.6 | Fail preflight if unavailable. `[VERIFIED: environment probe]` |
| POSIX host tools | Strict script/report | ✓ | `awk`, `grep`, `sed`, `shasum` present | Prefer Python for JSON; fail preflight otherwise. `[VERIFIED: environment probe]` |
| Debug APK | Installed verification | ✓ existing, but must be rebuilt | Current SHA-256 `1f3ca9e8...f6987a2f2` | Run `:app:assembleDebug` in the clean gate. `[VERIFIED: artifact probe]` |

**Missing dependencies with no fallback:** None at research time. The verifier must still re-check all dependencies because device state can change. `[VERIFIED: environment audit]`

**Missing dependencies with fallback:** None. `[VERIFIED: environment audit]`

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4 + Robolectric/AppFunctionTestRule + AndroidX Test/Room + Compose UI Test + installed adb verifier `[VERIFIED: app/build.gradle.kts]` |
| Config file | `app/build.gradle.kts`, `gradle/libs.versions.toml`, and generated KSP configuration `[VERIFIED: repository inspection]` |
| Quick run command | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest` `[VERIFIED: established project command]` |
| Full suite command | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` followed by the Phase 5 verifier `[VERIFIED: D-13 and official Android test commands]` |

Official `AppFunctionTestRule` is a local/Robolectric simulation and explicitly recommends real system-level testing where possible; it complements rather than replaces the installed verifier. `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]`

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated command/proof | File Exists? |
|--------|----------|-----------|-------------------------|--------------|
| VERI-01 | Domain/data success, edge, error, persistence, ordering | JVM + Room instrumented | `:app:testDebugUnitTest` and `:app:connectedDebugAndroidTest` | ✅ existing focused files `[VERIFIED: coverage audit]` |
| VERI-02 | Generated metadata/types, dispatch, typed errors | Robolectric/AppFunctions | `:app:testDebugUnitTest --tests 'io.github.ole.todo.appfunctions.*'` | ✅ existing focused files `[VERIFIED: coverage audit]` |
| VERI-03 | Direct UI, reactive updates, IDs, Diagnostics, Contract | Compose + reactive JVM | full local and connected suites | ✅ existing focused files `[VERIFIED: coverage audit]` |
| VERI-04 | Exact installed six-function metadata | Installed shell smoke | `scripts/verify-installed-phase5.sh` | ❌ Phase 5 task `[VERIFIED: current scripts inventory]` |
| VERI-05 | Installed successes, all typed failures, edges | Installed shell E2E | same verifier | ❌ Phase 5 task `[VERIFIED: current scripts inventory]` |
| VERI-06 | Force-stop before each call/no activity | Installed shell E2E | same verifier with centralized force-stop helper | ❌ Phase 5 task `[VERIFIED: current scripts inventory]` |
| VERI-07 | Approved adb discovery/execution boundary | Installed shell + reconciled UAT | verifier plus `05-UAT.md` | ❌ Phase 5 task; requirement text must change `[VERIFIED: D-01 and D-02]` |
| VERI-08 | Todo/Diagnostics visible proof | Manual UAT supported by Compose tests | `$gsd-verify-work 5` using locked checklist | ❌ Phase 5 verification artifact `[VERIFIED: D-08, D-09, D-16]` |

### Sampling Rate

- **Per task commit:** Run the narrow relevant local class or `:app:testDebugUnitTest`; shell-only edits run `bash -n scripts/verify-installed-phase5.sh` plus its non-device parser self-checks if introduced. `[VERIFIED: official local-test filtering guidance and repository conventions]`
- **Per wave merge:** Run `:app:testDebugUnitTest`; run connected tests for test/UI changes. `[VERIFIED: project test infrastructure]`
- **Phase gate:** One unretried full local + connected + build + fresh-install + installed-verifier pass, followed by separate human UAT. `[VERIFIED: D-13 and D-17]`

### Wave 0 Gaps

- [ ] `scripts/verify-installed-phase5.sh` — covers VERI-04–07 under the reconciled adb boundary.
- [ ] `05-TEST-MATRIX.md` — records exact VERI-01–08 proof and prevents broad claims without evidence.
- [ ] `05-INSTALLED-REPORT.md` — captures one clean normalized run.

No new test framework, shared fixture library, or mandatory VERI-01–03 test file is needed. `[VERIFIED: coverage audit and build configuration]`

## Security Domain

Security enforcement is enabled at ASVS level 1. This phase adds a host verifier and evidence artifacts, not a new production trust boundary. `[VERIFIED: .planning/config.json]`

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|------------------|
| V2 Authentication | No | The app has no accounts/authentication; Phase 5 uses the platform-authorized shell caller. `[VERIFIED: AGENTS.md constraints and D-01]` |
| V3 Session Management | No | No user or network session exists. `[VERIFIED: project scope]` |
| V4 Access Control | Yes | Keep the sole exported App Function service protected by `android.permission.BIND_APP_FUNCTION_SERVICE`; verify the installed boundary only through authorized adb. `[VERIFIED: TodoContractMetadataTest.kt; D-01]` |
| V5 Validation | Yes | Assert strict dates, nonblank text, opaque IDs, typed error categories, and no mutation on invalid calls. `[VERIFIED: D-11; domain/App Function tests]` |
| V6 Cryptography | No | No secrets, credentials, or cryptographic protocol are introduced. `[VERIFIED: phase boundary and repository inspection]` |
| V7 Error Handling and Logging | Yes | Diagnostics persist structured categories/details; committed evidence excludes raw logs and personal data. `[VERIFIED: DIAG requirements; D-15]` |

### Known Threat Patterns for the Verifier

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Shell/JSON injection through parameters | Tampering | Fixed test fixtures, strict quoting, no `eval`, Python JSON encoding/parsing. `[CITED: official ADB JSON escaping guidance]` |
| Executing against the wrong device or API | Spoofing | Require exactly one authorized device, exact API 36, boot complete, and recorded fingerprint. `[VERIFIED: established Phase 1 verifier pattern and D-03]` |
| Extra/missing installed functions accepted by substring checks | Tampering | Parse package-scoped metadata and assert exact six-ID equality. `[VERIFIED: VERI-04 and current script limitation]` |
| Sensitive or volatile raw output committed | Information disclosure | Use synthetic fixtures and commit only normalized assertions; no raw logs/screenshots. `[VERIFIED: D-15 and D-16]` |
| Retried failure hidden in final report | Repudiation | Exit on first failure and record a single clean run; limit retries to metadata indexing setup. `[VERIFIED: D-13]` |

## Project Constraints (from AGENTS.md)

- Keep Android 16+ as the platform floor and use the standard App Functions API. `[VERIFIED: AGENTS.md]`
- Preserve local Room-backed Todo and invocation-history persistence across closure/restart. `[VERIFIED: AGENTS.md]`
- Use opaque stable IDs for mutations and calendar-only ISO dates at the boundary. `[VERIFIED: AGENTS.md]`
- Keep the external Agent outside this repository; Phase 5 verifies the provider app only. `[VERIFIED: AGENTS.md and D-01]`
- Retain compile SDK 37, target/min 36, AGP 9.3.0, Gradle 9.5.0, JDK 17, AppFunctions alpha10, Compose/Material, and Room 2.8.4; do not introduce a stack upgrade in a verification phase. `[VERIFIED: AGENTS.md and repository version catalog]`
- Continue service-backed global suspend functions, supported serializable primitives/strings/lists, explicit boundary mapping, and off-main-thread storage. `[VERIFIED: AGENTS.md]`
- Do not copy alpha09 APIs, use in-memory storage, register activity-scoped functions, expose Java date/time transport objects, or perform storage work on the main thread. `[VERIFIED: AGENTS.md]`
- Use `adb shell cmd app_function` for installed metadata/execution verification and an API 36 emulator for acceptance. `[VERIFIED: AGENTS.md]`
- Make implementation changes through `$gsd-execute-phase`; this research artifact is part of the active `$gsd-plan-phase` workflow. `[VERIFIED: AGENTS.md workflow enforcement]`
- No project-defined skill directories were present during research. `[VERIFIED: filesystem discovery on 2026-07-22]`

## Sources

### Primary repository/device evidence (HIGH confidence)

- `05-CONTEXT.md`, `REQUIREMENTS.md`, `ROADMAP.md`, `STATE.md`, and `AGENTS.md` — locked scope, requirement conflict, pass criteria, and project constraints.
- `scripts/verify-installed-phase1.sh` — reusable installed verification pattern and current limitations.
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, and `gradle-wrapper.properties` — exact build/test stack.
- `app/src/test` and `app/src/androidTest` — 52 local and 33 connected test annotations and the complete VERI-01–03 coverage audit.
- Connected `emulator-5554` probes — API 36, boot complete, supported App Functions shell, adb/JDK/Python/tool availability.

### Official Android documentation (MEDIUM confidence, current)

- https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing — App Functions shell listing/execution, JSON quoting, service availability, and metadata-first invocation.
- https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule — alpha10 local simulated cross-app test rule and system-test preference.
- https://developer.android.com/studio/test/command-line — Gradle local/connected task mapping and test filtering.
- https://developer.android.com/reference/androidx/appfunctions/AppFunction — typed App Function errors and provider behavior.

### Tertiary (LOW confidence)

- None.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — read directly from the repository and installed toolchain.
- Architecture: HIGH — constrained by locked decisions and an existing proven script/test suite.
- Coverage gaps: HIGH — every existing test class and method was enumerated and mapped.
- Current App Functions shell/testing guidance: MEDIUM — verified against current official Android documentation and the live API 36 shell, but App Functions remains alpha/preview.
- Pitfalls: HIGH — derived from locked pass criteria, current script limitations, and repository behavior.

**Research date:** 2026-07-22
**Valid until:** 2026-07-29 for App Functions shell/API details; repository-specific findings remain valid until relevant code or planning artifacts change.
