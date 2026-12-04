package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.WheelchairPushesRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactWheelchairPushesRecord : ReactHealthRecordImpl<WheelchairPushesRecord>(
  "WheelchairPushes", WheelchairPushesRecord::class, setOf(WheelchairPushesRecord.COUNT_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<WheelchairPushesRecord> {
    return records.toMapList().map { map ->
      WheelchairPushesRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        count = map.getDouble("count").toLong(),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: WheelchairPushesRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "count" to record.count.toDouble(),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "COUNT_TOTAL" to (record[WheelchairPushesRecord.COUNT_TOTAL]?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
