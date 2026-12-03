package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.AggregationNotSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import java.time.Duration
import java.time.Instant
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset

// Larger than Int.MAX_VALUE, so a value that goes through an Int would be truncated.
const val BIG_LONG = 5_000_000_000L

val testMetadata: Metadata = Metadata.manualEntry(
  clientRecordId = "client-1",
  clientRecordVersion = BIG_LONG,
  device = Device(type = Device.TYPE_PHONE, manufacturer = "Acme", model = "X1"),
)

// Health Connect sets id, dataOrigin and lastModifiedTime on write; these are the defaults.
val expectedMetadataMap: Map<String, Any?> = mapOf(
  "id" to "",
  "clientRecordId" to "client-1",
  "clientRecordVersion" to BIG_LONG.toDouble(),
  "dataOrigin" to "",
  "lastModifiedTime" to "1970-01-01T00:00:00Z",
  "device" to mapOf("type" to Device.TYPE_PHONE, "manufacturer" to "Acme", "model" to "X1"),
  "recordingMethod" to Metadata.RECORDING_METHOD_MANUAL_ENTRY,
  "manufacturer" to "Acme",
  "model" to "X1",
)

fun aggregateOptions(): JavaOnlyMap = JavaOnlyMap.of(
  "timeRangeFilter", JavaOnlyMap.of(
    "operator", "between",
    "startTime", "2026-01-01T00:00:00Z",
    "endTime", "2026-01-02T00:00:00Z",
  ),
  "timeRangeSlicer", JavaOnlyMap.of("duration", "HOURS", "period", "DAYS", "length", 1),
  "dataOriginFilter", JavaOnlyArray.of("com.example.app"),
)

// An aggregation result with no values: every metric falls back to its default.
val emptyAggregationResult = AggregationResult(emptyMap(), emptyMap(), setOf(DataOrigin("com.example.app")))

/** Asserts that the three aggregate requests built from [aggregateOptions] use [metrics]. */
fun assertAggregateRequests(adapter: ReactHealthRecordImpl<out Record>, metrics: Set<AggregateMetric<*>>) {
  val start = Instant.parse("2026-01-01T00:00:00Z")
  val end = Instant.parse("2026-01-02T00:00:00Z")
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

fun assertAggregationNotSupported(adapter: ReactHealthRecordImpl<out Record>) {
  assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateRequest(aggregateOptions()) }
  assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateGroupByDurationRequest(aggregateOptions()) }
  assertThrows(AggregationNotSupported::class.java) { adapter.getAggregateGroupByPeriodRequest(aggregateOptions()) }
  assertThrows(AggregationNotSupported::class.java) { adapter.parseAggregationResult(emptyAggregationResult) }
  assertThrows(AggregationNotSupported::class.java) { adapter.parseAggregationResultGroupedByDuration(emptyList()) }
  assertThrows(AggregationNotSupported::class.java) { adapter.parseAggregationResultGroupedByPeriod(emptyList()) }
}

/** Parses one JS record, given as alternating keys and values. */
fun <T : Record> ReactHealthRecordImpl<T>.writeOne(vararg keysAndValues: Any?): T =
  parseWriteRecord(JavaOnlyArray.of(JavaOnlyMap.of(*keysAndValues))).single()

// Metadata that convertMetadataFromJSMap builds when the JS record has none.
val defaultWriteMetadata: Metadata = Metadata.unknownRecordingMethod()

val testTime: Instant = Instant.parse("2026-01-01T08:00:00Z")
val testEndTime: Instant = Instant.parse("2026-01-01T09:00:00Z")
val testZoneOffset: ZoneOffset = ZoneOffset.ofHours(-5)
val testZoneOffsetMap = mapOf("id" to "-05:00", "totalSeconds" to -18000)

// The unit maps that the shared converters return for a missing value.
val zeroEnergyMap = mapOf("inCalories" to 0.0, "inJoules" to 0.0, "inKilocalories" to 0.0, "inKilojoules" to 0.0)
val zeroLengthMap = mapOf("inMeters" to 0.0, "inKilometers" to 0.0, "inMiles" to 0.0, "inInches" to 0.0, "inFeet" to 0.0)
val zeroMassMap = mapOf(
  "inGrams" to 0.0, "inKilograms" to 0.0, "inMilligrams" to 0.0,
  "inMicrograms" to 0.0, "inOunces" to 0.0, "inPounds" to 0.0,
)
val zeroPowerMap = mapOf("inWatts" to 0.0, "inKilocaloriesPerDay" to 0.0)
val zeroVelocityMap = mapOf("inKilometersPerHour" to 0.0, "inMetersPerSecond" to 0.0, "inMilesPerHour" to 0.0)
val zeroVolumeMap = mapOf("inLiters" to 0.0, "inFluidOuncesUs" to 0.0, "inMilliliters" to 0.0)

val testDataOrigins = listOf("com.example.app")
