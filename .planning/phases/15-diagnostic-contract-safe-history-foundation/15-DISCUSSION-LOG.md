# Phase 15: Diagnostic Contract & Safe History Foundation - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-31
**Phase:** 15-Diagnostic Contract & Safe History Foundation
**Areas discussed:** Dispatched outcome recording, Default history limits, Diagnostics access surface, Storage-failure visibility

---

## Dispatched Outcome Recording

| Option | Description | Selected |
|--------|-------------|----------|
| Every terminal invocation | Record local and dispatched invocation outcomes | |
| Dispatch-boundary only | Record only calls that reach platform dispatch | ✓ |

**User's choice:** Record only calls that reach the Android platform dispatch boundary.
**Notes:** Record the eventual platform terminal outcome after host-wait cancellation; one record per dispatch; repeated dispatches are not deduplicated; retain package/function, selected function scope, opaque record ID, closed outcome data, terminal-completion timestamp, and whether provider/exception detail was available. Never retain provider/exception text itself.

---

## Default History Limits

| Option | Description | Selected |
|--------|-------------|----------|
| Automatic count/age expiry | Bound durable history through configured retention | |
| No SDK expiry | Persist until external application-data removal | ✓ |

**User's choice:** Remove the automatic expiry policy from v2.2.
**Notes:** This supersedes the earlier 1,000-record/30-day default and removes count/age configuration entirely; no SDK clear/delete API is added.

---

## Diagnostics Access Surface

| Option | Description | Selected |
|--------|-------------|----------|
| Dedicated SDK handle | Separate diagnostics owner returned by the factory | |
| AppFunctionClient methods | Add diagnostics operations directly to the existing client | ✓ |

**User's choice:** `AppFunctionClient` gains diagnostics methods.
**Notes:** Retain `AppFunctionSdk.create(context)` with safe defaults and add a configuration overload. History uses a one-shot suspend query. Runtime updates return no value and affect later calls only.

**Follow-up choices:** Default history viewport count is 20; maximum accepted count is 100. Categories mirror the existing six closed `InvocationOutcome` families, with the exact `InvocationCode` retained alongside the category.

---

## Storage-failure Visibility

| Option | Description | Selected |
|--------|-------------|----------|
| Viewport health summary | Report bounded failure category and timestamp on history responses | |
| Silent fail-open behavior | Preserve invocation behavior without a host health signal | ✓ |

**User's choice:** Storage failures remain silent.
**Notes:** Removed SDKP-04 from v2.2. Failures never alter invocation outcomes or cause retry/replay, and no diagnostics-health API is exposed.

---

## the agent's Discretion

- Internal persistence schema, repository/decorator placement, migrations, and opaque ID representation.

## Deferred Ideas

- Explorer adoption remains Phase 17; payload capture and history filtering remain Phase 16.
