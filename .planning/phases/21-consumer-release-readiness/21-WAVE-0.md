# Phase 21 Wave 0: Resolved Consumer Artifact Route

This record is generated from the checked-in proof route and is updated only after the probe is green.

- Exact ABI check task: `:agent-sdk-api:checkLegacyAbi`
- Exact ABI update task: `:agent-sdk-api:updateLegacyAbi`
- ABI update procedure: review the generated API diff and update `docs/sdk-v2.3-migration.md` before intentionally running the update task.
- Isolated consumer probe command: `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe`
- Selected staging route: fixture-owned local Maven repository at `agent-sdk-host-fixture/build/phase21-artifact-repository`, populated only from `agent-sdk-api.jar` and the minified `agent-sdk-android-release.aar` with generated POM metadata.
- Inspected AAR evidence: `agent-sdk-android/build/outputs/aar/agent-sdk-android-release.aar` is the release-minified Android SDK artifact resolved by the independent API-36 Robolectric consumer.
- Isolated consumer probe result: PASS

The probe has no SDK `project(...)` dependency, SDK test-support edge, or SDK internal-package import. It checks the staged API and Android coordinates resolve from the fixture-owned repository, then constructs the public SDK facade and observes the disabled diagnostic workflow.
