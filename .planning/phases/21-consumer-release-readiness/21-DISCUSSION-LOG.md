# Phase 21: Consumer Release Readiness - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-08-04
**Phase:** 21-consumer-release-readiness
**Areas discussed:** Compatibility baseline, Released-artifact consumer fixture, Reliability evidence matrix, Explorer-fit assessment

---

## Compatibility baseline

| Option | Description | Selected |
|--------|-------------|----------|
| Both surfaces | Guard Android-free API ABI and documented Android facade factories separately. | ✓ |
| API module only | Treat Android facade as behavior-only evidence. | |
| Whole Android AAR | Guard all JVM-visible AAR classes. | |

**User's choice:** Both surfaces; fail ordinary verification on unexpected differences; intentional updates require reviewed API diff plus migration guidance.
**Notes:** Add focused semantic contract tests because ABI/API snapshots do not cover stable codes, one-shot/no-replay behavior, or diagnostics privacy/fail-open guarantees.

---

## Released-artifact consumer fixture

| Option | Description | Selected |
|--------|-------------|----------|
| Artifact-only consumer | Resolve only produced API JAR and minified Android AAR, with no project SDK or test-support dependencies. | ✓ |
| Mixed consumer | Retain some project-module dependencies. | |
| Existing fixture update | Use only the current project-module fixture. | |

**User's choice:** Artifact-only fixture produced and resolved in the same verification build; compile and run a small API-36 supported-public-workflow smoke test.
**Notes:** Privileged dispatch is outside this fixture and must be evidenced in the reliability matrix instead.

---

## Reliability evidence matrix

| Option | Description | Selected |
|--------|-------------|----------|
| Explicit status taxonomy | Use passed, unrun, not applicable, and blocked with reasons and evidence references. | ✓ |
| Pass/fail only | Omit unavailable and unrun detail. | |
| Narrative notes | Keep unstructured prose only. | |

**User's choice:** Claim × environment matrix in a version-controlled release document, citing commands/artifacts and kept current with evidence changes.
**Notes:** Privileged-AOSP evidence is visible but non-blocking as `unrun`, with prerequisite and owner documented.

---

## Explorer-fit assessment

| Option | Description | Selected |
|--------|-------------|----------|
| Flow-by-flow assessment plus checked fixture | Map every relevant Explorer flow to public SDK support and back it with public-only executable coverage. | ✓ |
| Documentation only | No executable proof. | |
| Explorer prototype | Add a non-production SDK integration to Explorer. | |

**User's choice:** Update the existing adoption guide, explicitly disposition every catalog/confirmation/invocation/diagnostics/history flow, and add one checked public-only fixture scenario per flow.
**Notes:** Gaps must be named as direct support, host adaptation, or deferred/out of scope; no Explorer production migration or SDK workaround is implied.

---

## the agent's Discretion

- Tooling, Gradle task names, matrix layout, and exact test implementation remain open as long as the locked evidence and consumer-boundary semantics hold.

## Deferred Ideas

- Privileged Android 16+/AOSP host proof and Explorer production migration remain future work.
