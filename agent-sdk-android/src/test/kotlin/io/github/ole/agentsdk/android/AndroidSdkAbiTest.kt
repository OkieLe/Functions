package io.github.ole.agentsdk.android

import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.zip.ZipFile
import java.util.spi.ToolProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * This is deliberately an AAR/bytecode test. Kotlin visibility, @JvmSynthetic, and source
 * names are not an authority boundary for callers which compile or emit JVM bytecode directly.
 */
class AndroidSdkAbiTest {
    @Test fun releaseAarHasNoClientMintingOrGatewayInjectionCapabilityBeyondFactory() {
        val classesJar = extractReleaseClassesJar()
        try {
            val inventory = BytecodeInventory(classesJarClasses(classesJar).map { className -> AbiClass(className, javap(classesJar, className)) })
            assertTrue("The release AAR must contain classes to inspect", inventory.classes.isNotEmpty())
            assertTrue("Every class must retain javap -p -v -c constant-pool evidence", inventory.classes.all { it.evidence.contains("Constant pool:") })
            assertTrue("The inventory must retain method, field, and instruction evidence", inventory.classes.any { it.evidence.contains("Code:") && it.evidence.contains("getfield") || it.evidence.contains("putfield") || it.evidence.contains("invokespecial") })

            val factory = "io.github.ole.agentsdk.android.AppFunctionSdk#create(android.content.Context)"
            assertEquals(setOf(factory), inventory.clientReturningMembers())

            inventory.classes.filter { it.isProductionCapabilityClass }.forEach { clazz ->
                assertTrue("Production implementation class must be private: ${clazz.name}\n${clazz.evidence}", clazz.isPrivateNested())
                clazz.members.filter { it.isConstructor }.forEach { constructor ->
                    assertTrue("Production constructor must be enclosed by a private nested class: ${constructor.id}\n${constructor.evidence}", constructor.isPrivate || clazz.isPrivateNested())
                }
            }

            inventory.members.filter { it.header == "static {};" }.forEach { initializer ->
                assertFalse("Class initializer must not mint or expose a production capability: ${initializer.describe()}", initializer.mentionsCapability)
            }
            val roots = (inventory.members + inventory.fields).filterNot { it.isPrivate || it.header == "static {};" || inventory.isPrivateCapabilityOwner(it.owner) }
            roots.forEach { root ->
                val path = inventory.pathToCapability(root)
                if (path != null && root.id != factory) {
                    throw AssertionError("External root reaches production construction capability:\n${path.joinToString("\n -> ") { it.describe() }}")
                }
            }
            assertEquals("Only the approved Context factory may reach the production constructors", listOf(factory), roots.mapNotNull { root ->
                inventory.pathToCapability(root)?.takeIf { root.id == factory }?.first()?.id
            })

            // Retain and exercise the erased-value rule: values typed Object become authority again
            // when field/member flow reaches a checkcast to the portable client or concrete client.
            inventory.objectFlows().forEach { flow ->
                assertFalse("Erased Object flow exposes production authority: ${flow.describe()}", flow.reachesCapability && flow.root.id != factory && !inventory.isPrivateCapabilityOwner(flow.root.owner))
            }
            assertTrue("Factory bytecode must record the concrete construction dataflow", inventory.member(factory).evidence.contains("AndroidDiscoveryClient") && inventory.member(factory).evidence.contains("AndroidPlatformGateway"))
        } finally {
            Files.walk(classesJar.parent).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private inner class BytecodeInventory(val classes: List<AbiClass>) {
        val members get() = classes.flatMap { it.members }
        val fields get() = classes.flatMap { it.fields }

        fun member(id: String): AbiMember = members.single { it.id == id }
        fun isPrivateCapabilityOwner(owner: String): Boolean = owner.startsWith("io.github.ole.agentsdk.android.AppFunctionSdk${'$'}AndroidDiscoveryClient${'$'}") || owner.startsWith("io.github.ole.agentsdk.android.AppFunctionSdk${'$'}AndroidPlatformGateway${'$'}") || classes.first { it.name == owner }.isProductionCapabilityClass && classes.first { it.name == owner }.isPrivateNested()
        fun clientReturningMembers(): Set<String> = members.filter { it.evidence.contains("io.github.ole.agentsdk.api.AppFunctionClient") }.map { it.id }.toSet()

        fun pathToCapability(root: AbiNode): List<AbiNode>? {
            val queue = ArrayDeque<List<AbiNode>>()
            queue += listOf(root)
            val seen = mutableSetOf<String>()
            while (queue.isNotEmpty()) {
                val path = queue.removeFirst(); val node = path.last()
                if (!seen.add(node.id)) continue
                if (node !== root && node.isCapabilityTerminal) return path
                references(node).filter { it.id !in seen }.forEach { queue += path + it }
            }
            return null
        }

        fun objectFlows(): List<ErasedFlow> = (members + fields).filter { it.evidence.contains("Ljava/lang/Object;") }.map { node ->
            ErasedFlow(node, references(node).any { it.evidence.contains("checkcast") && it.mentionsClient })
        }

        private fun references(node: AbiNode): List<AbiNode> {
            val references = node.evidence.lineSequence().filter { line ->
                line.contains("invokestatic") || line.contains("invokespecial") || line.contains("invokevirtual") ||
                    line.contains("invokeinterface") || line.contains("invokedynamic") || line.contains("getfield") ||
                    line.contains("putfield") || line.contains("getstatic") || line.contains("putstatic") || line.contains("checkcast")
            }.joinToString("\n")
            return (members + fields).filter { candidate -> candidate !== node && references.contains("${candidate.ownerInternal}.") }
        }

    }

    private inner class AbiClass(val name: String, val evidence: String) {
        val members = parseBlocks(evidence).filter { it.isCallable }.map { AbiMember(name, it.header, it.body) }
        val fields = parseBlocks(evidence).filter { !it.isCallable }.map { AbiField(name, it.header, it.body) }
        val isProductionCapabilityClass get() = name == "io.github.ole.agentsdk.android.AppFunctionSdk${'$'}AndroidDiscoveryClient" || name == "io.github.ole.agentsdk.android.AppFunctionSdk${'$'}AndroidPlatformGateway" || name == "io.github.ole.agentsdk.android.AppFunctionSdk${'$'}PlatformGateway"
        fun isPrivateNested() = evidence.substringAfter("InnerClasses:", "").lineSequence().any { it.contains(name.substringAfterLast('$')) && it.contains("private") }
    }

    private data class Block(val header: String, val body: String) {
        val isCallable get() = header.contains('(') || header == "static {};"
    }

    private sealed class AbiNode(open val owner: String, open val header: String, open val evidence: String) {
        val ownerInternal get() = owner.replace('.', '/')
        val isPrivate get() = evidence.contains("ACC_PRIVATE")
        val mentionsClient get() = evidence.contains("AppFunctionClient") || evidence.contains("AndroidDiscoveryClient")
        val mentionsCapability get() = mentionsClient || evidence.contains("PlatformGateway") || evidence.contains("AndroidPlatformGateway")
        val isCapabilityTerminal get() = (header.contains("<init>") || header.contains(owner.substringAfterLast('.'))) && mentionsCapability || (!isPrivate && mentionsClient)
        abstract val id: String
        fun describe() = "$id\n$evidence"
    }

    private class AbiMember(owner: String, header: String, evidence: String) : AbiNode(owner, header, evidence) {
        override val id: String = "$owner#${header.removeSuffix(";").substringAfterLast(' ')}"
        val isConstructor get() = header.substringBefore('(').trim().endsWith(owner)
    }
    private class AbiField(owner: String, header: String, evidence: String) : AbiNode(owner, header, evidence) {
        override val id: String = "$owner#${header.removeSuffix(";").substringAfterLast(' ')}"
    }
    private data class ErasedFlow(val root: AbiNode, val reachesCapability: Boolean) { fun describe() = root.describe() }

    private fun parseBlocks(evidence: String): List<Block> {
        val body = evidence.substringAfter("{\n", "").substringBefore("\nInnerClasses:")
        val starts = body.lineSequence().toList().mapIndexedNotNull { index, line ->
            index.takeIf { line.startsWith("  ") && !line.startsWith("    ") && line.trim().endsWith(";") }
        }
        return starts.mapIndexed { position, start ->
            val end = starts.getOrElse(position + 1) { body.lineSequence().count() }
            val lines = body.lineSequence().toList().subList(start, end)
            Block(lines.first().trim(), lines.joinToString("\n"))
        }
    }

    private fun classesJarClasses(classesJar: Path): List<String> = ZipFile(classesJar.toFile()).use { archive ->
        archive.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".class") }
            .map { it.name.removeSuffix(".class").replace('/', '.') }.sorted().toList()
    }

    private fun extractReleaseClassesJar(): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-android-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before ABI inspection: $aar" }
        val directory = Files.createTempDirectory("agent-sdk-release-abi"); val classesJar = directory.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive -> archive.getInputStream(archive.getEntry("classes.jar")).use { Files.copy(it, classesJar) } }
        return classesJar
    }

    private fun javap(classesJar: Path, className: String): String {
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javap").orElseThrow().run(PrintWriter(output, true), PrintWriter(output, true), "-p", "-v", "-c", "-classpath", classesJar.toString(), className)
        check(exitCode == 0) { "javap failed for $className" }; return output.toString(Charsets.UTF_8)
    }
}
