package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.MenstruationPeriodRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactMenstruationPeriodRecord : ReactHealthRecordImpl<MenstruationPeriodRecord>(
  "MenstruationPeriod", MenstruationPeriodRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<MenstruationPeriodRecord> {
    return records.toMapList().map { map ->
      MenstruationPeriodRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: MenstruationPeriodRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
