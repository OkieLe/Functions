---
status: complete
phase: 01-create-and-see
source: [01-05-PLAN.md]
started: 2026-07-21T03:03:57Z
updated: 2026-07-21T03:48:38Z
---

# Phase 1 Installed API 36 Evidence

Status: VERIFIED

This record proves platform metadata discovery, activity-closed execution, visible stable-result correlation, and persistence after a real target reboot. Record only observations from the authorized target. Stop at the first failed precondition or correlation; never infer a later PASS gate.

## Environment

Target serial: emulator-5554
API level: 36
Boot completed: 1
Target fingerprint: Android/sdk_phone64_arm64/emu64a:16/BP4A.251205.006/eng.le:userdebug/test-keys
APK path: app/build/outputs/apk/debug/app-debug.apk
APK SHA-256: f2265a8dfac20ad99100db73f9c1dd639e1ba9e769a80ac43878c098e82c256a
Install timestamp: 2026-07-21 11:03:43 (device package lastUpdateTime)

## Metadata and discovery

Metadata command: `adb -s <serial> shell cmd app_function list-app-functions`
Metadata timestamp: 2026-07-21T03:08:40Z (confirmation re-query)
Package name: io.github.ole.todo
Function ID: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo
Metadata observation: API 36 `cmd app_function` help advertised both list and execute commands; the installed listing contained the package, createTodo function ID, both required parameters, and the structured TodoFunctionResult fields.

Metadata/discovery: PASS

## Activity-closed execution

Close command: `adb -s <serial> shell am force-stop io.github.ole.todo`
Invocation command: `adb -s <serial> shell "cmd app_function execute-app-function --package io.github.ole.todo --function 'io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo' --parameters '<parameters-json>'"`
Input parameters JSON: {"description":"Phase 1 installed 20260721T030344Z","dueDate":"2030-01-02"}
Activity closed timestamp: Prior installed-verifier session; exact timestamp was not retained
Invocation timestamp: Prior installed-verifier session; description suffix records 20260721T030344Z
Structured result observation: Installed activity-closed createTodo returned the stable ID and the same description, due date, and false completion state shown below.

Returned stable ID: 8c1c1ba7-6f40-4516-b32a-027946c01575
Returned description: Phase 1 installed 20260721T030344Z
Returned due date: 2030-01-02
Returned completed: false

Activity-closed execution: PASS

## First reopen correlation

Reopen command: `adb -s <serial> shell am start -W -n io.github.ole.todo/.ui.MainActivity`
First reopen timestamp: Confirmed by the user before 2026-07-21T03:08:40Z; exact launch timestamp was not retained
First reopen observation: User visually confirmed the reopened Todo row matched description `Phase 1 installed 20260721T030344Z`, due date January 2, 2030 (`2030-01-02`), and completed `false`; the stable ID below is the installed invocation result used as the correlation key.

First reopen stable ID: 8c1c1ba7-6f40-4516-b32a-027946c01575
First reopen description: Phase 1 installed 20260721T030344Z
First reopen due date: 2030-01-02
First reopen completed: false

First reopen correlation: PASS

## Reboot and reopen persistence

Reboot command: `adb -s <serial> reboot`
Boot wait commands: `adb -s <serial> wait-for-device`; poll `adb -s <serial> shell getprop sys.boot_completed` until exactly `1`
After-reboot reopen command: `adb -s <serial> shell am start -W -n io.github.ole.todo/.ui.MainActivity`
Reboot requested timestamp: Exact request time was not retained; request completed before the boot-completion observation below
Boot completed timestamp: 2026-07-21T03:43:25Z
After reboot reopen timestamp: 2026-07-21T03:44:00Z
After reboot observation: After one transient package-manager readiness race, Todo - AI cold-launched successfully. The user visually confirmed the same persisted Todo row with stable ID `8c1c1ba7-6f40-4516-b32a-027946c01575`, description `Phase 1 installed 20260721T030344Z`, due date `2030-01-02`, and completed `false`.

After reboot stable ID: 8c1c1ba7-6f40-4516-b32a-027946c01575
After reboot description: Phase 1 installed 20260721T030344Z
After reboot due date: 2030-01-02
After reboot completed: false

Reboot/reopen persistence: PASS

## Gate summary

Metadata/discovery: PASS
Activity-closed execution: PASS
First reopen correlation: PASS
Reboot/reopen persistence: PASS

## Privilege boundary

This installed shell proof does not establish discovery or execution by the external AI Agent application. The Agent's package visibility and `EXECUTE_APP_FUNCTIONS` or trusted execution privilege are environment preconditions deferred to Phase 5. Do not mark that integration proven here.
