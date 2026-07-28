# VERI-06 Evidence

Status: platform-signed deployment complete; landscape matrix recheck pending

The manual matrix reported one failure: in landscape, the History, Review invocation, and Invocation result destinations could draw beneath the navigation bar. The shared edge-to-edge activity now applies `safeDrawingPadding()` at each affected destination root:

- `history/HistoryScreen.kt`
- `invocation/InvocationReviewScreen.kt`
- `invocation/InvocationOutcomeScreen.kt`

Verification completed:

- Focused History, Review, and Outcome Compose tests: PASS.
- Full `./gradlew :explorer:testDebugUnitTest --no-daemon`: PASS.
- `./gradlew :explorer:assembleDebug --no-daemon`: PASS.
- Source commit: `5a56109`.
- Regenerated unsigned Explorer SHA-256: `298e50bbfda86e7425e31c3712aab8158c3f627962eb2958891bdced48dbb59e`.
- Regenerated unsigned smoke-provider SHA-256: `7b46cc44d827fb2da3b1b6e087f638d372555a771871f4e14911acf926c3987f`.
- AOSP platform-signed Explorer SHA-256: `386b2629fb61c658880f2a8ebfbe116b8dd3b670a52cc35595fdf9141f9e9505`.
- Deployment target: `emulator-5554`, API 36, `sdk_phone64_arm64-bp4a-userdebug`.
- `adb install -r` result: `Success`; existing persisted history was retained.

The platform-signed artifact is now installed. The remaining action is the manual landscape pass through History, Review invocation, and Invocation result to turn the reported item 4 into a device-level PASS.
