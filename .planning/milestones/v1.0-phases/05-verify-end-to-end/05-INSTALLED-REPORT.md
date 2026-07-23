# Phase 5 Installed Verification Report

## Final status

**PASS WITH EXECUTION-HISTORY CAVEAT** — the final fresh-install App Function assertion sequence completed without an intra-run retry. An earlier development attempt reached successful edge calls, then stopped while handling the first expected typed failure; the subsequent fresh install reset that state before this evidence run. This is authorized adb provider proof on Android 16/API 36. End-to-end UAT through the intended external AI Agent application remains **deferred**.

## Target and build

| Evidence | Normalized value |
|---|---|
| Run started | `2026-07-22T07:55:38Z` |
| Run completed | `2026-07-22T07:56:37Z` |
| Target serial | `emulator-5554` |
| API | `36` (Android 16 / API 36) |
| Build fingerprint | `Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys` |
| Java gate | `openjdk version "21.0.10" 2026-01-20` |
| APK | `app/build/outputs/apk/debug/app-debug.apk` |
| APK SHA-256 | `91efb65090cc3cb6c627fc852b6ed3ae5a505c9fc0697fa9727a583f43f484cb` |
| Fresh install completed | `2026-07-22T07:56:25Z` |
| Exact metadata indexed | `2026-07-22T07:56:25Z` |
| Unit/Robolectric gate | 52 tests, 0 skipped, 0 failures, 0 errors |
| Connected Android gate | 33 tests, 0 skipped, 0 failures, 0 errors |
| Installed calls | 43; every call was single-attempt after `am force-stop` |

## Exact installed inventory

Canonical contract order is create, complete, delete, change due date, list before, then search. Package-scoped set equality rejected missing, extra, duplicate, or malformed entries.

| # | Function ID | Status |
|---:|---|---|
| 1 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo` | PASS |
| 2 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#completeTodo` | PASS |
| 3 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#deleteTodo` | PASS |
| 4 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#changeTodoDueDate` | PASS |
| 5 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#listTodosBefore` | PASS |
| 6 | `io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos` | PASS |

## Chained stable-ID lifecycle

Synthetic description: `P5 lifecycle stable ID`. The stable ID returned by `createTodo` was `7f8f8088-145f-4ce2-b371-a96a9203ca22` and was asserted unchanged through every later result.

| Step | Input/result assertion | Status |
|---|---|---|
| `createTodo` | Pending Todo due `2030-02-20`; returned opaque stable ID | PASS |
| `changeTodoDueDate` | Same ID, due date `2030-03-01`, still pending | PASS |
| `listTodosBefore` | Exclusive `2030-03-02` result contains the same pending ID | PASS |
| `completeTodo` | Same ID, same due date, `completed=true` | PASS |
| `searchTodos` | Completed-inclusive literal search contains the same completed ID | PASS |
| `deleteTodo` | Returned the same complete pre-delete snapshot; subsequent search is empty | PASS |

## Typed failures and state preservation

Each call asserted its exact documented category and a canonical full Todo snapshot before/after the failure.

| Failure case | Category | Todo state preserved |
|---|---|---|
| Blank create description | `INVALID_ARGUMENT` | PASS |
| Invalid create date | `INVALID_ARGUMENT` | PASS |
| Unknown complete ID | `ELEMENT_NOT_FOUND` | PASS |
| Unknown delete ID | `ELEMENT_NOT_FOUND` | PASS |
| Unknown reschedule ID | `ELEMENT_NOT_FOUND` | PASS |
| Invalid reschedule date | `INVALID_ARGUMENT` | PASS |
| Invalid list date | `INVALID_ARGUMENT` | PASS |
| Blank search query | `INVALID_ARGUMENT` | PASS |

## Contract edges

| Edge | Normalized assertion | Status |
|---|---|---|
| Duplicate descriptions | Distinct IDs `96d394a3-a936-41f1-8411-ea3c93b9889c` and `fc2db6cb-fc18-4d9c-bb28-799111d7f10c` | PASS |
| Exclusive deadline | Todo due exactly `2030-02-01` was absent from `listTodosBefore(2030-02-01)` | PASS |
| Pending-only deadline | Completed fixture was absent from the deadline result | PASS |
| Completed-inclusive search | Completed fixture was returned by literal description search | PASS |
| Empty successes | Empty deadline and empty search returned `count=0` with no Todos | PASS |
| Deterministic ordering | Exact due-date-then-lexical-ID sequence was asserted, including two same-date pairs | PASS |

## Evidence boundary

- The verifier used only fixed synthetic Todo data and retained normalized assertions, not raw command logs, screenshots, recordings, or unrelated device data.
- Metadata polling was bounded setup tolerance. No App Function invocation or assertion was retried within the final evidence run. An earlier development attempt reached edge calls before the verifier itself failed, as disclosed in the final status.
- Every installed call used the single verifier helper, which force-stopped `io.github.ole.todo` immediately before `execute-app-function`; no activity was opened.
- This report proves the installed provider through authorized `adb shell cmd app_function`. The separate external AI Agent application was not used, so external-Agent discovery/execution proof remains deferred beyond v1.
