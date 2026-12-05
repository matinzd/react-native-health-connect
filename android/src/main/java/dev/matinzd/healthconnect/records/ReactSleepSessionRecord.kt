package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.SleepSessionRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactSleepSessionRecord : ReactHealthRecordImpl<SleepSessionRecord>(
  "SleepSession", SleepSessionRecord::class, setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<SleepSessionRecord> {
    return records.toMapList().map { map ->
      SleepSessionRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        stages = map.getArray("stages")?.toMapList()?.map { stageMap ->
          SleepSessionRecord.Stage(
            startTime = Instant.parse(stageMap.getString("startTime")),
            endTime = Instant.parse(stageMap.getString("endTime")),
            stage = stageMap.getSafeInt("stage", SleepSessionRecord.STAGE_TYPE_UNKNOWN),
          )
        } ?: emptyList(),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        title = map.getString("title"),
        // "description" was the old write key; accept it when "notes" is absent.
        notes = if (map.hasKey("notes")) map.getString("notes") else map.getString("description"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: SleepSessionRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "title" to record.title,
      "notes" to record.notes,
      "stages" to record.stages.map {
        mapOf(
          "startTime" to it.startTime.toString(),
          "endTime" to it.endTime.toString(),
          "stage" to it.stage.toDouble(),
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "SLEEP_DURATION_TOTAL" to (record[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.seconds?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
