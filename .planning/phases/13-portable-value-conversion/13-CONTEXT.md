# Phase 13: Portable Value Conversion - Context

**Gathered:** 2026-07-30
**Status:** Ready for planning

<domain>
## Phase Boundary

Define the bounded, serializable value contract and the Android conversion boundary through which a host supplies arguments for an immutable `SelectedFunction` and receives a loss-aware result tree. The public API remains independent of AndroidX App Functions, Bundle, Parcelable, Room, Explorer, and Todo. Dispatch, retries, invocation outcomes, persistent diagnostics, and Explorer migration remain outside this phase.

</domain>

<decisions>
## Implementation Decisions

### Canonical value semantics
- **D-01:** Object fields have three request states: omitted, explicitly null, and present with a non-null value. Conversion must preserve this distinction.
- **D-02:** Results preserve explicit null object fields distinctly from absent fields. Lists may also contain explicit null elements.
- **D-03:** The portable algebra preserves `Int`, `Long`, `Float`, and `Double` as distinct numeric types; descriptor matching requires the exact numeric type and never widens or narrows implicitly.
- **D-04:** Non-finite request numbers (`NaN`, positive infinity, negative infinity) are rejected before conversion. Non-finite platform result numbers become explicit loss nodes.
- **D-05:** Byte arrays are a distinct portable value type, not encoded strings. Each byte array counts as one node plus its contained bytes toward the conversion budget.
- **D-06:** Result payloads are top-level objects, matching the structured platform response model.
- **D-07:** Object keys must be nonblank strings. Object ordering is non-semantic and is normalized to deterministic key order for equality, diagnostics, and any later persistence.

### Validation and diagnostics
- **D-08:** Validate canonical arguments against the immutable selected descriptor's normalized parameter schema before platform conversion or future dispatch. Unknown, missing, incompatible, malformed, unsupported, and over-budget input fails as a whole.
- **D-09:** Rejection diagnostics and result-loss nodes contain a stable machine-readable reason code and an escaped JSON Pointer path (for example, `/items/0/title`). They do not echo raw request or result values; they may report structural type and limit details.
- **D-10:** Schema mismatch in an otherwise structurally convertible platform result produces an explicit loss node at the offending path while preserving convertible siblings.

### Bounded conversion behavior
- **D-11:** Expose active conversion limits so callers can preflight inputs. Limits are fixed, versioned SDK contract values, not implementation-tunable defaults.
- **D-12:** String limits and total payload budgets are measured in UTF-8 bytes.
- **D-13:** Requests exceeding any limit are rejected before dispatch with the exact field path and limit category.
- **D-14:** Results are best-effort and loss-aware: unsupported or over-budget subtrees become explicit loss nodes while supported siblings remain available. When a budget is reached, stop at the exact offending subtree and emit one `LIMIT_EXCEEDED` loss node there.

### the agent's Discretion
- Exact public type names, fixed limit values, reason-code vocabulary, Kotlinx Serialization representation, and platform-adapter mechanics remain for fresh research and planning, provided they satisfy the locked semantics above.
- Research the current Android 16/API 36 and API 37 App Functions transport surface before choosing supported scalar/container mappings; do not rely on stale preview examples.

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Milestone contract
- `.planning/ROADMAP.md` — Phase 13 goal, requirements, ordering, and observable success criteria.
- `.planning/REQUIREMENTS.md` — SDKC-01 through SDKC-03 and the explicit Phase 13 scope boundary.
- `.planning/PROJECT.md` — independent SDK constraint and cross-milestone caller-control decisions.
- `.planning/STATE.md` — accumulated Phase 12 construction and scope decisions that remain in force.

### Prior SDK contract
- `.planning/phases/12-sdk-contract-scoped-discovery/12-CONTEXT.md` — public module boundary, immutable selection semantics, normalized descriptor model, and metadata loss/budget conventions.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt` — normalized parameter/response schema algebra against which values must validate.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — immutable portable selection contract.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt` — existing public client seam to extend without leaking platform types.

### Reference-only conversion pattern
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionDataResultDecoder.kt` — existing bounded, loss-aware result decoding concept; do not create an SDK dependency on Explorer.

### Fresh research sources
- `.planning/research/SUMMARY.md` — current milestone research and SDK boundaries.
- `.planning/research/STACK.md` — Android/API-level and App Functions alpha10 toolchain constraints.
- `.planning/research/ARCHITECTURE.md` — portable public API and Android adapter boundary.
- `.planning/research/PITFALLS.md` — preview API and transport risks to revalidate during Phase 13 research.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets
- `MetadataNode` and `ScalarKind` in `agent-sdk-api` provide the Phase 12 normalized descriptor schema that argument and response validation should consume.
- `AppFunctionDataResultDecoder` demonstrates bounded recursive decoding, deterministic document-property order, and explicit unsupported values; it is reference-only because the SDK must not depend on Explorer.

### Established Patterns
- The SDK splits pure portable contracts (`agent-sdk-api`) from the AndroidX/AppSearch adapter (`agent-sdk-android`).
- Public contracts use Kotlinx Serialization and sealed outcomes; AndroidX preview types stay private to the Android module.
- Phase 12 already treats bounded normalization loss as explicit data rather than a hidden omission.

### Integration Points
- Add portable value, validation, limit, and diagnostic models to `agent-sdk-api`.
- Add request-to-platform and platform-result adapter code only behind `agent-sdk-android` internals and the existing factory-created client seam.
- Do not add an Explorer, Todo, Room, UI, or diagnostic-history dependency.

</code_context>

<specifics>
## Specific Ideas

- JSON Pointer diagnostics must use the standard escaping for `~` and `/` in object keys.
- Full serialized request/result capture is a later diagnostics phase; Phase 13 diagnostics must remain structural and value-redacted.

</specifics>

<deferred>
## Deferred Ideas

- Invocation dispatch, selection revalidation immediately before dispatch, cancellation behavior, and closed invocation outcomes — Phase 14.
- Persistent history, retained payload controls, and viewport queries — later diagnostics scope.
- Explorer migration and privileged-host hardening — later scope.

</deferred>

---

*Phase: 13-Portable Value Conversion*
*Context gathered: 2026-07-30*
