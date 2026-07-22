# Phase 5: Verify End to End - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-22
**Phase:** 5-verify-end-to-end
**Areas discussed:** External Agent environment, End-to-end scenario, Coverage and pass criteria, Verification evidence

---

## External Agent Environment

| Decision | Options considered | Selected |
|----------|--------------------|----------|
| Final caller boundary | Intended Agent app; any trusted Agent app; `adb` only | `adb` only |
| Requirement conflict | Revise Phase 5; leave phase blocked; use trusted test caller | Revise Phase 5 and defer external-Agent UAT |
| Device target | API 36 emulator; API 36 physical device; both; any Android 16+ target | API 36 emulator |
| Starting state | Clear data/fresh install; replace install; test both paths | Clear data and fresh debug install |

**User's choice:** Authorized platform-shell invocation is sufficient for this milestone.
**Notes:** The user explicitly chose to replace the existing external-Agent acceptance boundary rather than leave Phase 5 blocked. Planning must reconcile VERI-07 and related roadmap/project wording.

---

## End-to-End Scenario

| Decision | Options considered | Selected |
|----------|--------------------|----------|
| Success-call structure | One chained lifecycle; independent fixtures; both | One chained lifecycle |
| Cold-start depth | Force-stop before every call; once before sequence; sample mutation/query | Force-stop before every call |
| Mutation visibility | Inspect after every mutation; inspect only at end; use shell/database intermediate proof | Inspect UI after every mutation |
| Diagnostics timing | Inspect once after all calls; inspect after every call; automated-only history proof | Inspect once after all six calls |

**User's choice:** Exercise one stable-ID lifecycle with the activity closed for every invocation and visible proof after each mutation.
**Notes:** Diagnostics is reviewed at the end as one ordered six-call audit trail.

---

## Coverage and Pass Criteria

| Decision | Options considered | Selected |
|----------|--------------------|----------|
| Automated test strategy | Requirement mapping/gap fill; broad new E2E suite; unchanged suite | Requirement mapping and focused gap fill |
| Installed errors | Every documented invalid path; one per category; mutation errors only | Every documented invalid path |
| Installed edges | All contract-defining edges; query edges only; success chain only | All contract-defining edges |
| Passing run | One clean zero-failure run; retry automation once; documented flaky exceptions | One clean zero-failure run, no retries |

**User's choice:** Require exhaustive installed contract proof on top of gap-focused automated coverage.
**Notes:** A passing run includes unit, connected, build/install, metadata, installed function, and manual UI evidence without retries or exceptions.

---

## Verification Evidence

| Decision | Options considered | Selected |
|----------|--------------------|----------|
| Reproducible artifact | Shell verifier plus matrix; Markdown commands; Gradle/instrumentation only | Shell verifier plus requirement matrix |
| Output retention | Normalized report; full raw logs; runtime output only | Concise normalized committed report |
| Visible evidence | Manual checklist; screenshots; screen recording | Manual pass/fail checklist without screenshots |
| Automation/human boundary | Non-interactive script plus UAT; script pauses; automated UI only | Non-interactive script plus separate UAT |

**User's choice:** Keep machine verification deterministic and unattended, then capture visible conclusions in a separate human checklist.
**Notes:** Raw logs, screenshots, and recordings are intentionally not required artifacts.

---

## the agent's Discretion

- Script filename and implementation details, fixture values, parsing helpers, report formatting, requirement-matrix layout, focused test placement, and precise checklist wording.

## Deferred Ideas

- End-to-end UAT through the intended external AI Agent.
