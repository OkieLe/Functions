---
status: complete
phase: 05-verify-end-to-end
source: [05-INSTALLED-REPORT.md, 05-TEST-MATRIX.md]
started: 2026-07-22
updated: 2026-07-22
caller_boundary: authorized adb on Android 16/API 36
external_agent_uat: deferred
stable_id: 1b60e2c0-f531-4e1b-bffa-921dc99ebcb2
---

## Current Test

Complete — all five human-visible checkpoints passed.

## Evidence Boundary

- This checklist is the completed human-visible half of VERI-07/VERI-08. It does not replace or alter the installed machine report, whose status remains **PASS WITH EXECUTION-HISTORY CAVEAT**.
- The executor performs every build, install, metadata, `adb`, App Function, activity-open, and activity-close action. The human only judges the requested visible Todo or Diagnostics state and replies `pass` or describes the mismatch.
- The caller is authorized `adb shell cmd app_function` on Android 16/API 36. Discovery or invocation through the intended external AI Agent application remains explicitly deferred and is not certified by this UAT.
- Use only the synthetic values below. Record text observations only; screenshots, screen recordings, raw device logs, and unrelated device data are not required.
- Every observation begins `pending`. A failure remains an open gap and stops the run; a retry must not be relabeled as the same clean run.

## Locked Executor Runbook

### Fresh setup and exact inventory preflight

Plan 05-04's executor performs this setup before presenting Test 1:

1. Confirm exactly one authorized target, API level `36`, completed boot, and support for both `list-app-functions` and `execute-app-function`.
2. Build the debug APK if needed, uninstall `io.github.ole.todo`, prove `adb shell pm path io.github.ole.todo` reports no installed package, and freshly install `app/build/outputs/apk/debug/app-debug.apk`.
3. Poll package-scoped metadata only until it contains exactly these six unique function IDs, with no missing, extra, duplicate, or malformed entry:
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo`
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#completeTodo`
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#deleteTodo`
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#changeTodoDueDate`
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#listTodosBefore`
   - `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos`
4. Do not open the Todo activity during setup. Metadata polling is allowed, but no App Function may be invoked before Call 1.

Use the package, component, and fixture values exactly as follows:

```text
PACKAGE=io.github.ole.todo
ACTIVITY=io.github.ole.todo/.ui.MainActivity
DESCRIPTION=P5 lifecycle stable ID
CREATE_DUE_DATE=2030-02-20
UPDATED_DUE_DATE=2030-03-01
LIST_BOUNDARY=2030-03-02
SEARCH_QUERY=lifecycle stable
```

For each of the six calls below, the executor must first run `adb -s "$SERIAL" shell am force-stop io.github.ole.todo`, confirm no activity is open, and then issue exactly one `cmd app_function execute-app-function` call. The JSON result is parsed with the same standard-library shape rules as `scripts/verify-installed-phase5.sh`. Call 1's `androidAppfunctionsReturnValue[0].todoId[0]` becomes `STABLE_ID`; Calls 2 through 6 must interpolate that exact returned value and must not recover identity by description.

### Exact six-call lifecycle

1. **Call 1 — `createTodo`:** With the package force-stopped and no activity open, invoke parameters `{"description":"P5 lifecycle stable ID","dueDate":"2030-02-20"}`. Require a structured pending Todo with the exact description/date and one opaque UUID `STABLE_ID`. Immediately open the Todo activity and present Test 1. After the human result, close the activity before continuing.
2. **Call 2 — `changeTodoDueDate`:** With the package force-stopped and no activity open, invoke parameters `{"todoId":"STABLE_ID","dueDate":"2030-03-01"}`. Require the same ID, exact description, new date, and `completed=false`. Immediately open the Todo activity and present Test 2. After the human result, close the activity before continuing.
3. **Call 3 — `listTodosBefore`:** With the package force-stopped and no activity open, invoke parameters `{"date":"2030-03-02"}`. Require a successful result containing the same pending `STABLE_ID` with due date `2030-03-01`. Do not open the activity and do not ask for a human result; proceed only after the structured assertion passes.
4. **Call 4 — `completeTodo`:** With the package force-stopped and no activity open, invoke parameters `{"todoId":"STABLE_ID"}`. Require the same ID, exact description/date, and `completed=true`. Immediately open the Todo activity and present Test 3. After the human result, close the activity before continuing.
5. **Call 5 — `searchTodos`:** With the package force-stopped and no activity open, invoke parameters `{"query":"lifecycle stable"}`. Require a successful completed-inclusive result containing the same completed `STABLE_ID`. Do not open the activity and do not ask for a human result; proceed only after the structured assertion passes.
6. **Call 6 — `deleteTodo`:** With the package force-stopped and no activity open, invoke parameters `{"todoId":"STABLE_ID"}`. Require the same complete pre-delete snapshot. Immediately open the Todo activity and present Test 4. After the human result, keep the lifecycle complete and navigate to Diagnostics for Test 5 without invoking any additional App Function.

No App Function call may be retried. Opening or closing the activity is not an App Function invocation. If an invocation, structured assertion, or human observation fails, stop and preserve the failure as a gap.

## Tests

### 1. Created Todo is visibly pending with the returned stable ID

expected: After Call 1, the Todo UI shows exactly one lifecycle Todo named `P5 lifecycle stable ID`, due `2030-02-20`, in a pending section. Opening its ID detail shows the full opaque value recorded as `STABLE_ID`, exactly equal to the ID returned by `createTodo`.
result: pass
observed: Human PASS — exactly one pending `P5 lifecycle stable ID` Todo was visible with due date `2030-02-20`; its full ID was `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2`, matching the ID returned by `createTodo`.

### 2. Reschedule visibly changes only the same stable-ID Todo

expected: After Call 2, the Todo UI shows `P5 lifecycle stable ID` still pending, now due `2030-03-01`; its full ID is still exactly `STABLE_ID`. No second lifecycle Todo exists and no unrelated Todo was changed.
result: pass
observed: Human PASS — exactly one pending `P5 lifecycle stable ID` Todo remained visible with due date `2030-03-01`; its full ID remained `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2`, with no duplicate or unrelated change visible.

### 3. Completion visibly moves the same stable-ID Todo to Completed

expected: After Calls 3 and 4, the pending lifecycle card is absent and the Completed section contains `P5 lifecycle stable ID`, due `2030-03-01`, with completed state visible. Its full ID remains exactly `STABLE_ID`.
result: pass
observed: Human PASS — `P5 lifecycle stable ID` was absent from pending and visible in Completed with due date `2030-03-01` and completed state; its full ID remained `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2`.

### 4. Deletion visibly removes the same stable-ID Todo

expected: After Calls 5 and 6, no Todo card with description `P5 lifecycle stable ID` or full ID `STABLE_ID` appears in pending or Completed. No unrelated Todo is present because this UAT began from a fresh install.
result: pass
observed: Human PASS — `P5 lifecycle stable ID` and full ID `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2` were absent from both Pending and Completed, with no unrelated Todo visible.

### 5. Diagnostics visibly contains the exact six-call stable-ID history

expected: Diagnostics > History shows exactly six newest records from this fresh UAT, newest first in this reverse lifecycle order: `deleteTodo`, `searchTodos`, `completeTodo`, `listTodosBefore`, `changeTodoDueDate`, `createTodo`. Each record is successful and has a visible timestamp. Expanded details show the exact inputs above and complete structured outcomes: create returns pending `STABLE_ID`; reschedule returns the same pending ID/date; list contains that ID; complete returns the same completed ID; search contains that completed ID; delete returns its complete pre-delete snapshot. No typed-failure, setup, or direct-UI operation appears among the six records.
result: pass
observed: Human PASS — Diagnostics showed exactly six newest successful records in reverse lifecycle order: `deleteTodo`, `searchTodos`, `completeTodo`, `listTodosBefore`, `changeTodoDueDate`, `createTodo`. Every record had a visible timestamp; expanded exact inputs and structured results preserved stable ID `1b60e2c0-f531-4e1b-bffa-921dc99ebcb2`, due dates `2030-02-20` then `2030-03-01`, and pending/completed continuity. No failure, setup, or direct-UI record appeared.

## Summary

total: 5
passed: 5
issues: 0
pending: 0
skipped: 0
blocked: 0

## Gaps

- End-to-end discovery and invocation through the intended external AI Agent application remains deferred beyond v1.
