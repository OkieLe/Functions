# Phase 12: SDK Contract & Scoped Discovery - Discussion Log

> **Audit trail only.** Do not use as input to planning, research, or execution agents.
> Decisions are captured in CONTEXT.md — this log preserves the alternatives considered.

**Date:** 2026-07-29
**Phase:** 12-SDK Contract & Scoped Discovery
**Areas discussed:** Public SDK shape, Discovery outcomes, Selection validity, Descriptor detail

---

## Public SDK shape

| Decision | Selected |
|---|---|
| Module topology | Separate independently publishable pure-Kotlin API and Android implementation modules |
| Android entry point | `AppFunctionSdk.create(context)` |
| Compatibility | Matching SDK binary versions; no embedded DTO schema version |
| Testing seam | Public interfaces for host-provided fakes |
| Initial surface | Completed discovery/selection operations only, as suspending one-shot calls |
| Serialization | Kotlinx Serialization models; host controls encoding/transport |

## Discovery outcomes

| Decision | Selected |
|---|---|
| Expected failures | Closed serializable result categories with bounded messages |
| Empty visible package | `Success(emptyList())` |
| Ordering | Canonical function ID |
| Absence/visibility ambiguity | Conservative `PackageUnavailable` |
| Partial normalization | Success with valid descriptors and rejected entries |
| Retry policy | No hint and no SDK retry |
| Invalid/duplicate identities | Reject locally / reject duplicate identity |

## Selection validity

| Decision | Selected |
|---|---|
| Freshness | Opaque full-contract fingerprint |
| Mismatch | Structured stale result; no replacement target |
| Portability | Minimal serializable token, explicit revalidation after restart |
| Scope | Only enabled global functions selectable; activity/unknown scopes visible but unselectable |

## Descriptor detail

| Decision | Selected |
|---|---|
| Metadata coverage | Full normalized portable metadata tree |
| Safety | Explicit truncation/cycle markers under documented limits |
| Provider text | `NotAdvertised` / `Value` / `Truncated` states |
| Schema form | Typed portable node algebra with canonical ordering |
| Constraints and references | Preserve typed scalar constraints plus reference/composition identity and resolved children |
| Unknown metadata | Explicit path/category node |
| Return shape | Package-level snapshot containing app metadata, valid functions, and rejections |

## the agent's Discretion

- Exact portable type names, encoded fingerprint representation, node budgets, and internal alpha10 adapter mechanics.

## Deferred Ideas

- Diagnostics/history, host hardening, and Explorer migration remain outside Phase 12.
