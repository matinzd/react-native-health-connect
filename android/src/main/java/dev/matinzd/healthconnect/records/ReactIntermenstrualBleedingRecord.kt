package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactIntermenstrualBleedingRecord : ReactHealthRecordImpl<IntermenstrualBleedingRecord>(
  "IntermenstrualBleeding", IntermenstrualBleedingRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<IntermenstrualBleedingRecord> {
    return records.toMapList().map { map ->
      IntermenstrualBleedingRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: IntermenstrualBleedingRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
