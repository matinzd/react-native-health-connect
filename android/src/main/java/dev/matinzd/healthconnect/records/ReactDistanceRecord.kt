package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.DistanceRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactDistanceRecord : ReactHealthRecordImpl<DistanceRecord>(
  "Distance", DistanceRecord::class, setOf(DistanceRecord.DISTANCE_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<DistanceRecord> {
    return records.toMapList().map { map ->
      DistanceRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        distance = getLengthFromJsMap(map.getMap("distance")),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: DistanceRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "distance" to lengthToJsMap(record.distance),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "DISTANCE" to lengthToJsMap(record[DistanceRecord.DISTANCE_TOTAL]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
