package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.HeightRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactHeightRecord : ReactHealthRecordImpl<HeightRecord>(
  "Height",
  HeightRecord::class,
  setOf(
    HeightRecord.HEIGHT_AVG,
    HeightRecord.HEIGHT_MAX,
    HeightRecord.HEIGHT_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<HeightRecord> {
    return records.toMapList().map { map ->
      HeightRecord(
        time = Instant.parse(map.getString("time")),
        height = getLengthFromJsMap(map.getMap("height")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: HeightRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "height" to lengthToJsMap(record.height),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "HEIGHT_AVG" to lengthToJsMap(record[HeightRecord.HEIGHT_AVG]),
      "HEIGHT_MIN" to lengthToJsMap(record[HeightRecord.HEIGHT_MIN]),
      "HEIGHT_MAX" to lengthToJsMap(record[HeightRecord.HEIGHT_MAX]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
