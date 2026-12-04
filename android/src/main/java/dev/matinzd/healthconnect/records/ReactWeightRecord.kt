package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.WeightRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactWeightRecord : ReactHealthRecordImpl<WeightRecord>(
  "Weight",
  WeightRecord::class,
  setOf(
    WeightRecord.WEIGHT_AVG,
    WeightRecord.WEIGHT_MAX,
    WeightRecord.WEIGHT_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<WeightRecord> {
    return records.toMapList().map { map ->
      WeightRecord(
        time = Instant.parse(map.getString("time")),
        weight = getMassFromJsMap(map.getMap("weight")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: WeightRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "weight" to massToJsMap(record.weight),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "WEIGHT_AVG" to massToJsMap(record[WeightRecord.WEIGHT_AVG]),
      "WEIGHT_MAX" to massToJsMap(record[WeightRecord.WEIGHT_MAX]),
      "WEIGHT_MIN" to massToJsMap(record[WeightRecord.WEIGHT_MIN]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
