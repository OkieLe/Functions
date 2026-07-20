# Feature Research

**Domain:** Agent-discoverable Android Todo provider
**Researched:** 2026-07-20
**Confidence:** HIGH

## Feature Landscape

### Table Stakes (Users Expect These)

| Feature | Why Expected | Complexity | Notes |
|---------|--------------|------------|-------|
| Create Todo | Core Todo behavior and primary Agent mutation | MEDIUM | Requires validation, stable ID generation, persistence, structured return |
| View Todo list | Human verifier must see current state | LOW | Reactive Room query rendered in Compose |
| Complete Todo | Core lifecycle mutation | LOW | Stable-ID lookup and not-found behavior |
| Delete Todo | Required contract and core lifecycle mutation | MEDIUM | Destructive action must be explicit and auditable |
| Change due date | Required scheduling mutation | LOW | Validate ISO calendar date |
| List pending Todos before date | Required deterministic Agent query | MEDIUM | Exclusive boundary, pending-only, stable ordering |
| Search descriptions | Required stable-ID recovery path | MEDIUM | Case-insensitive partial match; include completed items |
| Stable opaque IDs | Prevent ambiguous mutations | LOW | Return from create, list, and search |
| Structured metadata and descriptions | Agents need to discover when and how to invoke functions | MEDIUM | KDoc or `@AppFunctionInstruction` for every function, parameter, and result |
| Structured results and typed errors | Agents need actionable success/failure semantics | MEDIUM | Invalid argument and element-not-found are key cases |
| Persistent invocation history | Human verifier needs proof of execution | MEDIUM | Record function, sanitized inputs, outcome, timestamp |
| Direct interactive UI | App should operate and verify state without the Agent | MEDIUM | Create, complete, reschedule, delete, and inspect |
| Persistence across process death | Service calls can wake the app with no activity | MEDIUM | Room is the single source of truth |
| Discovery and execution verification | Core product purpose | HIGH | Robolectric plus API 36 device/emulator and adb checks |

### Differentiators (Competitive Advantage)

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Function diagnostics screen | Makes provider behavior transparent instead of merely returning results | MEDIUM | Filterable history with visible successes and errors |
| Metadata self-check | Lets a human confirm all expected functions are installed/discoverable | MEDIUM | Can use manager/search APIs where permissions allow; adb remains authoritative |
| Copyable Todo IDs and payload details | Speeds manual Agent debugging | LOW | Avoid exposing storage internals beyond opaque ID |
| Deliberate error scenarios | Demonstrates Agent handling of invalid dates and unknown IDs | LOW | Natural errors already arise through ordinary calls |
| Clear API contract help screen | Documents exclusive date semantics and search behavior | LOW | Mirrors generated metadata descriptions |

### Anti-Features (Commonly Requested, Often Problematic)

| Feature | Why Requested | Why Problematic | Alternative |
|---------|---------------|-----------------|-------------|
| Accounts/cloud sync | Makes Todo app feel production-ready | Distracts from local App Functions verification and adds identity/network failure modes | Persist locally |
| Reminders/notifications | Common Todo expectation | Introduces permission, scheduling, and time-zone behavior outside the core contract | Show due dates in UI |
| Recurrence | Common productivity feature | Expands date semantics and mutation behavior substantially | One calendar due date per item |
| Natural-language parsing inside provider | Seems Agent-friendly | Duplicates the Agent's job and makes calls nondeterministic | Typed parameters with rich descriptions |
| Caller-specific behavior | Could tailor behavior to one Agent | Official guidance favors consistent behavior; caller identity may be unavailable in future platform behavior | Same contract for every authorized caller |
| Custom Parcelable date DTO | Feels type-safe | Cross-app compatibility is not guaranteed for custom Parcelables | ISO date string |

## Feature Dependencies

```text
Room schema + repository
    ├──> Interactive Todo UI
    ├──> App Function mutations
    ├──> App Function queries
    └──> Invocation history

Stable ID generation
    ├──> createTodo return
    ├──> complete/delete/reschedule
    └──> list/search results

Serializable DTOs + metadata
    └──> App Function discovery and execution

App Function implementation
    └──> Robolectric + device end-to-end verification
```

### Dependency Notes

- **Every surface requires the repository:** UI and service calls must share one source of truth or visible verification will drift.
- **Mutations require stable IDs:** ID generation and lookup semantics must be settled before exposing mutation functions.
- **Agent usability requires metadata:** Correct code without descriptions is technically discoverable but hard for an Agent to select and call.
- **System verification requires generated artifacts:** KSP output, manifest declarations, installation, and platform indexing must all work.

## MVP Definition

### Launch With (v1)

- [ ] Interactive persisted Todo CRUD
- [ ] Six discoverable App Functions with exact agreed semantics
- [ ] Serializable Todo/result DTOs with stable IDs
- [ ] Typed validation and not-found errors
- [ ] Persistent invocation history
- [ ] Automated repository, function, and UI tests
- [ ] API 36 installed-app discovery and invocation verification

### Add After Validation (v1.x)

- [ ] Metadata self-check screen — add if Agent discovery troubleshooting remains difficult
- [ ] Export/copy diagnostics — add if invocation logs need to be shared outside the app
- [ ] Runtime function enable/disable controls — add if availability-state testing becomes important

### Future Consideration (v2+)

- [ ] Additional Todo query/filter functions — only after the six-function contract is validated
- [ ] Destructive-action confirmation flow — add if the app moves beyond a controlled verification fixture
- [ ] App Function schema standardization — adopt a predefined schema if the ecosystem defines a suitable Todo schema

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority |
|---------|------------|---------------------|----------|
| Shared persisted Todo repository | HIGH | MEDIUM | P1 |
| Six App Functions | HIGH | HIGH | P1 |
| Interactive UI | HIGH | MEDIUM | P1 |
| Invocation history | HIGH | MEDIUM | P1 |
| Automated + device verification | HIGH | HIGH | P1 |
| Metadata self-check | MEDIUM | MEDIUM | P2 |
| Diagnostics export | LOW | LOW | P3 |

## Competitor Feature Analysis

| Feature | Generic Todo sample | Raw App Function demo | Our Approach |
|---------|---------------------|-----------------------|--------------|
| Todo CRUD | Usually complete | Often only one sample action | Complete UI plus six Agent functions |
| App Function diagnostics | None | Logcat/adb only | Persistent in-app history |
| Stable ID recovery | UI-internal | Often omitted | IDs returned by create/list/search |
| Error semantics | UI messages | Minimal generic errors | Typed, agent-readable errors |

## Sources

- https://developer.android.com/ai/appfunctions/add-appfunctions
- https://developer.android.com/reference/androidx/appfunctions/AppFunction
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionException
- https://github.com/android/architecture-samples

---
*Feature research for: Agent-discoverable Android Todo provider*
*Researched: 2026-07-20*
