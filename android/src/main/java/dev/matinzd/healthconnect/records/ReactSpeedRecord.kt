package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.SpeedRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactSpeedRecord : ReactHealthRecordImpl<SpeedRecord>(
  "Speed",
  SpeedRecord::class,
  setOf(
    SpeedRecord.SPEED_AVG,
    SpeedRecord.SPEED_MIN,
    SpeedRecord.SPEED_MAX,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<SpeedRecord> {
    return records.toMapList().map { map ->
      SpeedRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        samples = map.getArray("samples")?.toMapList()?.map { sample ->
          SpeedRecord.Sample(
            time = Instant.parse(sample.getString("time")),
            speed = getVelocityFromJsMap(sample.getMap("speed"))
          )
        } ?: emptyList(),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: SpeedRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "samples" to record.samples.map {
        mapOf(
          "time" to it.time.toString(),
          "speed" to velocityToJsMap(it.speed),
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "SPEED_AVG" to velocityToJsMap(record[SpeedRecord.SPEED_AVG]),
      "SPEED_MAX" to velocityToJsMap(record[SpeedRecord.SPEED_MAX]),
      "SPEED_MIN" to velocityToJsMap(record[SpeedRecord.SPEED_MIN]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
