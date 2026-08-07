package io.github.ole.agentsdk.api.contract

import io.github.ole.agentsdk.api.schema.CallableContract
import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.schema.CollectionTruncation
import io.github.ole.agentsdk.api.schema.EnumValue
import io.github.ole.agentsdk.api.schema.MetadataNode
import io.github.ole.agentsdk.api.schema.ParameterNode
import io.github.ole.agentsdk.api.schema.ProviderText
import io.github.ole.agentsdk.api.schema.ResponseNode
import io.github.ole.agentsdk.api.discovery.FunctionScope
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/** Fixed-tag, length-prefixed canonical encoding for the complete normalized callable contract. */
object CanonicalFingerprint {
    fun forContract(contract: CallableContract): String {
        val writer = CanonicalWriter()
        writer.contract(contract)
        return MessageDigest.getInstance("SHA-256").digest(writer.bytes()).joinToString("") { "%02x".format(it) }
    }
}

private class CanonicalWriter {
    private val output = ByteArrayOutputStream()

    fun bytes(): ByteArray = output.toByteArray()

    fun contract(value: CallableContract): Unit = record("contract") {
        string(value.packageName); string(value.functionId); string(value.scope.name); bool(value.enabledAtDiscovery); metadata(value.metadata)
    }

    private fun metadata(value: CallableMetadata): Unit = record("metadata") {
        text(value.description); text(value.schema); bool(value.deprecated)
        list(value.parameters.sortedBy(ParameterNode::name)) { parameter(it) }; nullable(value.parametersTruncation) { collectionTruncation(it) }
        nullable(value.response) { response(it) }
        map(value.components) { key, node -> string(key); node(node) }; nullable(value.componentsTruncation) { collectionTruncation(it) }
    }

    private fun parameter(value: ParameterNode): Unit = record("parameter") { string(value.name); bool(value.required); node(value.node); text(value.description) }
    private fun response(value: ResponseNode): Unit = record("response") { node(value.node); text(value.description) }

    private fun text(value: ProviderText): Unit = when (value) {
        ProviderText.NotAdvertised -> record("text.none") {}
        is ProviderText.Value -> record("text.value") { string(value.text) }
        is ProviderText.Truncated -> record("text.truncated") { number(value.originalLength); string(value.retainedText) }
        is ProviderText.Exhausted -> record("text.exhausted") { number(value.originalLength); string(value.sha256) }
    }

    private fun node(value: MetadataNode): Unit = when (value) {
        is MetadataNode.Scalar -> record("scalar") { string(value.kind.name); bool(value.nullable); list(value.enumValues.sortedBy(::enumKey)) { enumValue(it) }; nullable(value.enumValuesTruncation) { collectionTruncation(it) }; nullable(value.minimum) { string(it) }; nullable(value.maximum) { string(it) }; nullable(value.minLength) { number(it) }; nullable(value.maxLength) { number(it) }; nullable(value.pattern) { string(it) }; text(value.description) }
        is MetadataNode.Array -> record("array") { node(value.element); bool(value.nullable); nullable(value.minItems) { number(it) }; nullable(value.maxItems) { number(it) }; text(value.description) }
        is MetadataNode.Object -> record("object") { map(value.properties) { key, child -> string(key); node(child) }; nullable(value.propertiesTruncation) { collectionTruncation(it) }; list(value.requiredNames.sorted()) { string(it) }; bool(value.nullable); text(value.description) }
        is MetadataNode.Reference -> record("reference") { string(value.name); nullable(value.resolved) { node(it) }; bool(value.nullable) }
        is MetadataNode.AllOf -> record("allOf") { nullable(value.identity) { string(it) }; list(value.children) { node(it) }; nullable(value.childrenTruncation) { collectionTruncation(it) } }
        is MetadataNode.OneOf -> record("oneOf") { nullable(value.identity) { string(it) }; list(value.children) { node(it) }; nullable(value.childrenTruncation) { collectionTruncation(it) } }
        is MetadataNode.Parcelable -> record("parcelable") { string(value.className) }
        MetadataNode.Unit -> record("unit") {}
        is MetadataNode.Cycle -> record("cycle") { string(value.path) }
        is MetadataNode.Truncated -> record("truncated") { string(value.path); string(value.kind.name); number(value.omittedCount) }
        is MetadataNode.Unsupported -> record("unsupported") { string(value.path); string(value.category) }
    }

    private fun enumKey(value: EnumValue): String = when (value) {
        is EnumValue.Complete -> "0:${value.value}"
        is EnumValue.Truncated -> "1:${value.retainedPrefix}:${value.originalLength}:${value.sha256}"
    }
    private fun enumValue(value: EnumValue): Unit = when (value) {
        is EnumValue.Complete -> record("enum.complete") { string(value.value) }
        is EnumValue.Truncated -> record("enum.truncated") { string(value.retainedPrefix); number(value.originalLength); string(value.sha256) }
    }

    private inline fun record(tag: String, block: () -> Unit) { string(tag); block() }
    private fun collectionTruncation(value: CollectionTruncation): Unit = record("collection-truncation") { string(value.path); string(value.kind.name); number(value.omittedCount) }
    private fun bool(value: Boolean) = string(if (value) "1" else "0")
    private fun number(value: Int) = string(value.toString())
    private fun string(value: String) { val bytes = value.toByteArray(StandardCharsets.UTF_8); output.write(bytes.size.toString().toByteArray(StandardCharsets.US_ASCII)); output.write(':'.code); output.write(bytes) }
    private fun <T> nullable(value: T?, block: (T) -> Unit) { bool(value != null); if (value != null) block(value) }
    private fun <T> list(values: List<T>, block: (T) -> Unit) { number(values.size); values.forEach(block) }
    private fun <T> map(values: Map<String, T>, block: (String, T) -> Unit) { number(values.size); values.toSortedMap().forEach { (key, value) -> block(key, value) } }
}
