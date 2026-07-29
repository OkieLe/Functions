package io.github.ole.agentsdk.android

import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParameterMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.android.internal.AndroidMetadataNormalizer
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.ProviderText
import io.github.ole.agentsdk.api.CollectionBudgetKind
import io.github.ole.agentsdk.api.EnumValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
        val properties = linkedMapOf<String, androidx.appfunctions.metadata.AppFunctionDataTypeMetadata>()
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
        assertEquals(io.github.ole.agentsdk.api.TruncationKind.NODE_BUDGET, (middle.element as MetadataNode.Truncated).kind)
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

    private fun nestedArray(depth: Int): AppFunctionArrayTypeMetadata = AppFunctionArrayTypeMetadata(
        if (depth == 0) AppFunctionStringTypeMetadata(false) else nestedArray(depth - 1), false,
    )
}
