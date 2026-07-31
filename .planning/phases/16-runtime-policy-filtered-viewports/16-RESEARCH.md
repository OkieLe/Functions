# Phase 16: Runtime Policy & Filtered Viewports - Research

**Researched:** 2026-07-31
**Domain:** Android SDK diagnostics policy, privacy-bounded payload persistence, deterministic Room history pagination
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Runtime Capture Policy

- **D-01:** Diagnostics payload capture is disabled by default. A runtime policy has one `captureEnabled` switch and a caller-configurable bounded shared size limit for both serialized request and result content. Updates affect only invocations begun after the update; in-flight calls retain their start-time snapshot. — **Reversibility:** costly — this is a public SDK policy contract and durable capture behavior.
- **D-02:** If either serialized payload exceeds the shared limit, persist neither payload and mark the record as safely skipped; never truncate a value. — **Reversibility:** one-way — changing stored payload semantics requires a compatible public/schema decision.

### Filtered History and Cursors

- **D-03:** Package, function, outcome, and time filters combine with AND semantics. Time start and end bounds are inclusive.
- **D-04:** The first page fixes an opaque cursor's retained snapshot boundary; later matching records are excluded from that cursor sequence. A malformed cursor or one used with changed normalized filters yields a distinct invalid-cursor result. — **Reversibility:** costly — cursor semantics are observable host pagination behavior.

### Carried Forward

- **D-05:** Preserve Phase 15's durable allowlist for the default envelope, no SDK expiry/clear/delete/health API, silent fail-open storage behavior, and exact one-attempt dispatch semantics.
- **D-06:** The prospective-policy verification deferred from Phase 15 is verified here with an observable enabled/disabled policy update.

### the agent's Discretion

- Choose bounded-limit defaults and maximums, opaque cursor encoding, query model names, and schema migration mechanics consistent with these decisions.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within Phase 16 scope.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|---|---|---|
| SDKH-02 | Filter by exact package/function, outcome and inclusive time; continuation cursor is bound to normalized filters and ordering. | Immutable filter model, single SQL predicate with bound parameters, insertion-sequence snapshot, signed opaque cursor, and keyset seek. [VERIFIED: repository source] |
| SDKP-02 | Explicitly enabled capture stores bounded canonical serialized request/result only for later attempts; each record reports captured/disabled/skipped truthfully. | Invocation-start policy snapshot, one canonical serializer, all-or-nothing byte-limit decision, nullable captured fields and provenance state. [VERIFIED: repository source] |
</phase_requirements>

## Summary

Phase 15 already supplies the correct non-invasive observation seam: `AndroidDiscoveryClient.invoke()` takes a synchronized diagnostics-configuration snapshot before validation/recheck, and `AndroidInvocationBridge.finish()` calls exactly one terminal observer after its atomic terminal winner. The observer asynchronously writes through a private, fail-open Room store; diagnostics neither influence the returned outcome nor issue another dispatch. Phase 16 must extend that seam with an immutable *capture plan*, constructed at invocation start, rather than rereading mutable policy at completion. [VERIFIED: `AppFunctionSdk.kt`; VERIFIED: `AndroidInvocationBridge.kt`; VERIFIED: Phase 15 verification]

Persist only two explicitly canonical payload strings, request and successful result content, when the start-time policy enables capture and both serialized UTF-8 byte lengths are within one shared policy limit. Store neither when capture is disabled, serialization fails, a result payload does not exist, or either present serialized value exceeds the limit; use distinct `Disabled`, `Captured`, and `SafelySkipped` provenance. Never truncate and never serialize `InvocationOutcome` wholesale, because its failure variants contain catalog messages and local-rejection diagnostics that are outside the Phase 16 payload-content contract. [VERIFIED: `InvocationModels.kt`; VERIFIED: `PortableValues.kt`; VERIFIED: Phase 16 CONTEXT.md]

For deterministic filtered pagination, migrate the v1 Room table to v2 with an internal monotonically increasing insertion sequence. A first-page cursor fixes the maximum sequence visible to its sequence; subsequent pages use the same SQL filters plus `historySequence <= snapshotSequence` and a strict newest-first keyset seek `(terminalCompletedAtEpochMillis, recordId)`. Put normalized filters and snapshot/seek values in a versioned Base64URL token protected by a standard HMAC; reject decode, schema-version, MAC, or normalized-filter mismatch as a distinct `InvalidCursor` result. This prevents new rows from entering an existing sequence while retaining the established public order. [VERIFIED: `DiagnosticHistoryStorage.kt`; VERIFIED: `DiagnosticHistoryDatabase.kt`; CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**Primary recommendation:** Keep the Android-free public contract declarative; create an invocation-start `CapturePlan`, and let the private Room repository atomically map it to a v2 row and query it via parameterized filter/keyset SQL.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|---|---|---|---|
| Runtime capture-policy update and per-call snapshot | API / Backend | Database / Storage | Public client owns policy lifetime; its immutable snapshot controls one call only. [VERIFIED: `AppFunctionSdk.kt`] |
| Canonical request/result capture decision | API / Backend | Database / Storage | The Android invocation bridge owns portable request/result values before persistence. [VERIFIED: `AndroidInvocationBridge.kt`; VERIFIED: `PortableValues.kt`] |
| Payload storage and v1→v2 migration | Database / Storage | API / Backend | Room owns private durable rows and schema transition; public models remain Android-free. [VERIFIED: `DiagnosticHistoryDatabase.kt`; VERIFIED: `ApiBoundaryTest.kt`] |
| Filter normalization, cursor validation, viewport result | API / Backend | Database / Storage | Public API defines observable query semantics; Room executes only normalized bound predicates. [VERIFIED: `AppFunctionClient.kt`; CITED: https://developer.android.com/training/data-storage/room/accessing-data] |

## Project Constraints (from AGENTS.md)

- Support Android 16+ only; the Android module remains minSdk 36 and compileSdk 37. [VERIFIED: AGENTS.md; VERIFIED: `agent-sdk-android/build.gradle.kts`]
- Todo and invocation history must persist locally, so this SDK history migration must preserve existing rows. [VERIFIED: AGENTS.md]
- Existing Todo mutation identity is opaque and stable; diagnostic record IDs/cursors must not encode request identity. [VERIFIED: AGENTS.md; VERIFIED: Phase 15 CONTEXT.md]
- Due-date semantics and the external Agent are out of scope. [VERIFIED: AGENTS.md]
- Preserve the Android-free public SDK API and keep Room/Android internals out of `agent-sdk-api`. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: Phase 15 CONTEXT.md]
- Do not add expiry, clear/delete, health, retry, replay, fallback-target, Explorer, Todo, or Compose behavior. [VERIFIED: Phase 16 CONTEXT.md; VERIFIED: REQUIREMENTS.md]

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard |
|---|---:|---|---|
| Existing AndroidX Room | 2.8.4 | Private row migration, bound DAO queries, schema export/test support. | Already pinned and used by the v1 store; Room generates DAO access and supports incremental migrations. [VERIFIED: `gradle/libs.versions.toml`; CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |
| Existing Kotlin serialization | 1.8.1 | Serialize only portable request/result value types and public query contracts. | `PortableValue` and diagnostics models already use generated `@Serializable` serializers. [VERIFIED: `PortableValues.kt`; VERIFIED: `DiagnosticModels.kt`; CITED: https://kotlinlang.org/docs/serialization.html] |
| JDK cryptography (`Mac` + `HmacSHA256`) | JDK 17 | Authenticate opaque cursor bytes without a new dependency. | Use the standard provider API; do not implement a MAC algorithm. [ASSUMED] |

### Supporting

| Library | Version | Purpose | When to Use |
|---|---:|---|---|
| Existing `kotlinx-serialization-json` | 1.8.1 | Canonical JSON encoding implementation shared by capture/cursor codecs. | Add it to Android implementation scope only if the codec is placed in `agent-sdk-android`; it is already catalogued. [VERIFIED: `gradle/libs.versions.toml`; VERIFIED: `agent-sdk-api/build.gradle.kts`] |
| Existing Room testing artifact | 2.8.4 | Instrumented v1→v2 migration validation against exported schemas. | The Android module already declares it and exposes `schemas/` as androidTest assets. [VERIFIED: `agent-sdk-android/build.gradle.kts`; CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|---|---|---|
| Internal sequence snapshot + keyset cursor | Timestamp/UUID-only cursor | Reject: a timestamp/UUID boundary does not represent insertion visibility; late/new rows can enter an existing snapshot domain. [VERIFIED: Phase 16 CONTEXT.md; ASSUMED] |
| HMAC-authenticated opaque cursor | Plain Base64 JSON | Reject: encoding alone is reversible and does not detect a caller-modified snapshot or seek value. [ASSUMED] |
| Explicit manual Room `Migration(1, 2)` | AutoMigration | Reject for this change: rebuilding primary-key/index shape and backfilling a monotonic sequence is data transformation, so write/test the migration explicitly. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |

**Installation:** No new external package is required. Reuse the catalogued Room, serialization, and Room-testing dependencies; only change an existing module configuration if JSON moves into Android production code. [VERIFIED: `gradle/libs.versions.toml`; VERIFIED: `agent-sdk-android/build.gradle.kts`]

## Architecture Patterns

### System Architecture Diagram

```text
Host updateDiagnosticsConfiguration(policy)
        │ replaces future policy only
        ▼
AppFunctionClient.invoke(selection, arguments)
        │ snapshot immutable CapturePlan (enabled + shared byte limit)
        ▼
existing exact recheck ── rejects pre-dispatch ──► no record
        │ confirmed
        ▼
AndroidInvocationBridge atomic terminal winner
        │ request canonical JSON + terminal success result JSON
        │ all-or-nothing limit / safe failure decision
        ▼
fail-open DiagnosticHistoryStorage ──► Room v2 diagnostic_records
                                          │
Host diagnosticHistory(filter, cursor) ── normalize/validate cursor
                                          │ bound AND SQL + sequence snapshot + keyset seek
                                          ▼
                                   bounded viewport + next opaque cursor
```

### Recommended Project Structure

```text
agent-sdk-api/src/main/kotlin/.../api/
├── DiagnosticModels.kt        # public policy, filter, cursor/viewport result and provenance
└── AppFunctionClient.kt       # source-compatible default query/update methods
agent-sdk-android/src/main/kotlin/.../android/
├── AppFunctionSdk.kt          # snapshot CapturePlan and observer wiring
└── internal/
    ├── DiagnosticHistoryStorage.kt   # Room mapping, filters, capture row write/query
    ├── DiagnosticHistoryDatabase.kt  # v2 + MIGRATION_1_2
    └── DiagnosticCursorCodec.kt      # private canonical codec and HMAC validation
agent-sdk-android/schemas/.../2.json # generated Room v2 schema, committed
```

### Pattern 1: Start-time capture plan

**What:** Normalize `DiagnosticsConfiguration(captureEnabled, sharedPayloadByteLimit)` once at the first line of `invoke()` and construct a private immutable plan that includes pre-serialized request bytes/string when capture is enabled. At terminal completion, use that same plan to serialize the success result; do not read mutable configuration again. [VERIFIED: `AppFunctionSdk.kt`; VERIFIED: Phase 16 CONTEXT.md]

**When to use:** Every call that can reach the platform dispatch boundary. Pre-dispatch exits continue to create no record. [VERIFIED: Phase 15 CONTEXT.md; VERIFIED: `AppFunctionSdk.kt`]

**Example:**

```kotlin
// Repository pattern derived from the existing synchronized start snapshot.
val plan = synchronized(configurationLock) { diagnosticsConfiguration }.toCapturePlan(arguments)
// Pass `plan` through coordinator/bridge; terminal observer must consume this exact instance.
```

### Pattern 2: All-or-nothing bounded capture

**What:** Serialize the portable request object and successful portable result with one explicitly configured `Json` instance. Compare UTF-8 byte counts of each present serialized payload with the same limit before constructing the record. Any serialization exception, missing captureable result, or oversize value produces `SafelySkipped` and null payload columns; never write a prefix. [VERIFIED: `PortableValues.kt`; VERIFIED: `InvocationModels.kt`; VERIFIED: Phase 16 CONTEXT.md]

**When to use:** Only when the snapshot says capture is enabled. `Disabled` writes no payload values and is not an error. [VERIFIED: Phase 16 CONTEXT.md]

**Concrete discretion recommendation:** default 16 KiB and accept 1..256 KiB; normalize invalid/non-positive input to 16 KiB and clamp oversize input to 256 KiB. These numbers are a conservative implementation recommendation, not a locked product decision. [ASSUMED]

### Pattern 3: Filter-bound snapshot keyset query

**What:** Replace the Phase 15 raw viewport return with a serializable query-result sealed type: `Page(viewport, nextCursor)` or `InvalidCursor`. Keep the old single-argument history default method delegating to an empty-filter first page for source-compatible fakes, then add the filter/cursor overload. Normalize optional exact package/function, optional category, inclusive `start <= terminalCompletedAt <= end`, and normalized limit before cursor validation. First page captures `MAX(historySequence)` for the normalized filter domain. Later pages validate that cursor's filter fingerprint equals the request and select the next rows with all filters, `historySequence <= snapshotSequence`, and strict lexicographic “older than” predicate: `time < seekTime OR (time = seekTime AND recordId < seekRecordId)`. Order remains `time DESC, recordId DESC`. [VERIFIED: `AppFunctionClient.kt`; VERIFIED: `DiagnosticHistoryStorage.kt`; VERIFIED: Phase 16 CONTEXT.md]

**When to use:** Every paginated history query. Fetch `limit + 1` rows to compute `nextCursor` without a separate count query. [ASSUMED]

### Pattern 4: Explicit Room v1→v2 migration

**What:** Add nullable `requestPayloadJson`/`resultPayloadJson`, retain the existing envelope columns, and introduce a monotonic internal `historySequence` key (while keeping `recordId` unique). Use a manual migration that recreates/copies the table as needed, assigns each legacy row a deterministic unique sequence, then creates the v2 indexes. Register `MIGRATION_1_2`; do not configure destructive fallback. Commit the generated v2 schema. [VERIFIED: `DiagnosticHistoryDatabase.kt`; CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

**Important:** Copying v1 rows must preserve every envelope value exactly and assign sequences deterministically; `rowid` can be read during migration because v1 has a TEXT primary key, but whether to use it is an implementation detail that requires a migration test. [VERIFIED: `DiagnosticHistoryStorage.kt`; ASSUMED]

### Anti-Patterns to Avoid

- **Serialize the whole `InvocationOutcome`:** provider/system catalog messages and local validation diagnostics then become payload retention by convenience. Capture only the documented portable request and successful result content. [VERIFIED: `InvocationModels.kt`]
- **Read runtime policy from the terminal callback:** an update races an in-flight call and violates D-01. [VERIFIED: Phase 16 CONTEXT.md]
- **Cursor as offset:** inserts between pages cause duplicates/skips and cannot uphold D-04. [ASSUMED]
- **Cursor as unsigned encoded JSON:** callers can mutate a valid snapshot/seek payload instead of receiving invalid-cursor handling. [ASSUMED]
- **`fallbackToDestructiveMigration`:** Room can delete existing diagnostic rows if a migration path is missing, contradicting no-delete durable history. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---|---|---|---|
| SQLite migration/schema verification | file/JSON migration or destructive rebuild | Room manual `Migration(1, 2)` + exported schemas + `MigrationTestHelper` | Room validates the schema; tests must separately verify preserved rows. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions] |
| Cursor integrity | ad-hoc checksum/XOR | JDK `Mac` HMAC-SHA256 | Standard cryptographic MAC detects accidental or hostile cursor alteration. [ASSUMED] |
| Pagination correctness | `OFFSET` paging | SQL keyset pagination over fixed snapshot/seek state | Offset shifts when concurrent rows arrive. [ASSUMED] |
| Payload “serialization” | `toString()` or Android transport documents | one explicit kotlinx JSON codec over portable serializable models | `toString()` is not a compatible persistence format and may change/disclose implementation data. [VERIFIED: `PortableValues.kt`; CITED: https://kotlinlang.org/docs/serialization.html] |

**Key insight:** Capture policy and cursor semantics are public behavior, but payload values, Room entities, database keys, and token representation remain internal. Keep that seam sharp so public models can evolve compatibly without leaking Android/Room dependencies. [VERIFIED: `ApiBoundaryTest.kt`; VERIFIED: Phase 16 CONTEXT.md]

## Common Pitfalls

### Pitfall 1: Policy update affects an in-flight call

**What goes wrong:** A request begins under disabled policy, policy is enabled while the platform awaits a callback, and the completion writes payloads.  
**Why it happens:** Completion consults the mutable configuration instead of an invocation-start snapshot.  
**How to avoid:** Pass a `CapturePlan` formed before selection validation/recheck across coordinator and bridge to the sole terminal observer.  
**Warning signs:** A deterministic test that pauses the callback reports `Captured` for the first call instead of `Disabled`. [VERIFIED: `AppFunctionSdk.kt`; VERIFIED: Phase 15 verification]

### Pitfall 2: Partial capture or misleading provenance

**What goes wrong:** One oversized request/result is stored, truncated, or paired with a `Captured` state.  
**Why it happens:** Limits are applied per column after writing or after one serialization succeeds.  
**How to avoid:** Build both candidate byte arrays first, check each against the same snapshot limit, then write both or neither in one record mapping. `Captured` requires both captureable values to have been stored.  
**Warning signs:** A row has one non-null payload column, a prefix string, or `Captured` plus a null payload. [VERIFIED: Phase 16 CONTEXT.md; ASSUMED]

### Pitfall 3: New records leak into an old cursor sequence

**What goes wrong:** A later insertion with a clock-skewed old timestamp meets the cursor's time predicate and appears on a later page.  
**Why it happens:** A snapshot is only a timestamp/UUID order boundary, not an insertion-visibility boundary.  
**How to avoid:** Add internal monotonic sequence, freeze its maximum on page one, and require `historySequence <= snapshotSequence` on every page.  
**Warning signs:** Insert after page one and assert that no page obtained with the original cursor includes it, even if its terminal time is older. [ASSUMED]

### Pitfall 4: Filter mismatch silently restarts or shifts a sequence

**What goes wrong:** A host changes `packageName`, outcome, or a normalized time/limit and receives a plausible next page.  
**Why it happens:** Cursor comparison uses raw request values, omits one field, or replaces mismatched cursor state with new filters.  
**How to avoid:** Canonicalize every filter (including inclusive bounds and ordering version), store its exact fingerprint inside the signed token, and return the dedicated invalid-cursor branch on mismatch.  
**Warning signs:** Tests can reuse a valid cursor with any one changed field without error. [VERIFIED: Phase 16 CONTEXT.md; ASSUMED]

### Pitfall 5: Migration passes schema but loses data

**What goes wrong:** Room opens v2 but legacy envelope rows, UUID ordering, or state are corrupted.  
**Why it happens:** `MigrationTestHelper` validates schema shape, not semantic row preservation.  
**How to avoid:** Create a v1 database from exported schema, insert all representative envelope states, migrate, then assert values, deterministic legacy sequence assignment, and v2 querying.  
**Warning signs:** Tests only call `runMigrationsAndValidate()` with no post-migration query. [CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Code Examples

### Inclusive AND filter and fixed snapshot keyset SQL

```sql
SELECT * FROM diagnostic_records
WHERE (:packageName IS NULL OR packageName = :packageName)
  AND (:functionId IS NULL OR functionId = :functionId)
  AND (:outcomeCategory IS NULL OR outcomeCategory = :outcomeCategory)
  AND (:startMillis IS NULL OR terminalCompletedAtEpochMillis >= :startMillis)
  AND (:endMillis IS NULL OR terminalCompletedAtEpochMillis <= :endMillis)
  AND historySequence <= :snapshotSequence
  AND (:seekTime IS NULL
       OR terminalCompletedAtEpochMillis < :seekTime
       OR (terminalCompletedAtEpochMillis = :seekTime AND recordId < :seekRecordId))
ORDER BY terminalCompletedAtEpochMillis DESC, recordId DESC
LIMIT :limitPlusOne
```

Use DAO-bound parameters; do not concatenate caller filter text into SQL. Room DAO implementations are generated from `@Dao` declarations. [CITED: https://developer.android.com/training/data-storage/room/accessing-data]

### Capture decision invariant

```kotlin
val captured = policy.captureEnabled && requestJson != null && resultJson != null &&
    requestJson.toByteArray(Charsets.UTF_8).size <= policy.sharedPayloadByteLimit &&
    resultJson.toByteArray(Charsets.UTF_8).size <= policy.sharedPayloadByteLimit

val provenance = when {
    !policy.captureEnabled -> CaptureProvenance.Disabled
    captured -> CaptureProvenance.Captured
    else -> CaptureProvenance.SafelySkipped
}
val storedRequest = requestJson.takeIf { captured }
val storedResult = resultJson.takeIf { captured }
```

The planner must make the null-result semantics explicit: treat a terminal outcome without a portable successful result as `SafelySkipped` rather than persisting only request content. This satisfies D-02’s all-or-nothing policy and avoids serializing error text. [VERIFIED: Phase 16 CONTEXT.md; VERIFIED: `InvocationModels.kt`; ASSUMED]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|---|---|---|---|
| Phase 15 only `Disabled` capture provenance and unfiltered newest-first list | Phase 16 three-state provenance plus bounded payloads/filter/cursor model | Phase 16 | Requires serialized contract, v2 schema, and observable snapshot tests. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: Phase 16 CONTEXT.md] |
| Room v1 `recordId` primary key and timestamp/ID order | v2 internal monotonic insertion sequence plus existing public sort key | Phase 16 | Enables a retained pagination snapshot without changing public record identity/order. [VERIFIED: `DiagnosticHistoryStorage.kt`; ASSUMED] |

**Deprecated/outdated:** Phase 15’s `DiagnosticsConfiguration(captureProvenance = Disabled)` shape is superseded by explicit enabled/limit policy; preserve its default behavior through source-compatible defaults where feasible. [VERIFIED: `DiagnosticModels.kt`; VERIFIED: Phase 16 CONTEXT.md]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|---|---|---|
| A1 | HMAC-SHA256 with a locally persisted private key is the appropriate concrete cursor-integrity mechanism. | Standard Stack / Cursor pattern | Medium; planner may need a different non-forgeable opaque-token mechanism. |
| A2 | Default 16 KiB and maximum 256 KiB are suitable bounded payload limits. | Capture pattern | Medium; users may need another operational budget. |
| A3 | Capturing only request plus successful result, and treating terminal non-success as safely skipped, is the intended all-or-nothing interpretation. | Capture pattern | High; this is a privacy/API semantic that should be explicitly asserted in implementation tests. |
| A4 | A monotonic Room insertion sequence is required to protect a cursor sequence from later rows under clock skew. | Pagination pattern | Low; another durable insertion-visibility marker could meet the same contract. |
| A5 | Keyset query should over-fetch one row for next-cursor detection. | Pagination pattern | Low; a count/existence query is a valid but less direct alternative. |

## Open Questions

1. **Payload taxonomy for non-success terminal outcomes**
   - What we know: The locked decision requires all-or-nothing serialized request/result capture, while `InvocationOutcome` includes catalog messages/diagnostics that must not be accidentally retained. [VERIFIED: Phase 16 CONTEXT.md; VERIFIED: `InvocationModels.kt`]
   - What's unclear: Whether any non-success outcome has a defined result payload that is allowed to persist.
   - Recommendation: Implement and test `SafelySkipped` with both columns null for any non-success terminal outcome; do not serialize full `InvocationOutcome`. [ASSUMED]

2. **Concrete bounded-limit values**
   - What we know: The policy needs caller configuration and one shared bound; no values are locked. [VERIFIED: Phase 16 CONTEXT.md]
   - What's unclear: Product’s preferred default and ceiling.
   - Recommendation: Use 16 KiB default / 256 KiB maximum unless the planner’s human checkpoint chooses different values. [ASSUMED]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|---|---|---:|---|---|
| JDK / Gradle wrapper | Android compilation/tests | ✓ JDK detected | JDK 17 project baseline | — [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: AGENTS.md] |
| Room/KSP/Room testing | v2 migration and tests | ✓ catalogued | 2.8.4 / 2.3.4 | — [VERIFIED: `gradle/libs.versions.toml`; VERIFIED: `agent-sdk-android/build.gradle.kts`] |
| API 36+ emulator/device | instrumented migration and actual Room reopen evidence | ✗ confirmed target not attached | attached prior device was API 35 | Run unit/Robolectric first; API 36+ device remains required for acceptance. [VERIFIED: Phase 15 verification] |

**Missing dependencies with no fallback:** API 36+ device/emulator for final instrumented migration/reopen acceptance. [VERIFIED: Phase 15 verification]

**Missing dependencies with fallback:** None for source/unit validation. [VERIFIED: repository source]

## Validation Architecture

### Test Framework

| Property | Value |
|---|---|
| Framework | JUnit 4, Robolectric API 36, coroutines-test; AndroidJUnit4 + Room testing for migration/reopen. [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: existing test sources] |
| Config file | Module Gradle scripts; `schemas/` is an androidTest asset and KSP schema location is configured. [VERIFIED: `agent-sdk-android/build.gradle.kts`] |
| Quick run command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|---|---|---|---|---|
| SDKP-02 | Disabled/captured/safely-skipped truth table; shared exact byte boundary; no truncation/no error message capture. | API + Robolectric unit | `:agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 |
| SDKP-02 | Update while call A awaits terminal callback; A retains old policy and call B uses new policy. | Robolectric bridge integration | `:agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*'` | ❌ Wave 0 |
| SDKH-02 | Exact AND filters, inclusive start/end, newest-first tie order, limit normalization. | API + Room storage unit | `:agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 |
| SDKH-02 | Cursor rejects malformed/tampered/version/filter mismatch and excludes post-snapshot insert. | Robolectric Room integration | `:agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*'` | ❌ Wave 0 |
| SDKH-02, SDKP-02 | v1 rows migrate without loss and v2 new rows/reopen preserve payload/provenance. | AndroidJUnit4 migration/reopen | `:agent-sdk-android:connectedDebugAndroidTest` | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Per wave merge:** same plus the focused migration/device suite when an API 36+ target is attached.
- **Phase gate:** Full suite green before `$gsd-verify-work`; report API 36+ device absence as an unresolved acceptance risk, not a pass. [VERIFIED: Phase 15 verification]

### Wave 0 Gaps

- [ ] Extend API model tests for serializable policy/filter/viewport/cursor result and source-compatible fake defaults.
- [ ] Add deterministic capture-policy snapshot integration test using `TestInvocationPlatform` callback control.
- [ ] Add Room filter/keyset/cursor tests including post-snapshot insert with an older terminal timestamp.
- [ ] Add AndroidJUnit4 `MigrationTestHelper` v1→v2 test that verifies both schema and preserved rows; current `DiagnosticHistoryPersistenceTest` only tests fresh v1 reopen. [VERIFIED: `DiagnosticHistoryPersistenceTest.kt`; CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---|---|---|
| V2 Authentication | No | Host authorization remains outside this SDK phase. [VERIFIED: Phase 15 RESEARCH.md; VERIFIED: Phase 16 CONTEXT.md] |
| V3 Session Management | No | Cursor is a pagination token, not an authentication/session token. [ASSUMED] |
| V4 Access Control | Yes | Keep Room storage/cursor secret internal; expose only Android-free diagnostics contracts. [VERIFIED: `ApiBoundaryTest.kt`] |
| V5 Input Validation | Yes | Normalize filters/limits, validate time range, decode/version/MAC-check cursors, and use Room-bound parameters. [VERIFIED: Phase 16 CONTEXT.md; CITED: https://developer.android.com/training/data-storage/room/accessing-data] |
| V6 Cryptography | Yes | Use JDK HMAC for cursor integrity; do not implement custom cryptography. [ASSUMED] |

### Known Threat Patterns for Android SDK diagnostics

| Pattern | STRIDE | Standard Mitigation |
|---|---|---|
| Default payload disclosure | Information disclosure | `captureEnabled=false` by default; only two allowed payload columns after explicit snapshot policy. [VERIFIED: Phase 16 CONTEXT.md] |
| Oversize payload becomes partial sensitive retention | Information disclosure | Shared limit evaluated before persistence; neither value is written and provenance is `SafelySkipped`. [VERIFIED: Phase 16 CONTEXT.md] |
| Cursor alteration/changed filters | Tampering | Authenticated versioned token plus exact normalized-filter match → distinct invalid cursor result. [VERIFIED: Phase 16 CONTEXT.md; ASSUMED] |
| Storage/serialization failure changes invocation | Denial of service | Preserve Phase 15 fail-open observer; failures produce no retry/replay/health signal. [VERIFIED: Phase 16 CONTEXT.md; VERIFIED: `AndroidInvocationBridge.kt`] |

## Sources

### Primary (HIGH confidence)

- [Android Room migration guide](https://developer.android.com/training/data-storage/room/migrating-db-versions) — schema export/version control, manual migrations, migration testing, and destructive-fallback consequences.
- [Android Room DAO guide](https://developer.android.com/training/data-storage/room/accessing-data) — generated DAO/query and insert boundaries.
- [Kotlin serialization documentation](https://kotlinlang.org/docs/serialization.html) — supported generated serialization framework.
- Repository: `DiagnosticModels.kt`, `AppFunctionClient.kt`, `AppFunctionSdk.kt`, `AndroidInvocationBridge.kt`, `DiagnosticHistoryStorage.kt`, `DiagnosticHistoryDatabase.kt`, existing storage/persistence tests, and Phase 15 verification.

### Secondary (MEDIUM confidence)

- Context7 research-plan entries for Room migration/DAO and Kotlin serialization; cache persistence was unavailable because this sandbox cannot write the global GSD research cache. [VERIFIED: research seam execution]

### Tertiary (LOW confidence)

- Concrete payload bounds, HMAC cursor storage/key lifecycle, and success-only payload taxonomy are assumptions explicitly listed above.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all components already exist in the project and Room/Kotlin documentation was checked.
- Architecture: HIGH — policy snapshot, terminal observer, Room v1 schema, and source isolation are verified in current implementation.
- Pitfalls: MEDIUM — migration/no-destructive behavior is official; HMAC/keyset/clock-skew implications are explicit engineering assumptions requiring test proof.

**Research date:** 2026-07-31  
**Valid until:** 2026-08-30
