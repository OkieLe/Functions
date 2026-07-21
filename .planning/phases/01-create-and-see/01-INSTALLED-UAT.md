# Phase 1 Installed API 36 Evidence

Status: PENDING HUMAN VERIFICATION

This record proves platform metadata discovery, activity-closed execution, visible stable-result correlation, and persistence after a real target reboot. Record only observations from the authorized target. Stop at the first failed precondition or correlation; never infer a later PASS gate.

## Environment

Target serial: <not recorded>
API level: <not recorded>
Boot completed: <not recorded>
Target fingerprint: <not recorded>
APK path: app/build/outputs/apk/debug/app-debug.apk
APK SHA-256: <not recorded>
Install timestamp: <not recorded>

## Metadata and discovery

Metadata command: `adb -s <serial> shell cmd app_function list-app-functions`
Metadata timestamp: <not recorded>
Package name: io.github.ole.todo
Function ID: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo
Metadata observation: <not recorded>

Metadata/discovery: PENDING

## Activity-closed execution

Close command: `adb -s <serial> shell am force-stop io.github.ole.todo`
Invocation command: `adb -s <serial> shell "cmd app_function execute-app-function --package io.github.ole.todo --function 'io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo' --parameters '<parameters-json>'"`
Input parameters JSON: <not recorded>
Activity closed timestamp: <not recorded>
Invocation timestamp: <not recorded>
Structured result observation: <not recorded>

Returned stable ID: <not recorded>
Returned description: <not recorded>
Returned due date: <not recorded>
Returned completed: <not recorded>

Activity-closed execution: PENDING

## First reopen correlation

Reopen command: `adb -s <serial> shell am start -W -n io.github.ole.todo/.ui.MainActivity`
First reopen timestamp: <not recorded>
First reopen observation: <not recorded>

First reopen stable ID: <not recorded>
First reopen description: <not recorded>
First reopen due date: <not recorded>
First reopen completed: <not recorded>

First reopen correlation: PENDING

## Reboot and reopen persistence

Reboot command: `adb -s <serial> reboot`
Boot wait commands: `adb -s <serial> wait-for-device`; poll `adb -s <serial> shell getprop sys.boot_completed` until exactly `1`
After-reboot reopen command: `adb -s <serial> shell am start -W -n io.github.ole.todo/.ui.MainActivity`
Reboot requested timestamp: <not recorded>
Boot completed timestamp: <not recorded>
After reboot reopen timestamp: <not recorded>
After reboot observation: <not recorded>

After reboot stable ID: <not recorded>
After reboot description: <not recorded>
After reboot due date: <not recorded>
After reboot completed: <not recorded>

Reboot/reopen persistence: PENDING

## Gate summary

Metadata/discovery: PENDING
Activity-closed execution: PENDING
First reopen correlation: PENDING
Reboot/reopen persistence: PENDING

## Privilege boundary

This installed shell proof does not establish discovery or execution by the external AI Agent application. The Agent's package visibility and `EXECUTE_APP_FUNCTIONS` or trusted execution privilege are environment preconditions deferred to Phase 5. Do not mark that integration proven here.
