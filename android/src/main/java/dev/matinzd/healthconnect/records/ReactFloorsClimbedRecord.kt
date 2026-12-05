package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.FloorsClimbedRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactFloorsClimbedRecord : ReactHealthRecordImpl<FloorsClimbedRecord>(
  "FloorsClimbed", FloorsClimbedRecord::class, setOf(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<FloorsClimbedRecord> {
    return records.toMapList().map {
      FloorsClimbedRecord(
        startTime = Instant.parse(it.getString("startTime")),
        endTime = Instant.parse(it.getString("endTime")),
        startZoneOffset = it.getZoneOffset("startZoneOffset"),
        endZoneOffset = it.getZoneOffset("endZoneOffset"),
        floors = it.getDouble("floors"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: FloorsClimbedRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "floors" to record.floors,
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "FLOORS_CLIMBED_TOTAL" to (record[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL] ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
