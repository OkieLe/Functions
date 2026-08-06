# Phase 26 Authorized Todo Review Evidence

For the hardened rerun, copy this template to
`26-04-AOSP-REVIEW-EVIDENCE.md` and pass it to
`verify-installed-phase6.sh --review-evidence` together with the actual staged
Explorer/smoke APKs, shipped Todo APK, matching `--bundle-root`, and
`--report .../26-04-AOSP-ACCEPTANCE.md`. Run
`validate-phase6-aosp-bundle.sh` on that bundle first. The historical
`26-AOSP-ACCEPTANCE.md` and `26-AOSP-REVIEW-EVIDENCE.md` are immutable and must
not be replaced.

This reviewer-controlled file contains the fixture phrase and opaque Todo ID. Do not copy it into the machine report or SDK diagnostics. An interrupted review is invalid: prepare a new flow and create a new record; do not retry or replay.

```text
Review evidence version: 1
Todo installed after boot: PASS
Reviewed package: io.github.ole.todo
Reviewed function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos
Fixture phrase: <unique reviewer-selected phrase>
Immutable snapshot package: io.github.ole.todo
Immutable snapshot function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos
Immutable snapshot arguments: <full visible argument snapshot>
Authorized dispatch count: 1
No retry or replay after review: PASS
Returned fixture Todo count: 1
Returned Todo stable ID: <opaque stable ID>
Returned Todo description: <fixture phrase>
Returned Todo due date: <YYYY-MM-DD>
Returned Todo completed: <true|false>
Todo UI stable ID: <same opaque stable ID>
Todo UI description: <same fixture phrase>
Todo UI due date: <same YYYY-MM-DD>
Todo UI completed: <same true|false>
Terminal correlation ID: <Explorer terminal correlation>
Reopened history correlation ID: <same correlation>
Reopened history package: io.github.ole.todo
Reopened history function: io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos
Reopened history outcome: success
Reopened history diagnostic: <code/message>
```

All lines are required. The verifier records only this file's path and SHA-256; it rejects `Machine report fixture phrase:` and `Machine report Todo stable ID:` lines.
