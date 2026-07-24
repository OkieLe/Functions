package io.github.ole.funcexplorer.readiness

import io.github.ole.funcexplorer.platform.DeviceIdentity

enum class ReadinessStage(val displayName: String) {
    SUPPORT("App Functions support"),
    EXECUTION_PERMISSION("Execution permission"),
    SERVICE_QUERY("Scoped service query"),
    FIXTURE_VISIBILITY("Fixture visibility"),
    TARGETED_METADATA("Targeted metadata"),
    ENABLED_STATE("Enabled state"),
}

enum class ProbeStatus {
    PASSED,
    FAILED,
    BLOCKED,
}

enum class ProbeFailure {
    UNSUPPORTED,
    PERMISSION_DENIED,
    NO_VISIBLE_SERVICES,
    FIXTURE_NOT_FOUND_OR_FILTERED,
    METADATA_NOT_FOUND,
    FUNCTION_DISABLED,
    PLATFORM_ERROR,
}

data class ReadinessProbe(
    val stage: ReadinessStage,
    val status: ProbeStatus,
    val evidence: String,
    val remediation: String = "",
    val failure: ProbeFailure? = null,
)

data class ReadinessSnapshot(
    val identity: DeviceIdentity,
    val probes: List<ReadinessProbe>,
) {
    init {
        require(probes.map(ReadinessProbe::stage) == ReadinessStage.entries) {
            "A readiness snapshot must contain every stage in dependency order."
        }
    }

    val isReady: Boolean = probes.all { it.status == ProbeStatus.PASSED }

    fun probe(stage: ReadinessStage): ReadinessProbe = probes.single { it.stage == stage }
}
