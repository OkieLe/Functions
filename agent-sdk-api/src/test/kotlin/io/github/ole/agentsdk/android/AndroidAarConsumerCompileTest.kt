package io.github.ole.agentsdk.android

import android.content.Context
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import java.io.ByteArrayOutputStream
import java.io.PrintWriter
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.spi.ToolProvider
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Compiles an ordinary Java consumer against the staged release artifact, never against this
 * module's main or test output. Kotlin `internal` alone is not an artifact boundary guarantee.
 */
class AndroidAarConsumerCompileTest {
    @Test fun sourceInventoryRecognizesNestedInternalFunctionalInterface() {
        assertTrue(
            declaredPrivateSourceTypes().contains(
                "io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge\$TerminalObserver",
            ),
        )
    }

    @Test fun sourceInventoryRecognizesRealPrivateEnumAndCompanions() {
        val discovered = declaredPrivateSourceTypes()

        assertTrue(
            "The private PackageEvidence enum must receive its nested JVM binary name",
            "io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport\$PackageEvidence" in discovered,
        )
        assertTrue(
            "An unnamed private companion must use Kotlin's Companion binary segment",
            "io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry\$Companion" in discovered,
        )
        assertTrue(
            "An unnamed private companion must use Kotlin's Companion binary segment",
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController\$Companion" in discovered,
        )
    }

    @Test fun kotlinDeclarationReaderRecognizesSupportedAnnotatedMultilineOwners() {
        val discovered = sourcePrivateTypes(fixtureSource("supported.kt", """
            package fixture

            @Deprecated("class-like words in this string: private class Ignored")
            private
            data
            class Root {
                /* private object IgnoredComment {} */
                @Deprecated("annotation with } and private enum class Ignored")
                internal
                enum
                class NestedEnum { One }
                private interface NestedInterface
                private object NestedObject
                private data object NestedDataObject
                private sealed class NestedSealed
                private abstract class NestedAbstract
                private inner class NestedInner
                private value class NestedValue(val value: String)
                private annotation class NestedAnnotation
                private fun interface NestedFunctional { fun invoke() }
                private companion object {}
                private object NamedCompanion
            }
        """.trimIndent()))

        assertEquals(
            setOf(
                "fixture.Root",
                "fixture.Root\$NestedEnum",
                "fixture.Root\$NestedInterface",
                "fixture.Root\$NestedObject",
                "fixture.Root\$NestedDataObject",
                "fixture.Root\$NestedSealed",
                "fixture.Root\$NestedAbstract",
                "fixture.Root\$NestedInner",
                "fixture.Root\$NestedValue",
                "fixture.Root\$NestedAnnotation",
                "fixture.Root\$NestedFunctional",
                "fixture.Root\$Companion",
                "fixture.Root\$NamedCompanion",
            ),
            discovered,
        )
    }

    @Test fun kotlinDeclarationReaderRejectsCompiledUnmodifiedLocalClassAtItsHeader() {
        assertFixtureSourceRejected("class Local")
    }

    @Test fun kotlinDeclarationReaderRejectsCompiledUnicodeAndEscapedLocalClassesAtTheirCompleteHeaders() {
        assertFixtureSourceRejected(
            "class 局部",
            "class Local",
            expectedMessageFragment = "class 局部",
        )
        assertFixtureSourceRejected(
            "class `escaped local`",
            "class Local",
            "class 局部",
            expectedMessageFragment = "class `escaped local`",
        )
    }

    @Test fun kotlinDeclarationReaderDerivesCompleteUnicodeOwnerNames() {
        assertEquals(
            setOf("fixture.包.根"),
            sourcePrivateTypes(fixtureSource("unicode-top-level.kt", """
                package fixture.包
                private class 根
            """.trimIndent())),
        )
        assertEquals(
            setOf("fixture.包.根", "fixture.包.根\$内部"),
            sourcePrivateTypes(fixtureSource("unicode-nested.kt", """
                package fixture.包
                private class 根 { private class 内部 }
            """.trimIndent())),
        )
        assertEquals(
            setOf("fixture.Escaped Owner"),
            sourcePrivateTypes(fixtureSource("escaped-owner.kt", """
                package fixture
                private class `Escaped Owner`
            """.trimIndent())),
        )
    }

    @Test fun kotlinDeclarationReaderRejectsMalformedClassLikeHeadersInsteadOfSkippingThem() {
        assertSourceRejected("missing-name.kt", """
            package fixture
            private class
        """.trimIndent(), "class", "unsupported class-like header")
        assertSourceRejected("unterminated-escaped-name.kt", """
            package fixture
            private class `unterminated
        """.trimIndent(), "class `unterminated", "unsupported class-like header")
    }

    @Test fun kotlinDeclarationReaderRejectsCompiledNestedAndExpressionScopedClassesAtTheirHeaders() {
        assertFixtureSourceRejected("class NestedLocal", "class Local")
        assertFixtureSourceRejected("class LambdaLocal", "class Local", "class NestedLocal")
        assertFixtureSourceRejected(
            "class ObjectExpressionLocal",
            "class Local",
            "class NestedLocal",
            "class LambdaLocal",
        )
        assertFixtureSourceRejected(
            "class AccessorLocal",
            "class Local",
            "class NestedLocal",
            "class LambdaLocal",
            "class ObjectExpressionLocal",
        )
    }

    @Test fun kotlinDeclarationReaderRejectsCompilerRejectedLocalClassLikeFormsAsUnsupportedInput() {
        assertSourceRejected("local-enum-unsupported.kt", """
            package fixture
            fun outer() { enum class LocalEnum { Entry } }
        """.trimIndent(), "enum class LocalEnum", "LocalEnum")
        assertSourceRejected("local-object-unsupported.kt", """
            package fixture
            fun outer() { object LocalObject {} }
        """.trimIndent(), "object LocalObject")
        assertSourceRejected("local-interface-unsupported.kt", """
            package fixture
            fun outer() { interface LocalInterface }
        """.trimIndent(), "interface LocalInterface")
    }

    @Test fun kotlinDeclarationReaderRejectsUnsupportedPrivateHeaders() {
        assertSourceRejected("unsupported.kt", """
            package fixture
            private record class Unsupported
        """.trimIndent(), "private record class Unsupported", "unsupported non-public class-like header")
    }

    @Test fun stagedAarAllowsFacadeButDeniesEveryPhasePrivateImplementationType() {
        val workspace = Files.createTempDirectory("agent-sdk-aar-consumer")
        try {
            val classesJar = extractReleaseClassesJar(workspace)
            assertEquals(
                PRIVATE_TYPE_MANIFEST,
                (declaredPrivateSourceTypes() - PUBLIC_JVM_EXCEPTIONS)
                    .filter { it.startsWith("io.github.ole.agentsdk.android.") }
                    .toSet(),
            )
            assertEquals(TEST_SOURCE_CONTROLS, TEST_SOURCE_CONTROLS.filter { it.startsWith("io.github.ole.agentsdk.android.") }.toSet())
            assertPublicRoomException(classesJar)

            val classpath = listOf(
                classesJar,
                codeSource(Context::class.java),
            ).joinToString(System.getProperty("path.separator"))

            assertCompiles(
                workspace,
                classpath,
                "FacadeControl",
                """
                    import io.github.ole.agentsdk.android.AppFunctionSdk;
                    import io.github.ole.agentsdk.api.AppFunctionSdkClient;
                    class FacadeControl {
                      AppFunctionSdkClient client(android.content.Context context) {
                        return AppFunctionSdk.create(context);
                      }
                    }
                """.trimIndent(),
                expected = true,
            )

            PRIVATE_TYPE_MANIFEST.forEach { privateType ->
                assertAbsentOrNonPublic(classesJar, privateType)
                val output = assertCompiles(
                    workspace,
                    classpath,
                    "Denied${privateType.substringAfterLast('.').replace('$', '_')}",
                    deniedConsumerSource(privateType),
                    expected = false,
                )
                assertTrue("Compiler output must identify denied type $privateType: $output", output.contains(privateType.substringAfterLast('.')))
            }
        } finally {
            Files.walk(workspace).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists) }
        }
    }

    private fun declaredPrivateSourceTypes(): Set<String> = Files.walk(Path.of("src/main")).use { paths ->
        paths.filter { it.toString().endsWith(".kt") || it.toString().endsWith(".java") }
            .flatMap { source -> sourcePrivateTypes(source).stream() }.toList().toSet()
    }

    /** Derives binary FQCNs, including nested `$` paths, from every Android production source. */
    private fun sourcePrivateTypes(source: Path): Set<String> {
        val text = Files.readString(source)
        if (source.toString().endsWith(".java")) {
            val packageName = PACKAGE_DECLARATION.find(text)?.groupValues?.get(1)
                ?: error("Missing package declaration: $source")
            return javaPackagePrivateTypes(text, packageName)
        }
        return KotlinPrivateTypeReader(source, text).read()
    }

    private fun javaPackagePrivateTypes(text: String, packageName: String): Set<String> =
        JAVA_PACKAGE_PRIVATE_TYPE.findAll(text).mapTo(linkedSetOf()) { "$packageName.${it.groupValues[1]}" }

    /**
     * A deliberately small, fail-closed Kotlin declaration reader for this artifact-boundary
     * inventory. It accepts only class-like owners with supported modifier/header forms and never
     * invents a JVM path for a declaration below a local, lambda, or object-expression scope.
     */
    private class KotlinPrivateTypeReader(
        private val source: Path,
        rawText: String,
    ) {
        private val text = maskCommentsAndLiterals(rawText)
        private val tokens = tokenize(text)
        private val packageName = packageName()
        private val types = linkedSetOf<String>()
        private val scopes = ArrayDeque<ScopeKind>()
        private val ownerAtBrace = mutableMapOf<Int, TypeOwner>()

        fun read(): Set<String> {
            var index = 0
            while (index < tokens.size) {
                val token = tokens[index]
                when (token.text) {
                    "}" -> if (scopes.isNotEmpty()) scopes.removeLast()
                    "{" -> scopes.addLast(ownerAtBrace[index] ?: inferredBlockScope(index))
                    else -> readDeclaration(index)?.let { declaration ->
                        if (scopes.any { it !is TypeOwner }) {
                            fail(token.offset, "class-like declaration ${declaration.header} is local or expression-scoped")
                        }
                        val inheritedPrivate = scopes.filterIsInstance<TypeOwner>().any { it.effectiveNonPublic }
                        val effectivePrivate = declaration.directNonPublic || inheritedPrivate
                        if (effectivePrivate) {
                            val owners = scopes.filterIsInstance<TypeOwner>().joinToString("$") { it.name }
                            types += "$packageName.${listOf(owners, declaration.name).filter(String::isNotEmpty).joinToString("$")}"
                        }
                        declaration.bodyBrace?.let { body ->
                            ownerAtBrace[body] = TypeOwner(declaration.name, effectivePrivate)
                        }
                        index = declaration.endExclusive - 1
                    } ?: rejectUnsupportedNonPublicHeader(index)
                }
                index += 1
            }
            return types
        }

        private fun readDeclaration(start: Int): Declaration? {
            var index = start
            while (tokens.getOrNull(index)?.text == "@") index = skipAnnotation(index)
            val modifiers = linkedSetOf<String>()
            while (tokens.getOrNull(index)?.text in MODIFIERS) modifiers += tokens[index++].text
            val kind = tokens.getOrNull(index)?.text ?: return null
            val directNonPublic = "private" in modifiers || "internal" in modifiers
            if (kind == "typealias") return null // Known non-emitting source form.
            val isCompanion = "companion" in modifiers
            if (isCompanion) {
                if (kind != "object") return null
                val named = tokens.getOrNull(index + 1)?.identifier
                val name = named?.name ?: "Companion"
                val body = bodyBraceAfter(index + if (named == null) 1 else 2)
                return Declaration(name, "object ${named?.raw ?: "Companion"}", directNonPublic, body, index + if (named == null) 1 else 2)
            }
            if (kind !in TYPE_KINDS) return null
            if (kind == "object" && tokens.getOrNull(index + 1)?.identifier == null) return null
            if (tokens.getOrNull(index + 1)?.text in NON_HEADER_FOLLOWERS) return null
            val name = tokens.getOrNull(index + 1)?.identifier
                ?: fail(tokens[index].offset, "unsupported class-like header")
            val body = bodyBraceAfter(index + 2)
            return Declaration(name.name, "$kind ${name.raw}", directNonPublic, body, index + 2)
        }

        private fun rejectUnsupportedNonPublicHeader(start: Int) {
            var index = start
            while (tokens.getOrNull(index)?.text == "@") index = skipAnnotation(index)
            var directNonPublic = false
            while (tokens.getOrNull(index)?.text in MODIFIERS) {
                directNonPublic = directNonPublic || tokens[index].text in NON_PUBLIC_MODIFIERS
                index += 1
            }
            val inheritedPrivate = scopes.filterIsInstance<TypeOwner>().any { it.effectiveNonPublic }
            if ((directNonPublic || inheritedPrivate) && tokens.getOrNull(index)?.text == "record" && tokens.getOrNull(index + 1)?.text == "class") {
                fail(tokens[start].offset, "unsupported non-public class-like header")
            }
        }

        private fun bodyBraceAfter(start: Int): Int? {
            var index = start
            var parentheses = 0
            while (index < tokens.size) {
                when (tokens[index].text) {
                    "(" -> parentheses += 1
                    ")" -> parentheses -= 1
                    "{" -> if (parentheses == 0) return index
                    "}", ";" -> if (parentheses == 0) return null
                }
                if (parentheses == 0 && tokens[index].text in DECLARATION_BOUNDARY_TOKENS) return null
                index += 1
            }
            return null
        }

        private fun skipAnnotation(start: Int): Int {
            var index = start + 1
            while (tokens.getOrNull(index)?.identifier != null || tokens.getOrNull(index)?.text == ".") index += 1
            if (tokens.getOrNull(index)?.text != "(") return index
            var depth = 0
            do {
                if (tokens[index].text == "(") depth += 1
                if (tokens[index].text == ")") depth -= 1
                index += 1
            } while (index < tokens.size && depth > 0)
            return index
        }

        private fun inferredBlockScope(openBrace: Int): ScopeKind {
            val header = tokens.subList(maxOf(0, openBrace - 12), openBrace).map { it.text }
            return when {
                "object" in header -> ObjectExpression
                "fun" in header || "get" in header || "set" in header -> FunctionOrAccessor
                "=" in header || "->" in header -> Lambda
                else -> OrdinaryBlock
            }
        }

        private fun packageName(): String {
            val packageIndex = tokens.indexOfFirst { it.text == "package" }
            if (packageIndex < 0) error("Missing package declaration: $source")
            var index = packageIndex + 1
            val segments = mutableListOf<String>()
            val first = tokens.getOrNull(index++)?.identifier ?: error("Missing package declaration: $source")
            segments += first.name
            while (tokens.getOrNull(index)?.text == ".") {
                val next = tokens.getOrNull(index + 1)?.identifier
                    ?: error("Malformed package declaration: $source")
                segments += next.name
                index += 2
            }
            return segments.joinToString(".")
        }

        private fun fail(offset: Int, reason: String): Nothing {
            val line = text.substring(0, offset).count { it == '\n' } + 1
            val column = offset - text.lastIndexOf('\n', offset - 1)
            throw IllegalArgumentException("$source:$line:$column: $reason")
        }

        private data class Token(val text: String, val offset: Int, val identifier: Identifier? = null)
        private data class Identifier(val name: String, val raw: String)
        private data class Declaration(val name: String, val header: String, val directNonPublic: Boolean, val bodyBrace: Int?, val endExclusive: Int)
        private sealed interface ScopeKind
        private data class TypeOwner(val name: String, val effectiveNonPublic: Boolean) : ScopeKind
        private data object FunctionOrAccessor : ScopeKind
        private data object Lambda : ScopeKind
        private data object ObjectExpression : ScopeKind
        private data object OrdinaryBlock : ScopeKind

        private companion object {
            private val TYPE_KINDS = setOf("class", "interface", "object")
            private val NON_HEADER_FOLLOWERS = setOf(".", ":", ")", ",")
            private val NON_PUBLIC_MODIFIERS = setOf("private", "internal")
            private val MODIFIERS = setOf(
                "private", "internal", "public", "protected", "data", "sealed", "abstract", "inner",
                "value", "annotation", "enum", "fun", "companion", "open", "final", "expect", "actual",
            )
            private val DECLARATION_BOUNDARY_TOKENS = setOf("@", "fun")

            /**
             * Tokenizes the Kotlin subset used by this source inventory without normalizing names.
             * Regular identifiers use Unicode code points; escaped names keep their raw backticks
             * for exact diagnostics while exposing their compiler-facing segment separately.
             */
            private fun tokenize(source: String): List<Token> {
                val result = mutableListOf<Token>()
                var index = 0
                while (index < source.length) {
                    when {
                        source.startsWith("->", index) -> {
                            result += Token("->", index)
                            index += 2
                        }
                        source[index] in "@{}()=;:,." -> {
                            result += Token(source[index].toString(), index)
                            index += 1
                        }
                        source[index] == '`' -> {
                            val end = source.indexOf('`', index + 1)
                            if (end > index + 1 && isSupportedEscapedIdentifier(source, index + 1, end)) {
                                val raw = source.substring(index, end + 1)
                                result += Token(raw, index, Identifier(raw.substring(1, raw.length - 1), raw))
                                index = end + 1
                            } else {
                                result += Token("`", index)
                                index += 1
                            }
                        }
                        else -> {
                            val codePoint = Character.codePointAt(source, index)
                            if (isRegularIdentifierStart(codePoint)) {
                                val start = index
                                index += Character.charCount(codePoint)
                                while (index < source.length) {
                                    val part = Character.codePointAt(source, index)
                                    if (!isRegularIdentifierPart(part)) break
                                    index += Character.charCount(part)
                                }
                                val raw = source.substring(start, index)
                                result += Token(raw, start, Identifier(raw, raw))
                            } else {
                                index += Character.charCount(codePoint)
                            }
                        }
                    }
                }
                return result
            }

            private fun isRegularIdentifierStart(codePoint: Int): Boolean =
                codePoint == '_'.code || Character.isUnicodeIdentifierStart(codePoint)

            private fun isRegularIdentifierPart(codePoint: Int): Boolean =
                codePoint == '_'.code || Character.isUnicodeIdentifierPart(codePoint)

            private fun isSupportedEscapedIdentifierCodePoint(codePoint: Int): Boolean =
                codePoint != '.'.code && codePoint != '/'.code && codePoint != '['.code &&
                    codePoint != ']'.code && codePoint != '<'.code && codePoint != '>'.code &&
                    codePoint != ':'.code && codePoint != '\\'.code && codePoint != '\n'.code && codePoint != '\r'.code

            private fun isSupportedEscapedIdentifier(source: String, start: Int, endExclusive: Int): Boolean {
                var index = start
                while (index < endExclusive) {
                    val codePoint = Character.codePointAt(source, index)
                    if (!isSupportedEscapedIdentifierCodePoint(codePoint)) return false
                    index += Character.charCount(codePoint)
                }
                return true
            }

            /** Replaces comments and literal bodies with spaces while retaining source offsets. */
            private fun maskCommentsAndLiterals(source: String): String {
                val masked = source.toCharArray()
                var index = 0
                fun blank(at: Int) { if (masked[at] != '\n') masked[at] = ' ' }
                while (index < masked.size) {
                    when {
                        index + 1 < masked.size && masked[index] == '/' && masked[index + 1] == '/' -> {
                            while (index < masked.size && masked[index] != '\n') blank(index++)
                        }
                        index + 1 < masked.size && masked[index] == '/' && masked[index + 1] == '*' -> {
                            blank(index++); blank(index++)
                            while (index + 1 < masked.size && !(masked[index] == '*' && masked[index + 1] == '/')) blank(index++)
                            if (index < masked.size) blank(index++)
                            if (index < masked.size) blank(index++)
                        }
                        masked[index] == '"' -> {
                            val triple = index + 2 < masked.size && masked[index + 1] == '"' && masked[index + 2] == '"'
                            repeat(if (triple) 3 else 1) { blank(index++) }
                            while (index < masked.size) {
                                if (triple && index + 2 < masked.size && masked[index] == '"' && masked[index + 1] == '"' && masked[index + 2] == '"') {
                                    repeat(3) { blank(index++) }; break
                                }
                                if (!triple && masked[index] == '"' && (index == 0 || masked[index - 1] != '\\')) { blank(index++); break }
                                blank(index++)
                            }
                        }
                        masked[index] == '\'' -> {
                            blank(index++)
                            while (index < masked.size && masked[index] != '\n') {
                                val closing = masked[index] == '\'' && masked[index - 1] != '\\'
                                blank(index++)
                                if (closing) break
                            }
                        }
                        else -> index += 1
                    }
                }
                return String(masked)
            }
        }
    }

    private fun fixtureSource(name: String, source: String): Path {
        val directory = Files.createTempDirectory("kotlin-declaration-fixture")
        return directory.resolve(name).also { Files.writeString(it, source) }
    }

    private fun assertFixtureSourceRejected(header: String, vararg maskedHeaders: String) {
        assertFixtureSourceRejected(header, *maskedHeaders, expectedMessageFragment = header)
    }

    private fun assertFixtureSourceRejected(
        header: String,
        vararg maskedHeaders: String,
        expectedMessageFragment: String,
    ) {
        val fixture = Path.of("src/test/kotlin/io/github/ole/agentsdk/android/KotlinLocalDeclarationFixture.kt")
        val source = Files.readString(fixture)
        var parserInput = source
        (FIXTURE_LOCAL_HEADERS.filter { it != header } + maskedHeaders).distinct().forEach { maskedHeader ->
            val start = parserInput.indexOf(maskedHeader)
            check(start >= 0) { "Missing fixture header $maskedHeader" }
            parserInput = parserInput.replaceRange(start, start + maskedHeader.length, " ".repeat(maskedHeader.length))
        }
        assertSourceRejected(fixture, parserInput, header, expectedMessageFragment)
    }

    private fun assertSourceRejected(
        name: String,
        source: String,
        header: String,
        expectedMessageFragment: String = header.substringAfterLast(' '),
    ) = assertSourceRejected(fixtureSource(name, source), source, header, expectedMessageFragment)

    private fun assertSourceRejected(
        source: Path,
        sourceText: String,
        header: String,
        expectedMessageFragment: String = header.substringAfterLast(' '),
    ) {
        val failure = try {
            KotlinPrivateTypeReader(source, sourceText).read()
            null
        } catch (error: IllegalArgumentException) {
            error
        }
        if (failure == null) fail("Expected $source to be rejected with its source location")
        val message = checkNotNull(failure).message.orEmpty()
        val headerOffset = sourceText.indexOf(header)
        check(headerOffset >= 0) { "Missing source header $header" }
        val expectedLine = sourceText.substring(0, headerOffset).count { it == '\n' } + 1
        val expectedColumn = headerOffset - sourceText.lastIndexOf('\n', headerOffset - 1)
        assertTrue("Failure must identify $source: $message", message.contains(source.toString()))
        assertTrue("Failure must identify header $header: $message", message.contains(expectedMessageFragment))
        assertTrue(
            "Failure must include exact header location $expectedLine:$expectedColumn: $message",
            message.contains(":$expectedLine:$expectedColumn:"),
        )
    }

    private fun extractReleaseClassesJar(workspace: Path): Path {
        val aar = Path.of("build", "outputs", "aar", "agent-sdk-api-release.aar")
        check(Files.exists(aar)) { "Release AAR must be assembled before consumer compilation: $aar" }
        val classesJar = workspace.resolve("classes.jar")
        ZipFile(aar.toFile()).use { archive ->
            archive.getInputStream(checkNotNull(archive.getEntry("classes.jar"))).use { Files.copy(it, classesJar) }
        }
        return classesJar
    }

    private fun codeSource(type: Class<*>): Path = Path.of(type.protectionDomain.codeSource.location.toURI())

    private fun deniedConsumerSource(type: String): String = "import $type; class Denied { Class<?> type = $type.class; }"

    private fun assertAbsentOrNonPublic(classesJar: Path, type: String) {
        ZipFile(classesJar.toFile()).use { archive ->
            val entry = archive.getEntry(type.replace('.', '/') + ".class")
            if (entry == null) {
                assertTrue(
                    "Release classes.jar omits $type without exact current-build R8 removal or rewrite evidence",
                    hasExactShrinkingEvidence(type),
                )
                return
            }
            val bytes = archive.getInputStream(entry).readBytes()
            val accessFlags = classAccessFlags(bytes)
            assertFalse(
                "Release AAR exposes private type $type as Java-resolvable public bytecode",
                accessFlags and ACC_PUBLIC == ACC_PUBLIC && accessFlags and ACC_SYNTHETIC != ACC_SYNTHETIC,
            )
        }
    }

    private fun hasExactShrinkingEvidence(type: String): Boolean {
        val usage = Path.of("build", "outputs", "mapping", "release", "usage.txt")
        check(Files.exists(usage)) { "Release R8 usage report is required for missing $type: $usage" }
        val removed = Files.readAllLines(usage).any { line ->
            val trimmed = line.trim()
            trimmed == type || trimmed.startsWith("$type:")
        }
        if (removed) return true
        val mapping = Path.of("build", "outputs", "mapping", "release", "mapping.txt")
        check(Files.exists(mapping)) { "Release R8 mapping is required for missing $type: $mapping" }
        return Files.readAllLines(mapping).any { line -> line.startsWith("$type -> ") }
    }

    private fun assertPublicRoomException(classesJar: Path) {
        val type = PUBLIC_JVM_EXCEPTIONS.single()
        ZipFile(classesJar.toFile()).use { archive ->
            val entry = checkNotNull(archive.getEntry(type.replace('.', '/') + ".class")) {
                "Room runtime exception must remain in the staged release artifact: $type"
            }
            val bytes = archive.getInputStream(entry).readBytes()
            val accessFlags = classAccessFlags(bytes)
            assertTrue("Room database exception must stay JVM-public for generated lookup", accessFlags and ACC_PUBLIC == ACC_PUBLIC)
        }
    }

    private fun classAccessFlags(bytes: ByteArray): Int {
        var offset = 10
        var entry = 1
        val constantPoolCount = ((bytes[8].toInt() and 0xff) shl 8) or (bytes[9].toInt() and 0xff)
        while (entry < constantPoolCount) {
            when (bytes[offset++].toInt() and 0xff) {
                1 -> {
                    val length = ((bytes[offset].toInt() and 0xff) shl 8) or (bytes[offset + 1].toInt() and 0xff)
                    offset += 2 + length
                }
                3, 4 -> offset += 4
                5, 6 -> { offset += 8; entry += 1 }
                7, 8, 16, 19, 20 -> offset += 2
                9, 10, 11, 12, 17, 18 -> offset += 4
                15 -> offset += 3
                else -> error("Unsupported class-file constant pool tag")
            }
            entry += 1
        }
        return ((bytes[offset].toInt() and 0xff) shl 8) or (bytes[offset + 1].toInt() and 0xff)
    }

    private fun assertCompiles(workspace: Path, classpath: String, name: String, source: String, expected: Boolean): String {
        val sourceFile = workspace.resolve("$name.java")
        Files.writeString(sourceFile, source)
        val output = ByteArrayOutputStream()
        val exitCode = ToolProvider.findFirst("javac").orElseThrow().run(
            PrintWriter(output, true), PrintWriter(output, true), "-classpath", classpath, sourceFile.toString(),
        )
        assertEquals("Unexpected compiler result for $name: ${output.toString(Charsets.UTF_8)}", expected, exitCode == 0)
        return output.toString(Charsets.UTF_8)
    }

    private companion object {
        private val PACKAGE_DECLARATION = Regex("(?m)^package\\s+([\\w.]+)")
        private val JAVA_PACKAGE_PRIVATE_TYPE = Regex("^\\s*(?:abstract\\s+)?class\\s+(\\w+)")
        private const val ACC_PUBLIC = 0x0001
        private const val ACC_SYNTHETIC = 0x1000
        /** Room requires generated reflection construction; never add another exception here. */
        private val PUBLIC_JVM_EXCEPTIONS = setOf(
            "io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase",
        )
        // This maintained manifest is checked against all Android production source paths before
        // probing. Test-only controls are a separate unavailable-consumer category.
        private val PRIVATE_TYPE_MANIFEST = """
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationCoordinator
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationDependencies
            io.github.ole.agentsdk.android.internal.invocation.ProductionAndroidInvocationDependencies
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARCapturePlan
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARCapturePlanDOLLARCompanion
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalObservation
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalObserver
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARExecutor
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARTerminalScheduler
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARElapsedClock
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARSystemElapsedClock
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARHandlerTerminalScheduler
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridgeDOLLARCapturedPayload
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoderDOLLARResult
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoderDOLLARResultDOLLAREncoded
            io.github.ole.agentsdk.android.internal.invocation.AndroidArgumentEncoderDOLLARResultDOLLARRejected
            io.github.ole.agentsdk.android.internal.invocation.AndroidResultDecoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidResultDecoderDOLLARDecoder
            io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationPlatformBridge
            io.github.ole.agentsdk.android.internal.SelectionResolution
            io.github.ole.agentsdk.android.internal.SelectionResolutionDOLLARSelected
            io.github.ole.agentsdk.android.internal.SelectionResolutionDOLLARNotIssued
            io.github.ole.agentsdk.android.internal.SelectionResolutionDOLLARDisabled
            io.github.ole.agentsdk.android.internal.SelectionResolutionDOLLARUnsupportedScope
            io.github.ole.agentsdk.android.internal.SelectionResolutionDOLLARCompanion
            io.github.ole.agentsdk.android.internal.AndroidWorkflowBackend
            io.github.ole.agentsdk.android.internal.AndroidSdkClientComposition
            io.github.ole.agentsdk.android.internal.AndroidSdkClientCompositionDOLLARAndroidWorkflowEngine
            io.github.ole.agentsdk.android.internal.StagedWorkflowClientAdapter
            io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARTestHooks
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARRouteGeneration
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARCompanion
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueItem
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueTerminal
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticControllerDOLLARQueueBarrier
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticEntity
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticDao
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticCursorCodec
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticCursorCodecDOLLARCursor
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticCursorCodecDOLLARCompanion
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
            io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStoreDOLLARCompanion
            io.github.ole.agentsdk.android.internal.authority.IssuedSelection
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistryDOLLARSnapshotWitness
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistryDOLLARSelectionWitness
            io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistryDOLLARCompanion
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupportDOLLARPackageEvidence
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupportDOLLARApi37ScopeReader
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupportDOLLARApi37StateReader
            io.github.ole.agentsdk.android.internal.authority.ExactRecheck
            io.github.ole.agentsdk.android.internal.authority.ExactRecheckDOLLARConfirmed
            io.github.ole.agentsdk.android.internal.authority.ExactRecheckDOLLARAvailability
            io.github.ole.agentsdk.android.internal.authority.ExactRecheckDOLLARStale
            io.github.ole.agentsdk.android.internal.authority.AndroidMetadataNormalizer
            io.github.ole.agentsdk.android.internal.authority.AndroidMetadataNormalizerDOLLARRetained
            io.github.ole.agentsdk.android.internal.authority.AndroidMetadataNormalizerDOLLAROutputBudget
            io.github.ole.agentsdk.android.internal.authority.DiscoveryFailureMapper
            io.github.ole.agentsdk.android.internal.authority.AndroidTestDiscovery
            io.github.ole.agentsdk.android.internal.authority.AndroidDiscoveryAuthority
        """.trimIndent().replace("DOLLAR", "$").lines().toSet()
        private val TEST_SOURCE_CONTROLS = setOf("io.github.ole.agentsdk.android.TestInvocationPlatform")
        private val FIXTURE_LOCAL_HEADERS = setOf(
            "class Local",
            "class 局部",
            "class `escaped local`",
            "class NestedLocal",
            "class LambdaLocal",
            "class ObjectExpressionLocal",
            "class AccessorLocal",
        )
    }
}
