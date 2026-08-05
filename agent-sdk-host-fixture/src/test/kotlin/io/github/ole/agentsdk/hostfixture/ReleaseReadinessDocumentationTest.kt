package io.github.ole.agentsdk.hostfixture

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the checked release handoff against missing evidence and against claiming that a local
 * fixture proves privileged platform execution. The documents are consumer-facing release inputs.
 */
class ReleaseReadinessDocumentationTest {
    private val root: Path by lazy(::repositoryRoot)

    @Test
    fun releaseMatrixCoversClaimsAndApplicableEnvironmentsWithStructuredEvidence() {
        val matrix = requiredDocument("docs/sdk-release-evidence.md")
        val claims = listOf("Public staged workflow", "Released-artifact consumption", "Invocation semantics", "Diagnostics and history")
        val environments = listOf("Local JVM", "Robolectric", "API-36 device/emulator", "Privileged AOSP")

        claims.forEach { claim ->
            assertTrue("Matrix must name the $claim claim", matrix.contains("## $claim"))
            val section = matrix.substringAfter("## $claim").substringBefore("\n## ")
            environments.forEach { environment ->
                assertTrue("$claim must contain a $environment entry", section.contains("| $environment |"))
            }
        }

        Regex("(?m)^\\| (Local JVM|Robolectric|API-36 device/emulator|Privileged AOSP) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\|$")
            .findAll(matrix)
            .forEach { entry ->
                val status = entry.groupValues[2].trim()
                assertTrue("Matrix status '$status' must be one of the D-09 vocabulary", status in validStatuses)
                (3..6).forEach { field ->
                    assertTrue("Matrix entry for ${entry.groupValues[1]} must provide every evidence field", entry.groupValues[field].trim().isNotEmpty())
                }
            }
    }

    @Test
    fun privilegedAospEvidenceIsExplicitlyDeferredAndNeverPromotedByLocalEvidence() {
        val matrix = requiredDocument("docs/sdk-release-evidence.md")
        val privilegedRows = Regex("(?m)^\\| Privileged AOSP \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\|$")
            .findAll(matrix)
            .toList()

        assertTrue("Matrix must contain privileged-AOSP entries", privilegedRows.isNotEmpty())
        privilegedRows.forEach { row ->
            assertTrue("Privileged AOSP must remain unrun", row.groupValues[1].trim() == "unrun")
            assertTrue("Privileged AOSP must be non-blocking", row.groupValues[2].contains("non-blocking", ignoreCase = true))
            assertTrue(
                "Privileged AOSP must name the generic deferred prerequisite",
                row.groupValues[4].contains("authorized privileged AOSP product image plus privileged host integration environment"),
            )
            assertTrue("Privileged AOSP must have no current owner", row.groupValues[5].contains("unassigned", ignoreCase = true))
        }
    }

    @Test
    fun explorerGuideHasExactlyFiveCheckedPublicFixtureFlowDispositions() {
        val guide = requiredDocument("docs/agent-sdk-explorer-adoption.md")
        val fixture = requiredDocument(
            "agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt",
        )
        val expectedFlows = setOf("Catalog", "Confirmation", "Invocation", "Diagnostics", "History")
        val rows = Regex("(?m)^\\| (Catalog|Confirmation|Invocation|Diagnostics|History) \\| ([^|]+) \\| ([^|]+) \\| ([^|]+) \\|$")
            .findAll(guide)
            .toList()

        assertTrue("Guide must have exactly five assessed flow rows", rows.size == expectedFlows.size)
        assertTrue("Guide must assess each D-14 flow exactly once", rows.map { it.groupValues[1] }.toSet() == expectedFlows)
        rows.forEach { row ->
            val flow = row.groupValues[1]
            val disposition = row.groupValues[2].trim()
            assertTrue("$flow must use a D-14 disposition", disposition in validDispositions)
            if (flow in setOf("Confirmation", "Invocation")) {
                assertTrue("$flow needs a public successful workflow or a qualified deferral", disposition == "deferred/out of scope")
                assertTrue("$flow must name the public-descriptor prerequisite", row.groupValues[4].contains("publicly discoverable descriptor from an authorized provider runtime"))
                assertTrue("$flow must not represent invalid-package rejection as workflow coverage", !row.groupValues[3].contains("PublicHostFlowTest#"))
            } else {
                val scenario = Regex("PublicHostFlowTest#(\\w+)").find(row.groupValues[3])?.groupValues?.get(1)
                assertTrue("$flow must link a fixture scenario", row.groupValues[3].contains("PublicHostFlowTest#"))
                assertTrue("Fixture must contain scenario $scenario", scenario != null && Regex("fun\\s+$scenario\\s*\\(").containsMatchIn(fixture))
            }
        }
        assertTrue("Public fixture must not name invalid-package rejection as confirmation evidence", !fixture.contains("confirmationChooseAndPrepareScenario"))
        assertTrue("Public fixture must not name invalid-package rejection as invocation evidence", !fixture.contains("invocationOneShotScenario"))
        listOf("unrun", "non-blocking", "unassigned", "does not migrate Explorer").forEach { wording ->
            assertTrue("Guide must retain the privileged-AOSP and no-migration fence: $wording", guide.contains(wording))
        }
    }

    @Test
    fun consumerDocumentsDescribeTheSoleV24StagedWorkflowAndScopeFence() {
        val matrix = requiredDocument("docs/sdk-release-evidence.md")
        val guide = requiredDocument("docs/agent-sdk-explorer-adoption.md")
        val consumerMaterial = "$matrix\n$guide"

        listOf(
            "AppFunctionSdkClient",
            "discover a package",
            "choose an issued descriptor",
            "prepare portable arguments",
            "ConfirmationSnapshot",
            "invoke exactly that",
            "query diagnostics on the same configured client",
            "Phase 25",
            "does not migrate Explorer",
        ).forEach { required ->
            assertTrue("Consumer material must describe $required", consumerMaterial.contains(required))
        }
        listOf("sdk-v2.3-migration", "compatibility adapter", "IssuedSelection", "AndroidInvocationDependencies")
            .forEach { forbidden ->
                assertTrue("Consumer material must not promise or leak $forbidden", !consumerMaterial.contains(forbidden))
            }
    }

    private fun requiredDocument(path: String): String {
        val document = root.resolve(path)
        assertTrue("Required release document missing: $path", document.isRegularFile())
        return document.readText()
    }

    private fun repositoryRoot(): Path {
        var current = Path.of(System.getProperty("user.dir")).toAbsolutePath()
        while (!Files.isRegularFile(current.resolve("settings.gradle.kts"))) {
            current = current.parent ?: error("Could not locate repository root")
        }
        return current
    }

    private companion object {
        val validStatuses = setOf("passed", "unrun", "not applicable", "blocked")
        val validDispositions = setOf("directly supported", "host adaptation required", "deferred/out of scope")
    }
}
