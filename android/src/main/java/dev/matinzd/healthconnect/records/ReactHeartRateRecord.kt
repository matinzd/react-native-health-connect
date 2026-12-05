package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.HeartRateRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactHeartRateRecord : ReactHealthRecordImpl<HeartRateRecord>(
  "HeartRate",
  HeartRateRecord::class,
  setOf(
    HeartRateRecord.BPM_AVG,
    HeartRateRecord.BPM_MAX,
    HeartRateRecord.BPM_MIN,
    HeartRateRecord.MEASUREMENTS_COUNT
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<HeartRateRecord> {
    return records.toMapList().map { map ->
      HeartRateRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        samples = map.getArray("samples")?.toMapList()?.map { sample ->
          HeartRateRecord.Sample(
            time = Instant.parse(sample.getString("time")),
            beatsPerMinute = sample.getDouble("beatsPerMinute").toLong()
          )
        } ?: emptyList(),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: HeartRateRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "samples" to record.samples.map {
        mapOf(
          "time" to it.time.toString(),
          "beatsPerMinute" to it.beatsPerMinute.toDouble(),
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "BPM_AVG" to (record[HeartRateRecord.BPM_AVG]?.toDouble() ?: 0.0),
      "BPM_MAX" to (record[HeartRateRecord.BPM_MAX]?.toDouble() ?: 0.0),
      "BPM_MIN" to (record[HeartRateRecord.BPM_MIN]?.toDouble() ?: 0.0),
      "MEASUREMENTS_COUNT" to (record[HeartRateRecord.MEASUREMENTS_COUNT]?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
