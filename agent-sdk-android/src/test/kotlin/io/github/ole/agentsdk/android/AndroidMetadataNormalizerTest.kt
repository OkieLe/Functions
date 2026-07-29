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

    private fun nestedArray(depth: Int): AppFunctionArrayTypeMetadata = AppFunctionArrayTypeMetadata(
        if (depth == 0) AppFunctionStringTypeMetadata(false) else nestedArray(depth - 1), false,
    )
}
