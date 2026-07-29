---
phase: 11-independent-todo-verification
plan: "02"
subsystem: installed-verification
tags: [checkpoint, installed, correlation]
dependency_graph:
  requires: [11-01]
  provides: [blocked-installed-evidence]
  affects: [11-03]
key_files:
  created: []
  modified: []
metrics:
  completed_date: 2026-07-27
status: complete
---

# Phase 11 Plan 2: Successful Mutation and Query Correlation Summary

Installed verification stopped before mutation because the catalog did not contain Functions Todo. The Explorer catalog showed only `io.github.ole.funcexplorer.smokeprovider` and its single smoke function; no Todo provider package or six-function inventory was visible.

## Observed Evidence

- Explorer launched successfully on `emulator-5554`.
- Catalog labels: `Function catalog`, `io.github.ole.funcexplorer.smokeprovider`, `Collapse 1 functions`, and `...#proveCrossPackageExecution`.
- No `createTodo`, `completeTodo`, `deleteTodo`, `changeTodoDueDate`, `listTodosBefore`, or `searchTodos` entry was present.
- No form was opened, no Review/Confirm flow was reached, no invocation was dispatched, and no provider state was mutated.

## Blocker

Functions Todo is not installed or discoverable on the approved emulator image. A fresh provider-inclusive platform deployment is required before retrying Plan 11-02. No raw payload or history evidence is claimed.

## Approved Retry Evidence

After the approved Todo APK installation, Explorer readiness refreshed and the catalog displayed the `Todo - AI` application. A filtered catalog view exposed `createTodo` and metadata text referencing the complete six-function contract. However, bounded UI hierarchy/scroll commands became unstable before the create row could be opened. No form, Review/Confirm, mutation, query, history inspection, or provider state mutation occurred. No stable ID or installed outcome evidence is claimed.

## Local Result Projection Fix

Added bounded list nodes to transient invocation results, including nested object paths such as `result[0].todoId`, and rendered list contents in the outcome screen. Sanitized history stores only list shape/count plus bounded child summaries; raw values remain excluded.

Verification: focused normalizer/outcome tests passed; full `./gradlew :explorer:testDebugUnitTest :explorer:assembleDebug --no-daemon` passed (125 tests; debug assembly successful). No device actions were performed for this fix.

## Platform Response Decoding Fix

The gateway now decodes `ExecuteAppFunctionResponse.Success.returnValue` into a bounded transient tree (nested objects, lists, strings, booleans, and numbers) instead of replacing every response with a generic success marker. A returned `todoId` is therefore visible transiently while `HistorySanitizer` persists only list shape/count and bounded summaries.

Verification: full `./gradlew :explorer:testDebugUnitTest :explorer:assembleDebug --no-daemon` passed (126 tests; debug assembly successful). No device actions were performed for this fix.

## Approved Query Attempt

Explorer launched and refreshed; the Todo catalog was reached. A filtered `searchTodos` field was visible, but bounded UI navigation returned to a function-detail surface instead of opening the query form. No query dispatch occurred, no history/query outcome was created, and no provider state changed. Therefore no stable ID correlation is claimed.

## Result-Decoder Query Attempt

After the decoder deployment, bounded navigation did not reach the Explorer catalog; hierarchy text showed the launcher app drawer (`Search apps`, Calendar, Camera, Todo - AI) rather than a function form. No query dispatch, history outcome, stable-ID observation, or provider mutation occurred. No correlation is claimed.

## Depth-Bound Regression Fix

Raised the transient decoder/normalizer depth budget to safely unwrap the App Functions response envelope (`returnValue` → query object → `todos` list → Todo object → `todoId`) while retaining node limits and explicit unsupported/truncated behavior for deeper structures. Regression coverage asserts nested `todo_123` visibility and existing deep-value blocking remains covered.

Full `./gradlew :explorer:testDebugUnitTest :explorer:assembleDebug --no-daemon` passed. No device actions were performed for this fix.

## Dispatch Timeout Fix

Bounded platform dispatch with a documented 15-second timeout. Timeout cancellation completes the existing row as `UNKNOWN` with `TIMEOUT_OR_UNKNOWN`; ordinary coroutine cancellation is rethrown, preserving structured cancellation and no-replay semantics. A hanging-gateway test verifies terminal history and surfaced typed failure.

Focused and full Explorer tests plus `assembleDebug` pass. No device actions were performed.

## Approved Result-Screen Dump

One approved hierarchy dump captured `Invocation result` with paths `result.androidAppfunctionsReturnValue[0].count` and `.todos`, both rendered as unsupported because the configured depth limit was exceeded. No `todoId` text was visible. No navigation or state mutation occurred.

## Post-Depth-Fix Query Attempt

After installing the depth-bound artifact, Explorer remained on Readiness with only `App Functions support` visible; the `Browse functions` action did not become available after one refresh. No query form was opened or dispatched, no history outcome was created, and no provider state changed.

## Manual Correlation Pass

The user manually completed the read-only `searchTodos` correlation using the existing successful `createTodo` description. The matching Todo ID, transient bounded result, terminal history record, and visible Todo provider state were confirmed. No second mutation was performed. Result: PASS.

## Approved Todo Diagnostics Check

The Todo package opened to its main `Todo - AI` Upcoming screen. The bounded hierarchy contained Todo rows (`Exploer - New`, `Explorer - Id`, `Explorer - Test`, `Explorer - create`) and dates, but no diagnostics/history/searchTodos labels or terminal invocation status. No navigation beyond launch, invocation, query, or mutation occurred; searchTodos remains unverified.

## Decoder Numeric and Iterable Coverage

Extended `AppFunctionDataResultDecoder` to normalize bounded `Number` variants (including `Int`, `Float`, `Double`, and `Short`), iterable/list containers, and primitive numeric/boolean arrays. Byte arrays and other unsafe values remain explicit unsupported nodes, while depth and node limits are enforced for every container and scalar. Added focused regression tests for numeric variants, iterable decoding, and byte-array rejection.

Full `./gradlew :explorer:testDebugUnitTest :explorer:assembleDebug --no-daemon` passed (131 tests; debug assembly successful). No device actions were performed.
