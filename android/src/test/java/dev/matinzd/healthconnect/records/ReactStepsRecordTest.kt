package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset

class ReactStepsRecordTest {
  private val adapter = ReactStepsRecord()
  private val start = Instant.parse("2026-01-01T00:00:00Z")
  private val end = Instant.parse("2026-01-02T00:00:00Z")

  @Test
  fun parseWriteRecord() {
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T01:00:00Z",
      "count", 12345.0,
      "metadata", JavaOnlyMap.of(
        "clientRecordId", "client-1",
        "clientRecordVersion", 3.0,
        "recordingMethod", Metadata.RECORDING_METHOD_MANUAL_ENTRY,
      ),
    )

    val parsed = adapter.parseWriteRecord(JavaOnlyArray.of(record)).single()

    assertEquals(start, parsed.startTime)
    assertEquals(Instant.parse("2026-01-01T01:00:00Z"), parsed.endTime)
    assertEquals(12345L, parsed.count)
    assertEquals("client-1", parsed.metadata.clientRecordId)
    assertEquals(3L, parsed.metadata.clientRecordVersion)
    assertEquals(Metadata.RECORDING_METHOD_MANUAL_ENTRY, parsed.metadata.recordingMethod)
  }

  @Test
  fun parseWriteRecordKeepsZoneOffsets() {
    val parsed = adapter.writeOne(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T01:00:00Z",
      "startZoneOffset", JavaOnlyMap.of("id", "+09:00", "totalSeconds", 32400.0),
      "endZoneOffset", JavaOnlyMap.of("id", "-05:00", "totalSeconds", -18000.0),
      "count", 10.0,
    )

    assertEquals(ZoneOffset.ofHours(9), parsed.startZoneOffset)
    assertEquals(ZoneOffset.ofHours(-5), parsed.endZoneOffset)
  }

  @Test
  fun parseWriteRecordWithoutZoneOffsetsLeavesThemNull() {
    val parsed = adapter.writeOne(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T01:00:00Z",
      "count", 10.0,
    )

    assertEquals(null, parsed.startZoneOffset)
    assertEquals(null, parsed.endZoneOffset)
  }

  @Test
  fun parseRecordShape() {
    val record = StepsRecord(
      startTime = start,
      startZoneOffset = ZoneOffset.ofHours(2),
      endTime = end,
      endZoneOffset = null,
      // Health Connect caps a record's count at 1,000,000. Large Long values are covered by
      // clientRecordVersion in the metadata.
      count = 1_000_000,
      metadata = testMetadata,
    )

    assertEquals(
      mapOf(
        "startTime" to "2026-01-01T00:00:00Z",
        "endTime" to "2026-01-02T00:00:00Z",
        "startZoneOffset" to mapOf("id" to "+02:00", "totalSeconds" to 7200),
        "endZoneOffset" to null,
        "count" to 1_000_000.0,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(record),
    )
  }

  @Test
  fun aggregateRequestsUseCountTotal() {
    val metrics = setOf(StepsRecord.COUNT_TOTAL)
    val origins = setOf(DataOrigin("com.example.app"))
    val zone = ZoneId.systemDefault()

    assertEquals(
      AggregateRequest(metrics, TimeRangeFilter.between(start, end), origins),
      adapter.getAggregateRequest(aggregateOptions()),
    )
    assertEquals(
      AggregateGroupByDurationRequest(metrics, TimeRangeFilter.between(start, end), Duration.ofHours(1), origins),
      adapter.getAggregateGroupByDurationRequest(aggregateOptions()),
    )
    assertEquals(
      AggregateGroupByPeriodRequest(
        metrics,
        TimeRangeFilter.between(start.atZone(zone).toLocalDateTime(), end.atZone(zone).toLocalDateTime()),
        Period.ofDays(1),
        origins,
      ),
      adapter.getAggregateGroupByPeriodRequest(aggregateOptions()),
    )
  }
}
