package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap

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
