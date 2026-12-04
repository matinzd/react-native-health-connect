package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactCyclingPedalingCadenceRecord : ReactHealthRecordImpl<CyclingPedalingCadenceRecord>(
  "CyclingPedalingCadence",
  CyclingPedalingCadenceRecord::class,
  setOf(
    CyclingPedalingCadenceRecord.RPM_AVG,
    CyclingPedalingCadenceRecord.RPM_MAX,
    CyclingPedalingCadenceRecord.RPM_MIN
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<CyclingPedalingCadenceRecord> {
    return records.toMapList().map { map ->
      CyclingPedalingCadenceRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        samples = map.getArray("samples")?.toMapList()?.map { sample ->
          CyclingPedalingCadenceRecord.Sample(
            time = Instant.parse(sample.getString("time")),
            revolutionsPerMinute = sample.getDouble("revolutionsPerMinute")
          )
        } ?: emptyList(),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: CyclingPedalingCadenceRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "samples" to record.samples.map {
        mapOf(
          "time" to it.time.toString(),
          "revolutionsPerMinute" to it.revolutionsPerMinute,
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "RPM_AVG" to (record[CyclingPedalingCadenceRecord.RPM_AVG] ?: 0.0),
      "RPM_MAX" to (record[CyclingPedalingCadenceRecord.RPM_MAX] ?: 0.0),
      "RPM_MIN" to (record[CyclingPedalingCadenceRecord.RPM_MIN] ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
