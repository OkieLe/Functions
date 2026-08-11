package io.github.ole.functions.api

import io.github.ole.functions.api.diagnostics.DEFAULT_DIAGNOSTIC_HISTORY_LIMIT
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.functions.api.diagnostics.DiagnosticRecord
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.diagnostics.MAX_DIAGNOSTIC_HISTORY_LIMIT
import io.github.ole.functions.api.diagnostics.normalizeDiagnosticHistoryLimit
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.invocation.ResultEnvelope

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationModelsTest {
    private val json = Json { encodeDefaults = true }

    @Test fun everyClosedOutcomeRoundTripsWithItsStableCode() {
        val outcome = InvocationOutcome.Success(ResultEnvelope())
        assertEquals(outcome, json.decodeFromString(
            InvocationOutcome.serializer(), json.encodeToString(
                InvocationOutcome.serializer(), outcome)))
    }

    @Test fun diagnosticRecordRoundTripsOnlyTheFixedRedactedAllowlist() {
        val record = DiagnosticRecord(
            "correlation",
            "com.example.target",
            "create",
            DiagnosticOutcomeCategory.Success,
            123L,
            "SUCCESS",
            "Terminal invocation recorded: SUCCESS"
        )
        val encoded = json.encodeToString(DiagnosticRecord.serializer(), record)
        assertEquals(record, json.decodeFromString(DiagnosticRecord.serializer(), encoded))
        assertFalse(encoded.contains("payload")); assertFalse(encoded.contains("transport"))
        assertEquals(setOf("correlationId", "packageName", "functionId", "outcomeCategory", "terminalCompletedAtEpochMillis", "diagnosticCode", "diagnosticMessage"),
            (0 until DiagnosticRecord.serializer().descriptor.elementsCount).map(DiagnosticRecord.serializer().descriptor::getElementName).toSet())
    }

    @Test fun configurationIsDisabledWithoutNamespaceAndRejectsUnsafeNamespaces() {
        assertFalse(DiagnosticsConfiguration().enabled)
        assertTrue(DiagnosticsConfiguration("host/client").enabled)
        assertThrows(IllegalArgumentException::class.java) { DiagnosticsConfiguration(" ") }
    }

    @Test fun historyResultHasUnavailableBranchAndNormalizesLimit() {
        assertEquals(
            DiagnosticHistoryResult.Unavailable, json.decodeFromString(
                DiagnosticHistoryResult.serializer(), json.encodeToString(DiagnosticHistoryResult.serializer(), DiagnosticHistoryResult.Unavailable)))
        assertEquals(DEFAULT_DIAGNOSTIC_HISTORY_LIMIT, normalizeDiagnosticHistoryLimit(0))
        assertEquals(MAX_DIAGNOSTIC_HISTORY_LIMIT, normalizeDiagnosticHistoryLimit(999))
    }
}
