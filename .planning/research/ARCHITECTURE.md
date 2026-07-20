# Architecture Research

**Domain:** Android 16+ App Functions provider with a Compose Todo UI
**Researched:** 2026-07-20
**Confidence:** HIGH

## Standard Architecture

### System Overview

```text
┌─────────────────────────────────────────────────────────────┐
│                     External entry points                   │
│  ┌──────────────────────┐  ┌─────────────────────────────┐ │
│  │ Compose Todo UI      │  │ Generated AppFunctionService│ │
│  │ + Diagnostics UI     │  │ six annotated functions     │ │
│  └──────────┬───────────┘  └──────────────┬──────────────┘ │
├─────────────┴──────────────────────────────┴────────────────┤
│                       Domain boundary                       │
│  ┌───────────────────────────────────────────────────────┐  │
│  │ TodoRepository: validation, IDs, queries, mutations  │  │
│  └──────────────────────────┬────────────────────────────┘  │
├─────────────────────────────┴───────────────────────────────┤
│                        Persistence                          │
│  ┌──────────────────────┐  ┌─────────────────────────────┐ │
│  │ Todo DAO + entity    │  │ Invocation DAO + entity     │ │
│  └──────────────────────┘  └─────────────────────────────┘ │
│                       Room database                         │
└─────────────────────────────────────────────────────────────┘
```

### Component Responsibilities

| Component | Responsibility | Typical Implementation |
|-----------|----------------|------------------------|
| Todo UI | Render persisted state and direct CRUD controls | Compose screen + ViewModel + Flow |
| Diagnostics UI | Render App Function invocation history and outcomes | Compose list/detail screen |
| App Function service entry point | Expose six typed, globally available functions | Abstract `AppFunctionService` annotated with `@AppFunctionServiceEntryPoint` |
| Transport DTOs | Define stable cross-process parameters and results | Public `@AppFunctionSerializable` data classes |
| Todo repository | Own validation, ID lookup, date/search semantics, and mutations | Kotlin interface/implementation using Room DAOs |
| Invocation recorder | Persist calls and outcomes without changing business behavior | Decorator/helper around each function handler |
| Room database | Persist Todos and histories across process death | Two entities and focused DAOs |

## Recommended Project Structure

```text
app/src/main/java/<package>/
├── appfunctions/
│   ├── TodoAppFunctionService.kt
│   ├── TodoFunctionDtos.kt
│   └── AppFunctionInvocationRecorder.kt
├── data/
│   ├── local/
│   │   ├── FunctionsTodoDatabase.kt
│   │   ├── TodoDao.kt
│   │   └── InvocationDao.kt
│   └── TodoRepositoryImpl.kt
├── domain/
│   ├── Todo.kt
│   ├── InvocationRecord.kt
│   └── TodoRepository.kt
├── ui/
│   ├── todos/
│   ├── diagnostics/
│   └── theme/
└── MainActivity.kt
```

### Structure Rationale

- **`appfunctions/`:** isolates the unstable preview API and transport mapping from stable domain logic.
- **`domain/`:** gives the UI and App Function service one contract and one set of semantics.
- **`data/local/`:** keeps Room-specific types from leaking into Agent responses.
- **`ui/`:** separates the normal Todo experience from verification diagnostics.

## Architectural Patterns

### Pattern 1: Shared Repository, Multiple Entry Points

**What:** Compose UI and App Functions call the same repository methods.
**When to use:** Always for this app.
**Trade-offs:** A small abstraction cost prevents duplicated rules and state drift.

### Pattern 2: Boundary Mapping

**What:** Map App Function DTOs ↔ domain models ↔ Room entities explicitly.
**When to use:** At every IPC and persistence boundary.
**Trade-offs:** More small mapping functions, but transport/API churn stays isolated.

### Pattern 3: Audited Function Wrapper

**What:** Record start, sanitized inputs, result/error, and completion timestamp around each App Function.
**When to use:** All six functions.
**Trade-offs:** Logging must never replace or mask the original typed result; recorder failures need a clear policy.

## Data Flow

### Agent Mutation Flow

```text
Authorized Agent
    ↓ discover metadata / execute request
Android App Functions runtime
    ↓ wakes generated service
Annotated suspend function
    ↓ validate and map
TodoRepository
    ↓ Room transaction
Todo + invocation tables
    ↓ Flow invalidation
Compose UI updates when open
    ↑
structured result or typed exception returned to Agent
```

### Direct UI Flow

```text
User gesture → ViewModel → TodoRepository → Room
     ↑                                      ↓
     └──────────── collected Flow ──────────┘
```

### Key Data Flows

1. **Create:** Validate nonblank description and ISO date, generate opaque ID, insert Todo, record invocation if Agent-originated, return the persisted DTO.
2. **Mutation by ID:** Resolve stable ID, throw element-not-found if absent, mutate atomically, record outcome, return updated/deleted identity and status.
3. **Deadline listing:** Parse boundary date, query incomplete items with due date `< boundary`, apply deterministic `dueDate, id` ordering, return DTO list.
4. **Search:** Normalize query for case-insensitive partial match, search both statuses, apply deterministic ordering, return DTO list.

## Scaling Considerations

| Scale | Architecture Adjustments |
|-------|--------------------------|
| Verification fixture / hundreds of Todos | Single app module and Room database are sufficient |
| Thousands of Todos/history rows | Add DAO indexes, paging or bounded diagnostics retention |
| Long-lived production Todo app | Consider modularization, migrations, backup/export, and destructive-action UX |

### Scaling Priorities

1. **First bottleneck:** Unbounded invocation history; add retention/clear controls if real usage grows.
2. **Second bottleneck:** `%query%` substring search; use FTS only if datasets become materially large.

## Anti-Patterns

### Anti-Pattern 1: UI as Source of Truth

**What people do:** App Functions mutate ViewModel or in-memory state.
**Why it's wrong:** The UI may not exist when the system wakes the service.
**Do this instead:** Persist through a process-safe repository and observe Room from the UI.

### Anti-Pattern 2: App Function Types as Domain Types Everywhere

**What people do:** Annotated DTOs leak into DAOs and Compose state.
**Why it's wrong:** Preview API changes ripple across the entire app.
**Do this instead:** Keep adapters at the `appfunctions/` boundary.

## Integration Points

### External Services

| Service | Integration Pattern | Notes |
|---------|---------------------|-------|
| Android App Functions system | Generated service + manifest properties + KSP XML assets | Only trusted/system-privileged Agents can discover/execute cross-app functions |
| adb app_function shell command | Installed-app verification | Confirms indexing and metadata outside unit tests |

### Internal Boundaries

| Boundary | Communication | Notes |
|----------|---------------|-------|
| UI ↔ repository | Suspend commands + Flow queries | Direct UI operations are not logged as App Function invocations |
| App Functions ↔ repository | Suspend methods + explicit mapping | Typed exceptions are produced at this boundary |
| Repository ↔ Room | DAOs/transactions | Repository owns semantics; DAOs own queries |
| Function handler ↔ recorder | Structured audit calls | Preserve original failure even if audit persistence fails |

## Suggested Build Order

1. Scaffold the API 36 project and verify alpha10 code generation/manifest indexing with one smoke function.
2. Define domain contract, Room schema, stable IDs, date semantics, repository, and tests.
3. Build the interactive Todo UI against the repository.
4. Implement all six App Functions and typed DTO/error mapping.
5. Add persistent diagnostics and complete local/system end-to-end verification.

## Sources

- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint
- https://developer.android.com/reference/androidx/appfunctions/AppFunction
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable
- https://developer.android.com/reference/android/app/appfunctions/package-summary
- https://github.com/android/architecture-samples

---
*Architecture research for: Android 16+ App Functions Todo provider*
*Researched: 2026-07-20*
