---
status: resolved
trigger: "Landscape History, Review invocation, and Invocation result content is clipped by the navigation bar"
created: 2026-07-28
updated: 2026-07-28
---

# Landscape navigation-bar clipping

## Symptoms

- Expected: all content and actions remain reachable in landscape.
- Actual: History, Review invocation, and Invocation result can be clipped by the navigation bar.
- Reproduction: rotate the Explorer to landscape and open each affected destination.

## Current Focus

- hypothesis: edge-to-edge destination roots do not consistently consume safe drawing insets.
- test: apply `safeDrawingPadding()` at each affected destination root and run UI tests.
- expecting: content is measured inside the safe drawing region, including landscape side navigation bars.
- next_action: none — landscape verification passed.

## Evidence

- timestamp: 2026-07-28 — focused destination tests passed after the inset fix.
- timestamp: 2026-07-28 — full Explorer unit test suite passed.
- timestamp: 2026-07-28 — debug APK assembled successfully.
- timestamp: 2026-07-28 — regenerated unsigned APKs were staged and platform-signed through the authorized AOSP builder.
- timestamp: 2026-07-28 — platform-signed APK installed with `adb install -r` success; existing app data was preserved.
- timestamp: 2026-07-28 — user verified the complete extended matrix, including the three affected landscape destinations, as PASS.

## Resolution

- root_cause: affected edge-to-edge roots did not apply a consistent safe drawing boundary.
- fix: apply `safeDrawingPadding()` to History, Review Scaffold, and Outcome Surface roots.
- verification: automated tests, signed deployment, and manual landscape verification pass.
- files_changed: three destination composables and this debug evidence.
