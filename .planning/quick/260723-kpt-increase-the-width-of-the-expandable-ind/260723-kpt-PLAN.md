---
phase: quick
plan: 260723-kpt
type: execute
wave: 1
depends_on: []
files_modified:
  - app/src/main/java/io/github/ole/todo/ui/ContractReference.kt
  - app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt
autonomous: true
requirements: [QUICK-260723-KPT]
must_haves:
  truths:
    - "Every Contract card shows a visibly wider trailing expansion indicator in both collapsed and expanded states."
    - "The indicator remains centered beside the function name without crowding or clipping the title."
    - "Tapping within the indicator bounds still toggles the containing Contract card, while the card remains the single accessible expansion control."
    - "Collapsed/expanded state descriptions and the complete Contract content remain unchanged."
  artifacts:
    - path: "app/src/main/java/io/github/ole/todo/ui/ContractReference.kt"
      provides: "A controlled-width visual expansion indicator shared by every Contract card"
      contains: "contract_expand_indicator_"
    - path: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt"
      provides: "Connected Compose regression coverage for indicator geometry and toggle behavior"
  key_links:
    - from: "app/src/main/java/io/github/ole/todo/ui/ContractReference.kt"
      to: "ContractCard"
      via: "The indicator receives the card's expanded state and is rendered in the trailing header slot"
      pattern: "ExpansionIndicator"
    - from: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt"
      to: "app/src/main/java/io/github/ole/todo/ui/ContractReference.kt"
      via: "Stable unmerged-tree indicator tag and measured Compose bounds"
      pattern: "contract_expand_indicator_"
---

<objective>
Increase the visible width of the expansion indicator on every Contract-list card without changing the card's content, state semantics, or interaction model.

Purpose: Make the collapsed/expanded affordance easier to see while retaining the established whole-card toggle behavior and accessible state announcement.
Output: A controlled-width Compose chevron and a focused connected regression test for its geometry and touch behavior.
</objective>

<execution_context>
@/Users/lxing/.codex/gsd-core/workflows/execute-plan.md
@/Users/lxing/.codex/gsd-core/templates/summary.md
</execution_context>

<context>
@AGENTS.md
@.planning/STATE.md
@.planning/PROJECT.md
@app/src/main/java/io/github/ole/todo/ui/ContractReference.kt
@app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt

<interfaces>
Existing Contract-list behavior:

- `ContractReference` renders the fixed `TodoFunctionContract.functions` catalog as one full-width clickable `Card` per function.
- `ContractCard` owns expansion through `Card(onClick = onToggle)` and exposes localized `Collapsed` or `Expanded` text through the card's `stateDescription`.
- The trailing indicator is currently a `Text` containing `⌄` or `⌃` at `titleLarge`; its intrinsic glyph width is uncontrolled and visually narrow.
- The function name already uses `Modifier.weight(1f)` and the header `Row` uses 12dp spacing, so a fixed-width trailing indicator can grow without changing the card or catalog structure.
- `DiagnosticsScreenTest.contractRendersExactlySixCollapsedSharedDescriptorsAndCompleteExpansions` already proves all six cards expose their complete shared descriptors after a card click, but it does not identify or measure the trailing indicator.
- Compose UI test support is already configured for connected Android tests; no dependency or Gradle change is required.
</interfaces>
</context>

<tasks>

<task type="auto" tdd="true">
  <name>Task 1: Widen the Contract expansion indicator and lock its interaction contract</name>
  <files>app/src/main/java/io/github/ole/todo/ui/ContractReference.kt, app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt</files>
  <behavior>
    - Test 1: A collapsed Contract card exposes a displayed trailing indicator with an exact 32dp width and 24dp height.
    - Test 2: Touching the center of the indicator bounds expands the containing card, reveals its signature, and retains the same 32dp by 24dp indicator bounds in the expanded state.
    - Test 3: The containing card remains the accessible control with collapsed/expanded state description; the visual indicator does not introduce a duplicate click action or content description.
  </behavior>
  <action>First extend `DiagnosticsScreenTest` with a focused test that opens the Contract tab, scrolls the first catalog card into view, locates a stable `contract_expand_indicator_${function.name}` tag in the unmerged tree, and establishes RED by requiring `assertWidthIsEqualTo(32.dp)` and `assertHeightIsEqualTo(24.dp)`. Use `performTouchInput` to tap the center of those bounds and prove the parent card expands by checking its existing signature tag and state transition; repeat the geometry assertions after expansion. Keep the existing complete six-card expansion test intact.

Then replace the trailing `Text` glyph in `ContractCard` with a small private `ExpansionIndicator(expanded, modifier)` composable. Render a visual-only chevron on a `Canvas` whose layout is exactly 32dp wide by 24dp high, with symmetric line segments spanning the available width inside a small stroke-safe inset, a rounded stroke cap, and color derived from `MaterialTheme.colorScheme.onSurfaceVariant`. Point the chevron down when collapsed and up when expanded. Attach the stable per-function test tag at the call site, center the canvas in the existing trailing header slot, and keep the existing 12dp row spacing and weighted title.

Do not add an independent `clickable`, `contentDescription`, or expansion `stateDescription` to the indicator: the full `Card` must remain the single touch and accessibility target, including taps landing inside the indicator bounds. Preserve the card's localized state description, `onToggle` ownership, function name/purpose layout, catalog ordering, expansion content, scrolling, colors, and typography. Do not add Material Icons or another dependency for this two-line visual.</action>
  <verify>
    <automated>./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest &amp;&amp; ./gradlew :app:assembleDebug &amp;&amp; git diff --check</automated>
  </verify>
  <done>All Contract cards use a centered 32dp-wide by 24dp-high chevron that clearly distinguishes collapsed and expanded states; tapping the indicator area toggles through the containing card; no duplicate accessibility action is introduced; the focused connected regression, existing Diagnostics suite, debug build, and diff hygiene check pass.</done>
</task>

</tasks>

<threat_model>
## Trust Boundaries

| Boundary | Description |
|----------|-------------|
| User touch → clickable Contract card | Pointer input landing on the visual indicator must continue to resolve to the card's existing expansion action. |
| Contract card semantics → accessibility service | The card must remain one coherent control with one localized expansion state rather than exposing a duplicate decorative action. |

## STRIDE Threat Register

| Threat ID | Category | Component | Severity | Disposition | Mitigation Plan |
|-----------|----------|-----------|----------|-------------|-----------------|
| T-quick-kpt-01 | Denial of Service | Contract-card trailing indicator | low | mitigate | Keep the visual indicator free of pointer handlers and prove a touch at its center still expands the parent card. |
| T-quick-kpt-02 | Spoofing | Contract-card accessibility semantics | low | mitigate | Retain the card-owned state description and omit a separate indicator content description or click action so assistive technology encounters one truthful control. |
| T-quick-kpt-03 | Tampering | Shared App Function contract presentation | low | accept | The change is confined to the decorative indicator and its UI regression; catalog data, ordering, purpose text, signatures, parameters, results, errors, rules, and examples remain untouched. |
</threat_model>

<verification>
Run the connected Diagnostics Compose suite on the configured Android 16/API 36 device, build the debug APK, and check repository hygiene:

- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest`
- `./gradlew :app:assembleDebug`
- `git diff --check`

Visually inspect the Contract tab in collapsed and expanded states: the chevron should be clearly wider than the previous text glyph, centered at the trailing edge, unclipped, and visually balanced next to both short and long function names.
</verification>

<success_criteria>
- Each Contract card's trailing chevron occupies an exact 32dp by 24dp visual box in both states.
- The collapsed chevron points down and the expanded chevron points up with symmetric, rounded strokes.
- A tap within the indicator box toggles the full card; no separate indicator click semantics are exposed.
- Existing localized collapsed/expanded state descriptions and all shared contract content remain intact.
- The connected Diagnostics test class, debug APK build, and `git diff --check` pass without new dependencies.
</success_criteria>

<source_audit>
SOURCE | ID | Feature/Requirement | Plan | Status | Notes
--- | --- | --- | --- | --- | ---
GOAL | QUICK-260723-KPT | Increase the width of the expandable indicator icon in the Contract list | 260723-kpt | COVERED | The task replaces the uncontrolled narrow glyph with a measured 32dp-wide chevron and verifies its bounds in both states.
REQ | — | No ROADMAP requirement is assigned to this ad-hoc quick task | — | EXCLUDED | Quick work is outside the completed milestone phase requirements.
RESEARCH | — | No research phase requested | — | EXCLUDED | Level 0: the change uses existing Compose drawing and test APIs and adds no external dependency.
CONTEXT | — | No quick-task CONTEXT.md or locked D-XX decisions exist | — | EXCLUDED | The direct request and existing Contract-card interaction define the complete scope.
</source_audit>

<output>
Create `.planning/quick/260723-kpt-increase-the-width-of-the-expandable-ind/260723-kpt-SUMMARY.md` with `status: complete` when implementation finishes.
</output>
