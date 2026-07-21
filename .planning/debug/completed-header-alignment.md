---
status: diagnosed
trigger: "The Completed section header is not aligned with other section headers"
created: 2026-07-21T17:03:23+0800
updated: 2026-07-21T17:14:30+0800
---

## Current Focus

hypothesis: Confirmed — `TextButton`'s implicit 12dp start content padding shifts the Completed label right relative to direct pending-header `Text` children of the same LazyColumn.
test: Complete. Static modifier tracing, resolved dependency source, and live pixel measurement all agree.
expecting: Satisfied. At 420 dpi, 12dp resolves to 31.5px and the observed left-edge delta is 32px after pixel rounding.
next_action: Return the diagnosis to the UAT orchestrator; do not change application code in diagnose-only mode.

## Symptoms

expected: The Completed section header is aligned with the other Todo section headers during the exact-ID management flow.
actual: The Completed section header is not aligned with other section headers.
errors: None reported.
reproduction: Test 1 in `.planning/phases/02-manage-by-stable-id/02-UAT.md`; launch the installed Todo app, create/complete items so date groups and Completed group are visible, then compare their horizontal header alignment.
started: Discovered during Phase 2 UAT on 2026-07-21.

## Eliminated

- hypothesis: The headers are offset because they use different typography or glyph metrics.
  evidence: Both project paths explicitly use `MaterialTheme.typography.labelLarge` (`TodoScreen.kt:337` and `TodoScreen.kt:362`), and UI Automator reports the same 43px text-node height for ordinary and Completed labels; the left-edge shift instead equals the button padding.
  timestamp: 2026-07-21T17:14:30+0800

- hypothesis: The Completed entry receives a different LazyColumn content inset or list container alignment.
  evidence: Both entries are emitted by the same `items(entries)` block under one `LazyColumn` with one 16dp horizontal `contentPadding` (`TodoScreen.kt:325-334`). Live bounds show the Completed button itself starts at x=42px, exactly where ordinary header text starts; only the text inside the button starts at x=74px.
  timestamp: 2026-07-21T17:14:30+0800

## Evidence

- timestamp: 2026-07-21T17:05:10+0800
  checked: Phase 2 UAT and project state
  found: UAT records one reproducible cosmetic alignment issue in Test 1, with no error or functional mutation failure; the project intentionally renders pending and Completed entries from one flattened stable-key list.
  implication: The defect is confined to presentation geometry, not stable-ID mutation state or grouping data.

- timestamp: 2026-07-21T17:05:10+0800
  checked: Debug knowledge base and source symbol search
  found: No knowledge base exists; ordinary and Completed list entries are both rendered in `TodoScreen.kt`, while existing instrumented tests assert visibility and behavior but no positional alignment.
  implication: Compare the two composition paths directly and inspect whether the test suite leaves this geometry unguarded.

- timestamp: 2026-07-21T17:08:20+0800
  checked: Complete `TodoScreen.kt`
  found: `LazyColumn` supplies a common 16dp horizontal content inset. Pending headers render as direct `Text` children with only top/bottom padding, while Completed renders as a full-width `TextButton` containing a full-width `Text` and does not override `contentPadding`.
  implication: Only the Completed path can acquire an additional implicit start inset from the Material button container.

- timestamp: 2026-07-21T17:08:20+0800
  checked: Complete `TodoScreenTest.kt` and `TodoManagementScreenTest.kt`
  found: Tests cover group order, visibility, expansion, stable-ID mutations, and the responsive container; none compares header horizontal bounds or asserts a shared alignment contract.
  implication: Existing tests can pass while the Completed label is horizontally offset.

- timestamp: 2026-07-21T17:11:45+0800
  checked: Material 3 1.4.0 `Button.kt` source from the resolved Gradle dependency
  found: `TextButton` defaults `contentPadding` to `ButtonDefaults.TextButtonContentPadding`; that padding is defined with 12dp start and 12dp end, and `Button` applies it to the internal Row.
  implication: Because `TodoScreen` does not pass `contentPadding`, the Completed label necessarily receives an extra 12dp start inset.

- timestamp: 2026-07-21T17:11:45+0800
  checked: Live UI Automator hierarchy on `emulator-5554`
  found: `Overdue` and `Upcoming` text both begin at x=42px, while `Completed (1)` begins at x=74px inside a button whose left edge is x=42px. The measured label delta is exactly 32px.
  implication: Runtime behavior directly matches the implicit button-padding mechanism; this is not merely a static-code inference.

- timestamp: 2026-07-21T17:14:30+0800
  checked: Exact project line paths and emulator density
  found: The common LazyColumn inset is 16dp at `TodoScreen.kt:330`; pending header Text has vertical-only padding at lines 335-339; Completed uses `TextButton` without a `contentPadding` override at lines 346-355 and a full-width Text at lines 356-363. Emulator density is 420dpi (2.625 px/dp), so Material's 12dp default becomes 31.5px, rounding to the observed 32px delta.
  implication: The mechanism is quantitatively confirmed and falsifiable: neutralizing only the TextButton start content padding would align both label left edges while retaining the shared list inset.

- timestamp: 2026-07-21T17:14:30+0800
  checked: Relevant UI-test assertions
  found: `TodoManagementScreenTest` asserts Completed visibility/click behavior at lines 57-64 and 85-106, while `TodoScreenTest.assertVerticalOrder` compares only `top` coordinates at lines 130-136. No test compares `boundsInRoot.left` for ordinary and Completed labels.
  implication: The regression is not detected by existing behavioral and vertical-order coverage; a horizontal-bounds assertion is the appropriate regression guard.

## Resolution

root_cause: The ordinary date-section headers are direct `Text` children whose only item-local padding is vertical, but the Completed header is wrapped in Material 3 `TextButton` without overriding `contentPadding`. Material 3 1.4.0 therefore adds its default 12dp start padding inside the button, shifting only `Completed (n)` right by 12dp. On the 420dpi emulator this is the observed 32px difference (ordinary x=42px, Completed x=74px).
fix: Not applied in diagnose-only mode. Preserve the full-row 48dp clickable semantics, but make the Completed label's visual start edge use the same inset as ordinary headers by explicitly controlling the button's internal content padding or restructuring the clickable container; add an instrumented bounds assertion comparing `Completed (n)` and a pending header's `boundsInRoot.left`.
verification: Root cause confirmed through complete source-path comparison, resolved Material 3 dependency source, and live UI Automator bounds at the installed app's actual 420dpi density.
files_changed: []
