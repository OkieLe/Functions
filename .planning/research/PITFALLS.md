# Pitfalls Research

**Domain:** Android 16+ App Functions Todo provider
**Researched:** 2026-07-20
**Confidence:** HIGH

## Critical Pitfalls

### Pitfall 1: Implementing Against Stale Alpha APIs

**What goes wrong:** Imports, annotations, generated IDs, manifest metadata, or service wiring no longer compile or index.

**Why it happens:** App Functions remains experimental, and the primary integration guide currently shows alpha09 while the latest release is alpha10 with a new service entry point.

**How to avoid:** Pin alpha10, use current API reference/release notes, isolate the integration boundary, and make generated metadata discovery the first smoke test.

**Warning signs:** Examples import `androidx.appfunctions.service.AppFunction`, no `@AppFunctionServiceEntryPoint` exists, or KSP generates no service/XML.

**Phase to address:** Project foundation/App Functions spike.

---

### Pitfall 2: Assuming Annotation Success Means Platform Discovery

**What goes wrong:** Code compiles and unit tests pass, but the Agent cannot discover installed functions.

**Why it happens:** Discovery depends on KSP aggregation, generated XML, correct manifest service/properties, installation, and platform indexing.

**How to avoid:** Inspect generated assets, manifest merge output, `adb shell cmd app_function list-app-functions`, and Agent-side metadata on API 36.

**Warning signs:** Empty adb results, missing generated XML, wrong service name, or functions visible only to same-app tests.

**Phase to address:** Foundation and final end-to-end verification.

---

### Pitfall 3: Using Unsupported or Ambiguous Boundary Types

**What goes wrong:** KSP rejects DTOs, serialization fails, or Agents cannot construct due dates reliably.

**Why it happens:** AppFunctionSerializable permits a constrained type set; custom Parcelables carry compatibility risk, and optional constructor defaults are not honored as ordinary Kotlin defaults.

**How to avoid:** Use required primitives/strings/lists/nested serializable DTOs, encode dates as required ISO strings, validate every input, and avoid optional defaults in v1.

**Warning signs:** Custom date Parcelable, nullable required fields, compiler errors, or calls silently receiving JVM default values.

**Phase to address:** Function contract and DTO implementation.

---

### Pitfall 4: Coupling Functions to Activity or In-Memory State

**What goes wrong:** Calls work only while the app is open, state vanishes after process death, or the UI does not reflect Agent calls.

**Why it happens:** The provider is designed as if it were a UI callback rather than a service the system can wake.

**How to avoid:** Use service-backed global functions, Room as the source of truth, repository transactions, and reactive UI observation.

**Warning signs:** App Function handlers reference an Activity/ViewModel, repository is a singleton mutable list, or cold-start calls fail.

**Phase to address:** Persistence/domain foundation.

---

### Pitfall 5: Weak Metadata for Agent Selection

**What goes wrong:** The Agent discovers functions but chooses the wrong one or supplies the wrong date/ID semantics.

**Why it happens:** Function names alone do not communicate exclusive boundaries, pending-only filtering, stable IDs, or partial matching.

**How to avoid:** Use KDoc descriptions or `@AppFunctionInstruction` for functions, parameters, serializable fields, and return values; test the generated metadata.

**Warning signs:** Metadata descriptions are blank or do not say `YYYY-MM-DD`, “strictly before,” “pending only,” or “case-insensitive partial.”

**Phase to address:** App Function implementation and metadata tests.

---

### Pitfall 6: Unsafe or Unobservable Delete Behavior

**What goes wrong:** An Agent deletes the wrong item, or a verifier cannot reconstruct what happened.

**Why it happens:** Delete is destructive, and official guidance recommends unambiguous confirmation for destructive actions.

**How to avoid:** Require a stable ID, return a structured deleted-item result, record an immutable invocation entry, and make the destructive behavior explicit in metadata. Because this is a controlled verifier, v1 can execute directly; revisit confirmation before broader use.

**Warning signs:** Delete accepts description, returns only `Unit`, or leaves no diagnostic record.

**Phase to address:** Mutation contract and diagnostics.

## Technical Debt Patterns

| Shortcut | Immediate Benefit | Long-term Cost | When Acceptable |
|----------|-------------------|----------------|-----------------|
| Duplicate UI and App Function logic | Faster first demo | Semantics diverge and tests double | Never |
| Expose Room entities as transport DTOs | Fewer mappings | Storage changes become API breaks | Never |
| Log only successful calls | Simpler history | Failures cannot be diagnosed | Never for this verifier |
| Hardcode dependency versions throughout Gradle | Quick setup | Preview upgrades become error-prone | Only during a disposable spike; move to catalog immediately |
| Skip database migrations | Less code | Updates wipe verification history | Only before the first distributed build |

## Integration Gotchas

| Integration | Common Mistake | Correct Approach |
|-------------|----------------|------------------|
| KSP | Forget aggregation or test processor | Set `appfunctions:aggregateAppFunctions=true`; configure `ksp` and `kspTest` |
| Manifest | Declare stale alpha09 properties/service | Use alpha10 generated service name and current schema/v2 properties |
| Execution threads | Perform Room work on default main-thread handler | Use suspend functions and storage-safe dispatcher/Room APIs |
| Function availability | Assume indexing is immediate after install/update | Allow indexing time and verify through adb/state APIs |
| Cross-app caller | Test with an ordinary app lacking privileged permissions | Use the intended authorized Agent/system environment |

## Performance Traps

| Trap | Symptoms | Prevention | When It Breaks |
|------|----------|------------|----------------|
| Unbounded history | Slow diagnostics screen and growing DB | Index timestamp; offer clear/retention later | Long-running repeated verification |
| `%query%` scan | Search latency | Normalize/index where possible; add FTS only if needed | Thousands to tens of thousands of Todos |
| Returning unlimited lists | Large IPC payloads | Keep test data bounded; consider limits/pagination in v2 | Unusually large datasets |

## Security Mistakes

| Mistake | Risk | Prevention |
|---------|------|------------|
| Exposing unnecessary Todo data | Agent/server may process more data than required | Return only agreed fields; no hidden device/user data |
| Caller-dependent behavior | Unpredictability and brittle identity assumptions | Consistent behavior for every authorized caller |
| Vague destructive metadata | Accidental deletion | Explicit instructions, stable ID, structured deleted result, audit trail |
| Logging sensitive arbitrary content indefinitely | Data exposure through diagnostics | Treat Todo descriptions as user data; keep history local and provide clearing if scope expands |

## UX Pitfalls

| Pitfall | User Impact | Better Approach |
|---------|-------------|-----------------|
| Agent mutation is not visually distinguished | Verifier cannot tell whether change came from UI or API | Show last App Function event and diagnostics history |
| IDs are hidden everywhere | Manual debugging is difficult | Show/copy ID in Todo detail and query results |
| Silent invalid-date handling | Caller and human see inconsistent state | Reject with typed error and visible failed history entry |
| Inconsistent sorting | Query tests appear flaky | Define deterministic due-date then ID ordering |

## "Looks Done But Isn't" Checklist

- [ ] **Discovery:** Functions compile, but installed metadata is missing — verify with adb on API 36.
- [ ] **Cold start:** Calls work while UI is open — verify after force-stop/process death.
- [ ] **Stable IDs:** IDs return from create — verify the same ID appears in UI, list, and search.
- [ ] **Errors:** Happy paths work — verify blank description, invalid date, and unknown ID typed errors.
- [ ] **Queries:** Results look right — verify exclusive boundary, pending-only list, completed-inclusive search, and deterministic order.
- [ ] **Diagnostics:** History shows calls — verify failures and sanitized inputs are persisted too.

## Recovery Strategies

| Pitfall | Recovery Cost | Recovery Steps |
|---------|---------------|----------------|
| Stale alpha integration | MEDIUM | Update imports/entry point/manifest, regenerate artifacts, rerun discovery tests |
| UI/service state split | HIGH | Extract shared repository, migrate state to Room, route both surfaces through it |
| Bad boundary DTO | MEDIUM | Introduce versioned DTO mapping, update metadata/tests, preserve domain/storage model |
| Missing installed metadata | LOW-MEDIUM | Inspect KSP config, assets, merged manifest, reinstall, wait for indexing, rerun adb |

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| Stale alpha APIs | Foundation | Alpha10 build, generated service/XML, adb discovery smoke |
| Unsupported DTOs | Function contract | KSP compile and round-trip tests |
| Activity coupling | Persistence/domain | Cold-start function test with UI closed |
| Weak metadata | App Functions | Assert descriptions and ask intended Agent to discover/select |
| Unsafe delete | Mutations/diagnostics | Stable-ID deletion result and persistent history |
| Incomplete E2E | Verification | API 36 emulator/device UAT matrix |

## Sources

- https://developer.android.com/jetpack/androidx/releases/appfunctions
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable
- https://developer.android.com/reference/androidx/appfunctions/AppFunction
- https://developer.android.com/ai/appfunctions/add-appfunctions
- https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule

---
*Pitfalls research for: Android 16+ App Functions Todo provider*
*Researched: 2026-07-20*
