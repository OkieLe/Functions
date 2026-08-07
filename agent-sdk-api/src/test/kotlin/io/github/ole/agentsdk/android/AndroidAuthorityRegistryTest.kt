package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.android.internal.authority.AndroidAuthorityRegistry
import io.github.ole.agentsdk.api.schema.CallableContract
import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAuthorityRegistryTest {
    @Test fun mutableAuthorityStateHasExplicitSynchronizationBoundaries() {
        val registry = File("src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt").readText()
        val authority = File("src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt").readText()

        listOf("record", "issue", "descriptorFor", "rawMetadataFor").forEach { method ->
            assertTrue("Registry method $method must synchronize identity-state access", registry.contains("@Synchronized\n    fun $method"))
        }
        assertTrue(authority.contains("private val lock = Any()"))
        assertTrue(authority.contains("synchronized(lock)"))
    }

    @Test fun concurrentRegistryAdmissionRetainsEverySelectionBelowTheSnapshotLimit() {
        val registry = AndroidAuthorityRegistry(maxSnapshots = 64)
        val start = CountDownLatch(1)
        val completed = CountDownLatch(32)
        val failure = AtomicReference<Throwable?>(null)

        repeat(32) { index ->
            Thread {
                try {
                    val descriptor = FunctionDescriptor.fromContract(
                        CallableContract("com.example.target$index", "create", FunctionScope.GLOBAL, true, CallableMetadata()),
                    )
                    val snapshot = PackageSnapshot.create("com.example.target$index", listOf(descriptor), emptyList())
                    assertTrue(start.await(2, TimeUnit.SECONDS))
                    registry.record(snapshot, mapOf(descriptor to TestInvocationPlatform.metadata()))
                    val selection = checkNotNull(registry.issue(snapshot, descriptor))
                    assertSame(descriptor, registry.descriptorFor(selection))
                    assertSame(TestInvocationPlatform.metadata().javaClass, registry.rawMetadataFor(selection)?.javaClass)
                } catch (error: Throwable) {
                    failure.compareAndSet(null, error)
                } finally {
                    completed.countDown()
                }
            }.start()
        }

        start.countDown()
        assertTrue(completed.await(5, TimeUnit.SECONDS))
        failure.get()?.let { throw AssertionError("Concurrent registry operation failed", it) }
        assertEquals(0, completed.count)
    }
}
