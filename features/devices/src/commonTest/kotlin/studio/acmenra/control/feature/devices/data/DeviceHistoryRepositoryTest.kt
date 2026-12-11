package studio.acmenra.control.feature.devices.data

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DeviceHistoryRepositoryTest {
    @Test
    fun scopesAndSortsReadingsWhilePreservingMissingAndZeroDiskUsage() =
        runTest {
            val snapshot = """{"captured_at":"2026-09-16T18:09:53Z","storage":{"usage_percent":48.1}}"""
            val first = event("one", "2026-09-16T18:09:53Z", snapshot = snapshot)
            val second = event("two", "2026-09-16T18:10:00Z")
            val repository =
                DeviceHistoryRepository { companyId, deviceId ->
                    assertEquals("company", companyId)
                    assertEquals("device", deviceId)
                    DeviceHistoryDocuments(
                        events = listOf(first, second, first, event("other", "2026-09-16T18:11:00Z", "other")),
                        telemetry =
                            listOf(
                                reading("2026-09-16T18:10:00Z", "null"),
                                reading("2026-09-16T18:12:00Z", "0"),
                                reading("2026-09-16T18:14:00Z", "99", "other"),
                            ),
                    )
                }

            val history = repository.load("company", "device")
            assertEquals(listOf("two", "one"), history.events.map { it.id })
            assertNull(history.events.first().snapshot)
            assertEquals(
                48.1,
                history.events
                    .last()
                    .snapshot
                    ?.storage
                    ?.usagePercent,
            )
            assertEquals(Instant.parse("2026-09-16T18:12:00Z"), history.latestTelemetry?.capturedAt)
            assertEquals(listOf(0.0, null), history.telemetry.map { it.health.storage?.usagePercent })
        }

    @Test
    fun appliesInclusiveServerThresholdsAndLeavesMissingMetricsUnclassified() =
        runTest {
            val repository =
                DeviceHistoryRepository { _, _ ->
                    DeviceHistoryDocuments(
                        events = emptyList(),
                        telemetry = emptyList(),
                        thresholdsJson =
                            """
                            {"health.storage.usage_percent":{"warning_at":65,"critical_at":80}}
                            """.trimIndent(),
                    )
                }

            val thresholds = repository.load("company", "device").thresholds
            val disk = thresholds.getValue("health.storage.usage_percent")
            assertNull(disk.severity(64.9))
            assertNull(disk.severity(null))
            assertEquals(MetricSeverity.WARNING, disk.severity(65.0))
            assertEquals(MetricSeverity.CRITICAL, disk.severity(80.0))
            assertNull(thresholds["health.cpu.usage_percent"])
        }

    private fun event(
        id: String,
        time: String,
        device: String = "device",
        snapshot: String = "null",
    ): String =
        """
        {
          "schema_version": "1.0",
          "device": {"id": "$device"},
          "event": {"id":"$id", "code":"ppe_missing", "occurred_at":"$time"},
          "device_snapshot": $snapshot
        }
        """.trimIndent()

    private fun reading(
        time: String,
        usage: String,
        device: String = "device",
    ): String =
        """
        {
          "schema_version": "1.0",
          "device": {"id": "$device"},
          "captured_at": "$time",
          "health": {"storage": {"usage_percent": $usage}}
        }
        """.trimIndent()
}
