# VERI-06 Evidence

Status: implementation fixed; device recheck pending

The manual matrix reported one failure: in landscape, the History, Review invocation, and Invocation result destinations could draw beneath the navigation bar. The shared edge-to-edge activity now applies `safeDrawingPadding()` at each affected destination root:

- `history/HistoryScreen.kt`
- `invocation/InvocationReviewScreen.kt`
- `invocation/InvocationOutcomeScreen.kt`

Verification completed:

- Focused History, Review, and Outcome Compose tests: PASS.
- Full `./gradlew :explorer:testDebugUnitTest --no-daemon`: PASS.
- `./gradlew :explorer:assembleDebug --no-daemon`: PASS.

Device recheck is still required on the AOSP-signed installed Explorer. The locally built debug APK could not replace that installation because its signing key differs; uninstalling would erase the persisted verification history.

