package io.github.ole.functions.android

import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.functions.android.internal.discovery.AndroidMetadataNormalizer
import io.github.ole.functions.api.contract.MetadataNode
import io.github.ole.functions.api.contract.ProviderText
import io.github.ole.functions.api.contract.CollectionBudgetKind
import io.github.ole.functions.api.contract.EnumValue
import io.github.ole.functions.api.contract.TruncationKind
import androidx.appfunctions.metadata.AppFunctionComponentsMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class AndroidMetadataNormalizerTest {
    @Test fun normalizesPortableTreeAndBoundsProviderText() {
        val longText = "x".repeat(4_097)
        val metadata = AppFunctionMetadata(
            id = "create", packageName = "com.example.target", isEnabled = true, schema = null,
            parameters = listOf(AppFunctionParameterMetadata("input", true, AppFunctionObjectTypeMetadata(
                mapOf("tags" to AppFunctionArrayTypeMetadata(AppFunctionStringTypeMetadata(false), false)), listOf("tags"), null, false,
            ))), response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()), description = longText,
        )
        val normalized = AndroidMetadataNormalizer().normalize(metadata)
        assertTrue(normalized.metadata.description is ProviderText.Truncated)
        assertTrue(normalized.metadata.parameters.single().node is MetadataNode.Object)
        assertEquals(64, normalized.fingerprint.length)
    }

    @Test fun unknownAndDeepTypesBecomeExplicitMarkers() {
        val node = AndroidMetadataNormalizer(maxDepth = 1).normalizeType("input", nestedArray(3), emptyMap())
        val outer = node as MetadataNode.Array
        val middle = outer.element as MetadataNode.Array
        assertTrue(middle.element is MetadataNode.Truncated)
    }

    @Test fun canonicalCollectionsAreCappedWithPortableOmissionEvidence() {
        val properties = linkedMapOf<String, AppFunctionDataTypeMetadata>()
        repeat(3) { properties["p$it"] = AppFunctionStringTypeMetadata(false, enumValues = setOf("z", "a", "m")) }
        val metadata = AppFunctionMetadata(
            id = "create", packageName = "com.example.target", isEnabled = true, schema = null,
            parameters = listOf(AppFunctionParameterMetadata("input", true, AppFunctionObjectTypeMetadata(properties, emptyList(), null, false))),
            response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        )

        val node = AndroidMetadataNormalizer(maxProperties = 2, maxEnumValues = 2).normalize(metadata).metadata.parameters.single().node as MetadataNode.Object

        assertEquals(listOf("p0", "p1"), node.properties.keys.toList())
        assertEquals(CollectionBudgetKind.OBJECT_PROPERTIES, node.propertiesTruncation!!.kind)
        assertEquals(1, node.propertiesTruncation!!.omittedCount)
        val scalar = node.properties.getValue("p0") as MetadataNode.Scalar
        assertEquals(listOf(EnumValue.Complete("a"), EnumValue.Complete("m")), scalar.enumValues)
        assertEquals(CollectionBudgetKind.ENUM_VALUES, scalar.enumValuesTruncation!!.kind)
    }

    @Test fun totalNodeBudgetStopsTraversalWithNodeMarker() {
        val normalized = AndroidMetadataNormalizer(maxNodes = 3).normalizeType("input", nestedArray(5), emptyMap())
        val outer = normalized as MetadataNode.Array
        val middle = outer.element as MetadataNode.Array
        assertTrue(middle.element is MetadataNode.Truncated)
        assertEquals(TruncationKind.NODE_BUDGET, (middle.element as MetadataNode.Truncated).kind)
    }

    @Test fun oversizedEnumValuesCarryDistinctDigests() {
        val longLeft = "x".repeat(16) + "left"
        val longRight = "x".repeat(16) + "right"
        val metadata = AppFunctionMetadata(
            id = "create", packageName = "com.example.target", isEnabled = true, schema = null,
            parameters = listOf(AppFunctionParameterMetadata("input", true, AppFunctionStringTypeMetadata(false, enumValues = setOf(longLeft, longRight)))),
            response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        )
        val values = (AndroidMetadataNormalizer(maxText = 16).normalize(metadata).metadata.parameters.single().node as MetadataNode.Scalar).enumValues
        assertEquals(2, values.size)
        assertTrue(values.all { it is EnumValue.Truncated })
        assertTrue(values.distinct().size == 2)
    }

    @Test fun cycleEvidenceConsumesTheSharedBudgetAndStopsAtOneTerminalMarker() {
        val components = mapOf(
            "A" to AppFunctionReferenceTypeMetadata("B", isNullable = false),
            "B" to AppFunctionReferenceTypeMetadata("A", isNullable = false),
        )

        val node = AndroidMetadataNormalizer(maxNodes = 2).normalizeType(
            "input", AppFunctionReferenceTypeMetadata("A", isNullable = false), components,
        )

        assertTrue(countNodes(node) <= 2)
        assertEquals(1, terminalMarkers(node))
    }

    @Test fun providerTextAlsoConsumesTheSharedBudget() {
        val node = AndroidMetadataNormalizer(maxNodes = 2).normalizeType(
            "input",
            AppFunctionArrayTypeMetadata(
                AppFunctionStringTypeMetadata(false, description = "x".repeat(32)),
                false,
            ),
            emptyMap(),
        )

        assertTrue(outputItems(node) <= 2)
        assertEquals(1, terminalMarkers(node))
    }

    @Test fun collectionLossEvidenceConsumesTheSharedBudget() {
        val node = AndroidMetadataNormalizer(maxNodes = 2, maxProperties = 1).normalizeType(
            "input",
            AppFunctionObjectTypeMetadata(
                mapOf(
                    "a" to AppFunctionStringTypeMetadata(false),
                    "b" to AppFunctionStringTypeMetadata(false),
                ),
                emptyList(), null, false,
            ),
            emptyMap(),
        )

        assertTrue(outputItems(node) <= 2)
        assertEquals(1, terminalMarkers(node))
    }

    @Test fun repeatedResolvedReferencesAreNotGlobalCycles() {
        val components = mapOf("Value" to AppFunctionStringTypeMetadata(false))
        val first = AndroidMetadataNormalizer(maxNodes = 8).normalizeType(
            "first", AppFunctionReferenceTypeMetadata("Value", isNullable = false), components,
        ) as MetadataNode.Reference
        val second = AndroidMetadataNormalizer(maxNodes = 8).normalizeType(
            "second", AppFunctionReferenceTypeMetadata("Value", isNullable = false), components,
        ) as MetadataNode.Reference

        assertTrue(first.resolved is MetadataNode.Scalar)
        assertTrue(second.resolved is MetadataNode.Scalar)
    }

    @Test fun terminalBudgetMarkerStopsLaterMetadataSiblingsButRetainsEarlierTextLoss() {
        // D-23: terminal exhaustion is call-scoped. Later siblings must be omitted, not
        // represented by additional terminal markers or ordinary nodes.
        val longDescription = "x".repeat(32)
        val metadata = AppFunctionMetadata(
            id = "create", packageName = "com.example.target", isEnabled = true, schema = null,
            description = longDescription,
            parameters = listOf(
                AppFunctionParameterMetadata("first", true, AppFunctionStringTypeMetadata(false)),
                AppFunctionParameterMetadata("second", true, AppFunctionStringTypeMetadata(false)),
                AppFunctionParameterMetadata("third", true, AppFunctionStringTypeMetadata(false)),
            ),
            response = AppFunctionResponseMetadata(AppFunctionStringTypeMetadata(false)),
            components = AppFunctionComponentsMetadata(
                mapOf("later" to AppFunctionStringTypeMetadata(false)),
            ),
        )

        val normalized = AndroidMetadataNormalizer(maxNodes = 4, maxText = 16).normalize(metadata).metadata

        assertEquals(ProviderText.Truncated(longDescription.length, longDescription.take(16)), normalized.description)
        assertEquals(listOf("first", "second", "third"), normalized.parameters.map { it.name })
        assertTrue(normalized.parameters.last().node is MetadataNode.Truncated)
        assertEquals(TruncationKind.NODE_BUDGET, (normalized.parameters.last().node as MetadataNode.Truncated).kind)
        assertEquals(1, normalized.parameters.sumOf { terminalMarkers(it.node) })
        assertEquals(null, normalized.response)
        assertTrue(normalized.components.isEmpty())
    }

    @Test fun nonblankTextAtGlobalBudgetExhaustionRetainsExplicitBoundedLossEvidence() {
        val providerText = "provider supplied parameter text"
        val metadata = AppFunctionMetadata(
            id = "create", packageName = "com.example.target", isEnabled = true, schema = null,
            description = "",
            parameters = listOf(
                AppFunctionParameterMetadata(
                    "request",
                    true,
                    AppFunctionStringTypeMetadata(false),
                    providerText,
                ),
            ),
            response = AppFunctionResponseMetadata(AppFunctionStringTypeMetadata(false)),
            components = AppFunctionComponentsMetadata(emptyMap()),
        )

        val normalized = AndroidMetadataNormalizer(maxNodes = 2).normalize(metadata).metadata

        assertEquals(ProviderText.NotAdvertised, normalized.description)
        assertEquals(
            ProviderText.Exhausted(providerText.length, sha256(providerText)),
            normalized.parameters.single().description,
        )
        assertTrue(normalized.response?.node is MetadataNode.Truncated)
    }

    private fun countNodes(node: MetadataNode): Int = 1 + when (node) {
        is MetadataNode.Array -> countNodes(node.element)
        is MetadataNode.Object -> node.properties.values.sumOf(::countNodes)
        is MetadataNode.Reference -> node.resolved?.let(::countNodes) ?: 0
        is MetadataNode.AllOf -> node.children.sumOf(::countNodes)
        is MetadataNode.OneOf -> node.children.sumOf(::countNodes)
        else -> 0
    }

    private fun terminalMarkers(node: MetadataNode): Int = (node as? MetadataNode.Truncated)
        ?.takeIf { it.kind == TruncationKind.NODE_BUDGET }
        ?.let { 1 }
        ?: when (node) {
            is MetadataNode.Array -> terminalMarkers(node.element)
            is MetadataNode.Object -> node.properties.values.sumOf(::terminalMarkers)
            is MetadataNode.Reference -> node.resolved?.let(::terminalMarkers) ?: 0
            is MetadataNode.AllOf -> node.children.sumOf(::terminalMarkers)
            is MetadataNode.OneOf -> node.children.sumOf(::terminalMarkers)
            else -> 0
        }

    private fun outputItems(node: MetadataNode): Int = countNodes(node) + when (node) {
        is MetadataNode.Scalar -> textItems(node.description)
        is MetadataNode.Array -> textItems(node.description) + outputItems(node.element) - countNodes(node.element)
        is MetadataNode.Object -> textItems(node.description) +
            (if (node.propertiesTruncation == null) 0 else 1) +
            node.properties.values.sumOf(::outputItems) - node.properties.values.sumOf(::countNodes)
        else -> 0
    }

    private fun textItems(value: ProviderText): Int = if (value is ProviderText.NotAdvertised) 0 else 1

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private fun nestedArray(depth: Int): AppFunctionArrayTypeMetadata = AppFunctionArrayTypeMetadata(
        if (depth == 0) AppFunctionStringTypeMetadata(false) else nestedArray(depth - 1), false,
    )
}
