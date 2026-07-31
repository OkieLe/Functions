---
schema_version: 1
open_count: 2
waived_count: 0
fixed_count: 0
total_count: 2
last_updated: 2026-07-31T03:16:39.645Z
---

# Broken Windows Ledger

> Cross-phase defect register. `/gsd-ship` blocks while `open_count > 0`.
> Waive with `gsd-tools windows waive <id> "<reason>"` (reason required).
> Mark fixed with `gsd-tools windows fixed <id>`.

| id | phase | kind | file | line | description | status | reason | recorded_at | resolved_at |
|----|-------|------|------|------|-------------|--------|--------|-------------|-------------|
| 1 | 15 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt |  | Connected Room reopen verification was unrun because the attached device is API 35 and the SDK requires API 36+ | open |  | 2026-07-31T03:05:46.691Z |  |
| 2 | 15 | unrun-verify | agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt |  | connectedDebugAndroidTest could not run because the attached device is API 35 and minSdk is 36 | open |  | 2026-07-31T03:16:39.645Z |  |

````json
[
  {
    "id": 1,
    "kind": "unrun-verify",
    "phase": "15",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt",
    "line": null,
    "description": "Connected Room reopen verification was unrun because the attached device is API 35 and the SDK requires API 36+",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-07-31T03:05:46.691Z",
    "resolved_at": null
  },
  {
    "id": 2,
    "kind": "unrun-verify",
    "phase": "15",
    "file": "agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt",
    "line": null,
    "description": "connectedDebugAndroidTest could not run because the attached device is API 35 and minSdk is 36",
    "status": "open",
    "reason": "",
    "recorded_at": "2026-07-31T03:16:39.645Z",
    "resolved_at": null
  }
]
````
