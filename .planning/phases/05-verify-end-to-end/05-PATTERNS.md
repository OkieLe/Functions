# Phase 5: Verify End to End - Pattern Map

**Mapped:** 2026-07-22
**Files analyzed:** 10 target files/file groups
**Analogs found:** 10 / 10
**Dispatch note:** Produced via the generic-agent workaround for `gsd-pattern-mapper`; typed-agent guarantees were unavailable in this runtime.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `scripts/verify-installed-phase5.sh` | utility / test harness | batch + request-response | `scripts/verify-installed-phase1.sh` | exact role/data-flow match |
| `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` | test traceability artifact | transform | `.planning/phases/04-discover-and-diagnose/04-VERIFICATION.md` requirements table | role-match |
| `.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` | verification report | file-I/O + transform | `scripts/verify-installed-phase1.sh` evidence block and Phase 4 verification report | strong composite match |
| `.planning/REQUIREMENTS.md` | config / requirements catalog | transform | existing VERI requirement and traceability rows | exact in-file pattern |
| `.planning/ROADMAP.md` | config / roadmap | transform | existing Phase 5 goal, criteria, and plan list | exact in-file pattern |
| `.planning/PROJECT.md` | config / product contract | transform | existing overview/current-state/deferred wording | exact in-file pattern |
| `.planning/STATE.md` | config / workflow state | event-driven | existing decisions and blockers sections | exact in-file pattern |
| `.planning/phases/05-verify-end-to-end/05-UAT.md` (scaffolded by Plan 05-03, completed through the Plan 05-04 / verify-work-compatible checkpoint) | test / manual checklist | event-driven | `.planning/phases/04-discover-and-diagnose/04-UAT.md` | exact role/data-flow match |
| Optional focused JVM App Function test(s), only if the matrix finds a gap | test | request-response + CRUD | `TodoContractMetadataTest.kt`, `AppFunctionInvocationAuditTest.kt` | exact test-tier match |
| Optional focused Android UI test(s), only if the matrix finds a gap | test | event-driven | `TodoManagementScreenTest.kt`, `DiagnosticsScreenTest.kt` | exact test-tier match |

The research audit found no mandatory new VERI-01–03 test class. Treat both optional test rows as conditional: map current coverage first, then add only a genuinely unmapped assertion.

## Pattern Assignments

### `scripts/verify-installed-phase5.sh` (utility/test harness, batch + request-response)

**Primary analog:** `scripts/verify-installed-phase1.sh`

**Strict shell and fixed-contract constants** (lines 1–9):

```bash
#!/usr/bin/env bash

set -Eeuo pipefail

readonly PACKAGE_NAME="io.github.ole.todo"
readonly FUNCTION_ID="io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo"
readonly EXPECTED_API="36"
readonly DEFAULT_APK="app/build/outputs/apk/debug/app-debug.apk"
readonly DUE_DATE="2030-01-02"
```

Copy the strict mode and immutable configuration style. Replace the single `FUNCTION_ID` with the exact six generated IDs and keep all fixtures script-owned and deterministic.

**Fail-fast preflight and exact target selection** (lines 11–47):

```bash
fail() {
    printf 'ERROR: %s\n' "$*" >&2
    exit 1
}

require_command() {
    command -v "$1" >/dev/null 2>&1 || fail "Required command not found: $1"
}

devices="$(adb devices | awk 'NR > 1 && NF >= 2 { print $1 " " $2 }')"
device_count="$(printf '%s\n' "$devices" | awk 'NF { count++ } END { print count + 0 }')"
[[ "$device_count" == "1" ]] || fail "Expected exactly one connected target, found $device_count"

read -r serial device_state <<<"$devices"
[[ "$device_state" == "device" ]] || fail "Target $serial is not authorized and ready (state: $device_state)"

api_level="$(adb -s "$serial" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$api_level" == "$EXPECTED_API" ]] || fail "Target $serial is API $api_level; API $EXPECTED_API is required"
```

Retain the one-device, authorization, API 36, boot-complete, fingerprint, APK-exists, and required-command checks. Phase 5 must add a clean uninstall/data reset followed by a fresh install rather than copying line 56's replace-install behavior.

**Capability probing and bounded metadata polling** (lines 49–71):

```bash
app_function_help="$(adb -s "$serial" shell cmd app_function help 2>&1 || true)"
grep -Fq 'list-app-functions' <<<"$app_function_help" || fail "App Functions shell does not support metadata listing"
grep -Fq 'execute-app-function' <<<"$app_function_help" || fail "App Functions shell does not support execution"

for attempt in 1 2 3 4 5 6 7 8 9 10; do
    metadata_json="$(adb -s "$serial" shell cmd app_function list-app-functions)" || fail "App Function metadata listing failed"
    # bounded indexing check
done
```

Keep polling limited to post-install metadata indexing. Replace substring acceptance with Python JSON traversal and exact package-scoped set equality; no invocation may be retried.

**Closed-activity invocation choke point** (lines 77–82):

```bash
adb -s "$serial" shell am force-stop "$PACKAGE_NAME" >/dev/null || fail "Could not close Todo - AI before invocation"

remote_command="cmd app_function execute-app-function --package $PACKAGE_NAME --function '$FUNCTION_ID' --parameters '$parameters'"
result_json="$(adb -s "$serial" shell "$remote_command")" || fail "Installed createTodo invocation failed"
```

Move this into one helper used by every success, failure, and edge call. The helper must force-stop immediately before execution, use only fixed/validated JSON, quote all variables, and never use `eval`.

**Structured fail-closed parsing** (lines 84–104):

```python
try:
    payload = json.load(sys.stdin)
    result = payload["androidAppfunctionsReturnValue"][0]
    todo_id = result["todoId"][0]
    description = result["description"][0]
    due_date = result["dueDate"][0]
    completed = result["completed"][0]
except (KeyError, IndexError, TypeError, ValueError, json.JSONDecodeError) as error:
    raise SystemExit(f"Unrecognized structured result: {error}")
```

Extend this schema-aware parser for query wrappers and installed typed errors. Assertions must verify exact values, stable-ID continuity, exact error category, result ordering, and before/after state preservation.

**Normalized evidence output** (lines 111–132):

```bash
printf '%s\n' \
    'INSTALLED PHASE 1 EVIDENCE' \
    "Target serial: $serial" \
    "API level: $api_level" \
    "Target fingerprint: $fingerprint" \
    "APK SHA-256: $(shasum -a 256 "$APK_PATH" | awk '{ print $1 }')" \
    "Returned stable ID: $returned_id"
```

Use the same concise key/value style in Phase 5, but emit only normalized values after all assertions pass. Do not preserve raw metadata, command output, volatile logs, screenshots, or retries.

---

### `.planning/phases/05-verify-end-to-end/05-TEST-MATRIX.md` (test traceability, transform)

**Primary analog:** `.planning/phases/04-discover-and-diagnose/04-VERIFICATION.md`

**Requirement-to-evidence table** (lines 134–151):

```markdown
| Requirement | Source Plan | Status | Evidence |
|---|---|---|---|
| DISC-01 | 04-01 | NEEDS HUMAN | Generated six-entry inventory verified; installed authorized discovery remains. |
| DIAG-01 | 04-02, 04-03 | SATISFIED | Six-function success audit plus persistent exact aggregate evidence. |
```

Create one row for every VERI-01–08 requirement. Each row should name the exact behavior, existing/new proof file, precise command or UAT checkpoint, disposition, and whether proof is automated or manual. Distinguish `covered`, `installed verifier`, `manual UAT`, and `deferred`; never map authorized adb evidence to intended-Agent proof.

**Artifact and link accountability** (lines 78–111):

```markdown
| Artifact | Expected | Status | Details |
|---|---|---|---|
| `TodoContractMetadataTest.kt` | Generated inventory/XML/manifest parity | ✓ VERIFIED | Substantive assertions ... |

| From | To | Via | Status | Details |
|---|---|---|---|---|
| Metadata test | Generated inventory and packaged XML | Exact inventory/prose assertions | ✓ WIRED | Named parity test passed. |
```

Use exact test class/method names and commands, not broad statements such as “covered by tests.” If a gap is found, add a focused test before marking the matrix row covered.

---

### `.planning/phases/05-verify-end-to-end/05-INSTALLED-REPORT.md` (verification report, file-I/O + transform)

**Composite analogs:** `scripts/verify-installed-phase1.sh` lines 111–132 and `.planning/phases/04-discover-and-diagnose/04-VERIFICATION.md` lines 45–76, 121–151.

**Report shape to copy:** lead with target/build identity and final status; then provide small tables for exact inventory, lifecycle calls, typed failures, contract edges, stable-ID handoff, and assertions. The Phase 4 report's evidence-oriented row form is the model:

```markdown
| Step | Expected | Evidence | Status |
|---|---|---|---|
| Inspect calls | Newest-first success/failure rows expose exact inputs ... | ... | ✓ |
```

The report must clearly separate:

- canonical inventory order: `createTodo`, `completeTodo`, `deleteTodo`, `changeTodoDueDate`, `listTodosBefore`, `searchTodos`;
- lifecycle order: `createTodo` → `changeTodoDueDate` → `listTodosBefore` → `completeTodo` → `searchTodos` → `deleteTodo`;
- metadata-index polling (allowed setup) from invocation retries (forbidden);
- installed adb proof from the explicitly deferred intended external-Agent proof.

---

### Planning contract updates (`PROJECT.md`, `REQUIREMENTS.md`, `ROADMAP.md`, `STATE.md`)

**Primary analog:** each file's existing section and table structure; make narrow in-place edits.

Relevant current anchors:

- `.planning/PROJECT.md:5-11` describes the product/core value and currently says Phase 5 completes “installed and external-Agent” verification.
- `.planning/REQUIREMENTS.md:68-75` contains VERI-01–08; lines 74–75 currently require the intended Agent.
- `.planning/REQUIREMENTS.md:152-159` contains the Phase 5 traceability rows.
- `.planning/ROADMAP.md:162-182` contains the Phase 5 goal, success criteria, and three planned slices; criterion 4 and plan 05-03 currently name the intended Agent.
- `.planning/STATE.md:138-139` contains the Phase 5 preview pin and external-Agent environment blocker.

Preserve each document's existing list/table grammar. Reconcile all four together: authorized `adb shell cmd app_function` is the milestone caller boundary, intended external-Agent UAT is deferred, and no artifact may imply that adb proves Agent behavior. Preserve the provider-only repository boundary and product core value as future intent.

---

### Optional focused JVM App Function tests (test, request-response + CRUD)

**Analogs:** `TodoContractMetadataTest.kt` and `AppFunctionInvocationAuditTest.kt`.

**Exact inventory and semantic parity** (`TodoContractMetadataTest.kt`, lines 25–81):

```kotlin
assertEquals(EXPECTED_FUNCTIONS, contracts.map(FunctionContract::name))
assertEquals(
    contracts.map { PREFIX + it.name },
    inventory.functionIdToMetadataMap.keys.toList(),
)
assertEquals(6, contracts.map(FunctionContract::name).distinct().size)
```

Use the generated inventory, shared `TodoFunctionContract`, API 36 Robolectric configuration, and exact collections. Do not recreate contract strings in Phase 5 tests.

**Typed-failure table and exact persisted audit** (`AppFunctionInvocationAuditTest.kt`, lines 117–149):

```kotlin
val invalidCalls = listOf(
    FailureCall(CREATE_ID, listOf("description" to " \t ", "dueDate" to "2026-08-11"), InvocationErrorCategory.INVALID_ARGUMENT),
    FailureCall(COMPLETE_ID, listOf("todoId" to "missing-complete"), InvocationErrorCategory.ELEMENT_NOT_FOUND),
    // ...all documented invalid calls
)
invalidCalls.forEachIndexed { index, call ->
    val response = execute(call.functionId, *call.inputs.toTypedArray())
    val error = (response as ExecuteAppFunctionResponse.Error).error
    // assert typed exception and persisted category/message
}
```

**Generated-service dispatch helper** (`AppFunctionInvocationAuditTest.kt`, lines 169–196):

```kotlin
val metadata = inventory.functionIdToMetadataMap.getValue(functionId)
val builder = AppFunctionData.Builder(metadata.parameters, inventory.componentsMetadata)
values.forEach { (name, value) -> builder.setString(name, value) }
serviceController.get().onExecuteFunction(
    ExecuteAppFunctionRequest(application.packageName, functionId, builder.build()),
    CancellationSignal(),
) { response = it }
```

Copy this only if a focused local generated-service gap is found. Keep setup isolation (`clearAllTables`), API 36, structured decoding, and exact typed exceptions.

---

### Optional focused Android UI tests and `05-UAT.md` (test, event-driven)

**Automated UI analogs:** `TodoManagementScreenTest.kt`, `DiagnosticsScreenTest.kt`.

`TodoManagementScreenTest.kt:242-254` demonstrates stable-ID visibility and clipboard verification with semantic tags and bounded `waitUntil`. Lines 257–283 demonstrate external-origin repository mutation followed by reactive UI assertion. Use those patterns only for a newly discovered UI coverage gap.

`DiagnosticsScreenTest.kt:68-125` demonstrates deterministic invocation fixtures, newest-first ordering, distinct success/failure labels, complete detail inspection, typed error category/message, and independent stable-ID copy assertions:

```kotlin
assertVerticalOrder("changeTodoDueDate", "listTodosBefore")
composeRule.onNodeWithText("Failed").assertIsDisplayed()
composeRule.onNodeWithText("Success").assertIsDisplayed()
composeRule.onNodeWithTag("invocation_older-success").performClick()
composeRule.onNodeWithTag("invocation_detail_sheet").assertIsDisplayed()
```

**Manual artifact analog:** `.planning/phases/04-discover-and-diagnose/04-UAT.md`, lines 1–34.

```markdown
---
status: complete
phase: 04-discover-and-diagnose
source: [04-VERIFICATION.md]
started: ...
updated: ...
---

## Current Test

[testing complete]

## Tests

### 1. Installed discovery and closed-activity execution

expected: ...
result: pass
```

Use canonical `05-UAT.md`: Plan 05-03 scaffolds its pending tests in the established GSD format, and the blocking Plan 05-04 checkpoint progresses it compatibly with `$gsd-verify-work 5`. The non-interactive verifier must never prompt the human or write pass observations. The checklist separately covers create, reschedule, complete, delete, and the final ordered six-record Diagnostics inspection.

## Shared Patterns

### Contract authority and ordering

**Source:** `TodoContractMetadataTest.kt:25-34,154-168` and `AppFunctionInvocationAuditTest.kt:223-230`.

Use the generated service prefix and the existing six names. Inventory evidence uses catalog order; the user-visible lifecycle uses the locked Phase 5 order. Stable IDs returned by create must be captured and reused, never inferred from description.

### Validation and typed errors

**Source:** `AppFunctionInvocationAuditTest.kt:117-149`.

Use an explicit table for the eight invalid calls. Check both platform error type/category and state preservation. A matching category without a before/after Todo snapshot is insufficient installed proof.

### Deterministic query assertions

**Source:** `AppFunctionInvocationAuditTest.kt:102-112`.

Assert exact inputs, count, full Todo results, and ordering. For same-date random UUIDs, derive expected lexical ID order from the IDs actually returned rather than creation order.

### Environment and security guardrails

**Source:** `scripts/verify-installed-phase1.sh:24-53,77-104`.

Require exactly one authorized, booted API 36 target and supported App Functions shell commands. Use fixed synthetic fixtures, strict quoting, Python's standard JSON parser, and no `eval`. The generated provider remains protected by `android.permission.BIND_APP_FUNCTION_SERVICE`; the script uses the already-authorized platform shell boundary.

### Evidence separation

**Source:** `.planning/phases/04-discover-and-diagnose/04-VERIFICATION.md:162-182` and `04-UAT.md:9-34`.

Machine evidence belongs in the installed report after a zero-failure run. Human observations belong in UAT. Reset/fresh-install again before the UAT lifecycle so its six calls are the newest Diagnostics records; never reuse the noisy automated edge/error state.

## No Analog Found

None. Every expected Phase 5 artifact has a strong repository-local analog. The installed verifier is an extension rather than a novel subsystem, and no new framework or production source file is warranted.

## Metadata

**Analog search scope:** `scripts/`, `app/src/test`, `app/src/androidTest`, `.planning/phases/04-discover-and-diagnose`, and the root `.planning` product/requirements/roadmap/state files.

**Primary analog files inspected:** 7 (`verify-installed-phase1.sh`, two JVM App Function tests, two Android UI tests, Phase 4 verification, Phase 4 UAT).

**Pattern extraction date:** 2026-07-22
