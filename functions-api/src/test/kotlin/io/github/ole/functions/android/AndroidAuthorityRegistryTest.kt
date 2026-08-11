package io.github.ole.functions.android

import io.github.ole.functions.android.internal.authorization.AndroidSelectionRegistry
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.discovery.PackageSnapshot
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class AndroidSelectionRegistryTest {

    @Test fun repeatedSelectionReusesItsWitnessWithoutSuppressingAttempts() {
        val registry = AndroidSelectionRegistry()
        val descriptor = descriptor("reused")
        val snapshot = PackageSnapshot.create("com.example.reused", listOf(descriptor), emptyList())
        val attempts = AtomicInteger()
        registry.record(snapshot, mapOf(descriptor to TestInvocationPlatform.metadata()), attempts::incrementAndGet)

        val first = checkNotNull(registry.issue(snapshot, descriptor))
        val second = checkNotNull(registry.issue(snapshot, descriptor))

        assertSame(first, second)
        assertEquals(2, attempts.get())
    }

    @Test fun selectionObserverExpiresWithItsSnapshotWitness() {
        val registry = AndroidSelectionRegistry(maxSnapshots = 1)
        val first = descriptor("first")
        val second = descriptor("second")
        val firstSnapshot = PackageSnapshot.create("com.example.first", listOf(first), emptyList())
        val secondSnapshot = PackageSnapshot.create("com.example.second", listOf(second), emptyList())
        val attempts = AtomicInteger()

        registry.record(firstSnapshot, mapOf(first to TestInvocationPlatform.metadata()), attempts::incrementAndGet)
        registry.record(secondSnapshot, mapOf(second to TestInvocationPlatform.metadata()), attempts::incrementAndGet)

        assertEquals(null, registry.issue(firstSnapshot, first))
        assertEquals(0, attempts.get())
        assertTrue(registry.issue(secondSnapshot, second) != null)
        assertEquals(1, attempts.get())
    }

    @Test fun concurrentRegistryAdmissionRetainsEverySelectionBelowTheSnapshotLimit() {
        val registry = AndroidSelectionRegistry(maxSnapshots = 64)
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

    private fun descriptor(name: String) = FunctionDescriptor.fromContract(
        CallableContract("com.example.$name", "create", FunctionScope.GLOBAL, true, CallableMetadata()),
    )
}
