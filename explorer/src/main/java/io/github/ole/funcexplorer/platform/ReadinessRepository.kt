package io.github.ole.funcexplorer.platform

import io.github.ole.funcexplorer.readiness.ProbeFailure
import io.github.ole.funcexplorer.readiness.ProbeStatus
import io.github.ole.funcexplorer.readiness.ReadinessProbe
import io.github.ole.funcexplorer.readiness.ReadinessSnapshot
import io.github.ole.funcexplorer.readiness.ReadinessStage

class ReadinessRepository(
    private val identityGateway: AndroidIdentityGateway,
    private val appFunctionGateway: AppFunctionGateway,
) {
    suspend fun refresh(): ReadinessSnapshot {
        var identity = identityGateway.identity()
        val probes = mutableListOf<ReadinessProbe>()

        // D-12: manager availability is authoritative; API level alone never opens discovery.
        val supported = probe(
            stage = ReadinessStage.SUPPORT,
            passed = { appFunctionGateway.isSupported() },
            passedEvidence = "AndroidX App Function manager is available.",
            failed = ProbeFailure.UNSUPPORTED,
            failedEvidence = "AndroidX App Function manager is unavailable.",
            remediation = "Use an Android 16 product with App Functions support enabled.",
        )
        probes += supported
        if (!supported.passed) return blockedSnapshot(identity, probes, supported.stage)

        val permission = probe(
            stage = ReadinessStage.EXECUTION_PERMISSION,
            passed = { identityGateway.hasExecutionPermission() },
            passedEvidence = "${identity.permissionName} is granted.",
            failed = ProbeFailure.PERMISSION_DENIED,
            failedEvidence = "${identity.permissionName} is denied.",
            remediation = "Install Explorer as an authorized product privileged app and verify its grant.",
        )
        identity = identity.copy(permissionGranted = permission.passed)
        probes += permission
        if (!permission.passed) return blockedSnapshot(identity, probes, permission.stage)

        val services = probeValue(
            stage = ReadinessStage.SERVICE_QUERY,
            read = identityGateway::visibleAppFunctionServicePackages,
            passes = Set<String>::isNotEmpty,
            passedEvidence = { packages ->
                "Visible App Function service packages: ${packages.sorted().joinToString()}."
            },
            failed = ProbeFailure.NO_VISIBLE_SERVICES,
            failedEvidence = "No App Function services are visible to the scoped query.",
            remediation = "Verify provider installation and the scoped service visibility policy.",
            exceptionEvidence = "Scoped App Function service query failed.",
        )
        identity = identity.copy(visibleServicePackages = services.value.orEmpty())
        probes += services.probe
        if (!services.probe.passed) {
            return blockedSnapshot(identity, probes, services.probe.stage)
        }

        val visibility = probeValue(
            stage = ReadinessStage.FIXTURE_VISIBILITY,
            read = { identityGateway.canQueryPackage(FIXTURE_PACKAGE) },
            passes = { it == FixtureVisibility.VISIBLE },
            passedEvidence = { "Fixture package is visible for the current user: $FIXTURE_PACKAGE." },
            failed = ProbeFailure.FIXTURE_NOT_FOUND_OR_FILTERED,
            failedEvidence = "Fixture package is not found or filtered for the current user.",
            remediation = "Verify fixture installation and product package-visibility policy.",
            exceptionEvidence = "Fixture visibility probe failed.",
        )
        identity = identity.copy(fixtureVisibility = visibility.value)
        probes += visibility.probe
        if (!visibility.probe.passed) {
            return blockedSnapshot(identity, probes, visibility.probe.stage)
        }

        val metadata = probeSuspend(
            stage = ReadinessStage.TARGETED_METADATA,
            passed = {
                appFunctionGateway.hasTargetMetadata(FIXTURE_PACKAGE, FIXTURE_FUNCTION)
            },
            passedEvidence = "Fixed smoke function metadata is present.",
            failed = ProbeFailure.METADATA_NOT_FOUND,
            failedEvidence = "Fixed smoke function metadata is missing.",
            remediation = "Verify fixture metadata indexing for the current user.",
            exceptionEvidence = "Targeted App Function metadata query failed.",
        )
        probes += metadata
        if (!metadata.passed) return blockedSnapshot(identity, probes, metadata.stage)

        val enabled = probeSuspend(
            stage = ReadinessStage.ENABLED_STATE,
            passed = {
                appFunctionGateway.isTargetEnabled(FIXTURE_PACKAGE, FIXTURE_FUNCTION)
            },
            passedEvidence = "Fixed smoke function is enabled.",
            failed = ProbeFailure.FUNCTION_DISABLED,
            failedEvidence = "Fixed smoke function is disabled.",
            remediation = "Enable the fixture function before requesting smoke review.",
            exceptionEvidence = "App Function enabled-state query failed.",
        )
        probes += enabled

        // D-10/D-12: readiness performs no execution and exposes no downstream route on failure.
        return ReadinessSnapshot(
            identity = identity,
            probes = probes + blockedProbesAfter(enabled.stage).takeIf { !enabled.passed }.orEmpty(),
        )
    }

    private fun blockedSnapshot(
        identity: DeviceIdentity,
        probes: List<ReadinessProbe>,
        failedStage: ReadinessStage,
    ): ReadinessSnapshot = ReadinessSnapshot(
        identity = identity,
        probes = probes + blockedProbesAfter(failedStage),
    )

    private fun blockedProbesAfter(failedStage: ReadinessStage): List<ReadinessProbe> =
        ReadinessStage.entries.drop(ReadinessStage.entries.indexOf(failedStage) + 1).map { stage ->
            ReadinessProbe(
                stage = stage,
                status = ProbeStatus.BLOCKED,
                evidence = "Blocked by ${failedStage.displayName}.",
                remediation = "Resolve ${failedStage.displayName} before this probe can run.",
            )
        }

    private fun probe(
        stage: ReadinessStage,
        passed: () -> Boolean,
        passedEvidence: String,
        failed: ProbeFailure,
        failedEvidence: String,
        remediation: String,
    ): ReadinessProbe = try {
        result(stage, passed(), passedEvidence, failed, failedEvidence, remediation)
    } catch (_: Exception) {
        platformError(stage, "${stage.displayName} probe failed.", remediation)
    }

    private suspend fun probeSuspend(
        stage: ReadinessStage,
        passed: suspend () -> Boolean,
        passedEvidence: String,
        failed: ProbeFailure,
        failedEvidence: String,
        remediation: String,
        exceptionEvidence: String,
    ): ReadinessProbe = try {
        result(stage, passed(), passedEvidence, failed, failedEvidence, remediation)
    } catch (_: Exception) {
        platformError(stage, exceptionEvidence, remediation)
    }

    private fun <T> probeValue(
        stage: ReadinessStage,
        read: () -> T,
        passes: (T) -> Boolean,
        passedEvidence: (T) -> String,
        failed: ProbeFailure,
        failedEvidence: String,
        remediation: String,
        exceptionEvidence: String,
    ): ProbeValue<T> = try {
        val value = read()
        ProbeValue(
            value = value,
            probe = result(
                stage,
                passes(value),
                passedEvidence(value),
                failed,
                failedEvidence,
                remediation,
            ),
        )
    } catch (_: Exception) {
        ProbeValue(
            value = null,
            probe = platformError(stage, exceptionEvidence, remediation),
        )
    }

    private fun result(
        stage: ReadinessStage,
        passed: Boolean,
        passedEvidence: String,
        failed: ProbeFailure,
        failedEvidence: String,
        remediation: String,
    ): ReadinessProbe = if (passed) {
        ReadinessProbe(stage, ProbeStatus.PASSED, passedEvidence)
    } else {
        ReadinessProbe(
            stage = stage,
            status = ProbeStatus.FAILED,
            failure = failed,
            evidence = failedEvidence,
            remediation = remediation,
        )
    }

    private fun platformError(
        stage: ReadinessStage,
        evidence: String,
        remediation: String,
    ): ReadinessProbe = ReadinessProbe(
        stage = stage,
        status = ProbeStatus.FAILED,
        failure = ProbeFailure.PLATFORM_ERROR,
        evidence = evidence,
        remediation = remediation,
    )

    private data class ProbeValue<T>(
        val value: T?,
        val probe: ReadinessProbe,
    )

    private val ReadinessProbe.passed: Boolean
        get() = status == ProbeStatus.PASSED

    companion object {
        const val FIXTURE_PACKAGE = "io.github.ole.funcexplorer.smokeprovider"
        const val FIXTURE_FUNCTION =
            "io.github.ole.funcexplorer.smokeprovider.BaseExplorerSmokeAppFunctionService" +
                "#proveCrossPackageExecution"
    }
}
