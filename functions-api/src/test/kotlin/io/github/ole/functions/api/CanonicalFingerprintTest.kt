package io.github.ole.functions.api

import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.api.contract.CanonicalFingerprint
import io.github.ole.functions.api.contract.EnumValue
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ParameterNode
import io.github.ole.functions.api.contract.ProviderText
import io.github.ole.functions.api.contract.ResponseNode
import io.github.ole.functions.api.contract.ScalarKind
import io.github.ole.functions.api.contract.TruncationKind

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanonicalFingerprintTest {
    @Test
    fun typedMetadataAlgebraPreservesSchemaTreesAndExplicitLossMarkers() {
        val metadata = CallableMetadata(
            description = ProviderText.Value("Creates a todo"),
            schema = ProviderText.NotAdvertised,
            deprecated = false,
            parameters = listOf(
                ParameterNode(
                    name = "request",
                    required = true,
                    node = MetadataNode.Object(
                        properties = mapOf(
                            "tags" to MetadataNode.Array(
                                element = MetadataNode.Scalar(
                                    kind = ScalarKind.STRING,
                                    nullable = false,
                                    enumValues = listOf(
                                        EnumValue.Complete("home"),
                                        EnumValue.Complete("work")
                                    ),
                                    minLength = 1,
                                    maxLength = 20,
                                ),
                            ),
                            "payload" to MetadataNode.Reference(
                                name = "TodoPayload",
                                resolved = MetadataNode.AllOf(
                                    identity = "payload-composition",
                                    children = listOf(
                                        MetadataNode.Parcelable("com.example.Payload"),
                                        MetadataNode.Unit,
                                    ),
                                ),
                            ),
                        ),
                        requiredNames = setOf("tags"),
                    ),
                ),
            ),
            response = ResponseNode(
                node = MetadataNode.OneOf(
                    identity = "result",
                    children = listOf(
                        MetadataNode.Cycle("components.Todo"),
                        MetadataNode.Truncated("components.Deep", TruncationKind.NODE_BUDGET),
                        MetadataNode.Unsupported("components.Future", "future_type"),
                    ),
                ),
            ),
            components = mapOf("TodoPayload" to MetadataNode.Scalar(ScalarKind.STRING)),
        )

        assertEquals("Creates a todo", (metadata.description as ProviderText.Value).text)
        assertTrue(metadata.response!!.node is MetadataNode.OneOf)
        assertTrue(metadata.components.getValue("TodoPayload") is MetadataNode.Scalar)
    }

    @Test
    fun equivalentCollectionsHaveTheSameLowercaseSha256Fingerprint() {
        val first = metadata(
            properties = linkedMapOf(
                "b" to MetadataNode.Scalar(ScalarKind.STRING),
                "a" to MetadataNode.Scalar(ScalarKind.INTEGER),
            ),
            components = linkedMapOf(
                "B" to MetadataNode.Unit,
                "A" to MetadataNode.Parcelable("example.A"),
            ),
        )
        val second = metadata(
            properties = linkedMapOf(
                "a" to MetadataNode.Scalar(ScalarKind.INTEGER),
                "b" to MetadataNode.Scalar(ScalarKind.STRING),
            ),
            components = linkedMapOf(
                "A" to MetadataNode.Parcelable("example.A"),
                "B" to MetadataNode.Unit,
            ),
        )

        val firstFingerprint = CanonicalFingerprint.forContract(contract(first))
        val secondFingerprint = CanonicalFingerprint.forContract(contract(second))

        assertEquals(firstFingerprint, secondFingerprint)
        assertTrue(firstFingerprint.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun semanticFieldsAndLossMarkersChangeTheFingerprint() {
        val baseline = contract(metadata())

        assertNotEquals(CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(baseline.copy(scope = FunctionScope.ACTIVITY)))
        assertNotEquals(CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(baseline.copy(enabledAtDiscovery = false)))
        assertNotEquals(CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(baseline.copy(metadata = metadata(description = ProviderText.Truncated(40, "truncated")))))
        assertNotEquals(CanonicalFingerprint.forContract(baseline.copy(metadata = metadata(description = ProviderText.Truncated(40, "retained-left")))), CanonicalFingerprint.forContract(baseline.copy(metadata = metadata(description = ProviderText.Truncated(40, "retained-right")))))
        assertNotEquals(
            CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(baseline.copy(metadata = metadata(referenceChild = MetadataNode.Scalar(
            ScalarKind.INTEGER)))))
        assertNotEquals(CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(baseline.copy(metadata = metadata(responseNode = MetadataNode.Cycle("response")))))
    }

    @Test
    fun exhaustedProviderTextIsDistinctAndAllBoundedEvidenceIsFingerprinted() {
        val baseline = contract(metadata(description = ProviderText.NotAdvertised))
        val retained = contract(metadata(description = ProviderText.Value("advertised")))
        val truncated = contract(metadata(description = ProviderText.Truncated(32, "advertised")))
        val exhausted = contract(metadata(description = ProviderText.Exhausted(32, "a".repeat(64))))

        assertNotEquals(CanonicalFingerprint.forContract(baseline), CanonicalFingerprint.forContract(retained))
        assertNotEquals(CanonicalFingerprint.forContract(retained), CanonicalFingerprint.forContract(truncated))
        assertNotEquals(CanonicalFingerprint.forContract(truncated), CanonicalFingerprint.forContract(exhausted))
        assertNotEquals(
            CanonicalFingerprint.forContract(exhausted),
            CanonicalFingerprint.forContract(contract(metadata(description = ProviderText.Exhausted(33, "a".repeat(64))))),
        )
        assertNotEquals(
            CanonicalFingerprint.forContract(exhausted),
            CanonicalFingerprint.forContract(contract(metadata(description = ProviderText.Exhausted(32, "b".repeat(64))))),
        )
    }

    @Test
    fun longEnumValuesKeepLengthAndDigestSoSamePrefixesCannotCollide() {
        val prefix = "p".repeat(32)
        val left = EnumValue.Truncated(prefix, 33, "a".repeat(64))
        val right = EnumValue.Truncated(prefix, 33, "b".repeat(64))
        val leftContract = contract(metadata(responseNode = MetadataNode.Scalar(ScalarKind.STRING, enumValues = listOf(left))))
        val rightContract = contract(metadata(responseNode = MetadataNode.Scalar(ScalarKind.STRING, enumValues = listOf(right))))

        assertNotEquals(CanonicalFingerprint.forContract(leftContract), CanonicalFingerprint.forContract(rightContract))
    }

    private fun contract(metadata: CallableMetadata) = CallableContract(
        packageName = "com.example.provider",
        functionId = "create_todo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        metadata = metadata,
    )

    private fun metadata(
        description: ProviderText = ProviderText.Value("Creates a todo"),
        properties: Map<String, MetadataNode> = mapOf("id" to MetadataNode.Scalar(ScalarKind.STRING)),
        components: Map<String, MetadataNode> = mapOf("Payload" to MetadataNode.Scalar(ScalarKind.STRING)),
        referenceChild: MetadataNode = MetadataNode.Scalar(ScalarKind.STRING),
        responseNode: MetadataNode = MetadataNode.Reference("Payload", referenceChild),
    ) = CallableMetadata(
        description = description,
        schema = ProviderText.NotAdvertised,
        parameters = listOf(
            ParameterNode(
                name = "request",
                required = true,
                node = MetadataNode.Object(properties, properties.keys.toSet()),
            ),
        ),
        response = ResponseNode(responseNode),
        components = components,
    )
}
