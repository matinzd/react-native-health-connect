package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.StepsCadenceRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactStepsCadenceRecord : ReactHealthRecordImpl<StepsCadenceRecord>(
  "StepsCadence",
  StepsCadenceRecord::class,
  setOf(
    StepsCadenceRecord.RATE_AVG,
    StepsCadenceRecord.RATE_MAX,
    StepsCadenceRecord.RATE_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<StepsCadenceRecord> {
    return records.toMapList().map { map ->
      StepsCadenceRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        samples = map.getArray("samples")?.toMapList()?.map { sample ->
          StepsCadenceRecord.Sample(
            time = Instant.parse(sample.getString("time")),
            // "count" was the old write key; accept it for apps that worked around that bug.
            rate = if (sample.hasKey("rate")) sample.getDouble("rate") else sample.getDouble("count")
          )
        } ?: emptyList(),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: StepsCadenceRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "samples" to record.samples.map {
        mapOf(
          "time" to it.time.toString(),
          "rate" to it.rate,
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "RATE_AVG" to (record[StepsCadenceRecord.RATE_AVG]?.toDouble() ?: 0.0),
      "RATE_MAX" to (record[StepsCadenceRecord.RATE_MAX]?.toDouble() ?: 0.0),
      "RATE_MIN" to (record[StepsCadenceRecord.RATE_MIN]?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
