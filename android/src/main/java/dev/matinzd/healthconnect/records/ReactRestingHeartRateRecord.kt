package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.RestingHeartRateRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactRestingHeartRateRecord : ReactHealthRecordImpl<RestingHeartRateRecord>(
  "RestingHeartRate",
  RestingHeartRateRecord::class,
  setOf(
    RestingHeartRateRecord.BPM_AVG,
    RestingHeartRateRecord.BPM_MAX,
    RestingHeartRateRecord.BPM_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<RestingHeartRateRecord> {
    return records.toMapList().map { map ->
      RestingHeartRateRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        beatsPerMinute = map.getDouble("beatsPerMinute").toLong(),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: RestingHeartRateRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "beatsPerMinute" to record.beatsPerMinute.toDouble(),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "BPM_AVG" to (record[RestingHeartRateRecord.BPM_AVG]?.toDouble() ?: 0.0),
      "BPM_MAX" to (record[RestingHeartRateRecord.BPM_MAX]?.toDouble() ?: 0.0),
      "BPM_MIN" to (record[RestingHeartRateRecord.BPM_MIN]?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
