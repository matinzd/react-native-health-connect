package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.units.Percentage
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.AggregationNotSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class ReactBodyFatRecordTest {
  private val adapter = ReactBodyFatRecord()

  @Test
  fun parseWriteRecord() {
    val record = JavaOnlyMap.of("time", "2026-01-01T08:00:00Z", "percentage", 21.5)

    val parsed = adapter.parseWriteRecord(JavaOnlyArray.of(record)).single()

    assertEquals(Instant.parse("2026-01-01T08:00:00Z"), parsed.time)
    assertEquals(21.5, parsed.percentage.value, 0.0)
  }

  @Test
  fun parseRecordShape() {
    val record = BodyFatRecord(
      time = Instant.parse("2026-01-01T08:00:00Z"),
      zoneOffset = ZoneOffset.ofHours(-5),
      percentage = Percentage(21.5),
      metadata = testMetadata,
    )

    assertEquals(
      mapOf(
        "time" to "2026-01-01T08:00:00Z",
        "zoneOffset" to mapOf("id" to "-05:00", "totalSeconds" to -18000),
        "percentage" to 21.5,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(record),
    )
  }

  @Test
  fun aggregationIsNotSupported() {
    assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateRequest(aggregateOptions()) }
    assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateGroupByDurationRequest(aggregateOptions()) }
    assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateGroupByPeriodRequest(aggregateOptions()) }
    assertThrows(AggregationNotSupported::class.java) { adapter.parseAggregationResultGroupedByDuration(emptyList()) }
    assertThrows(AggregationNotSupported::class.java) { adapter.parseAggregationResultGroupedByPeriod(emptyList()) }
  }
}
