package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.SexualActivityRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactSexualActivityRecord : ReactHealthRecordImpl<SexualActivityRecord>(
  "SexualActivity", SexualActivityRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<SexualActivityRecord> {
    return records.toMapList().map { map ->
      SexualActivityRecord(
        time = Instant.parse(map.getString("time")),
        protectionUsed = map.getInt("protectionUsed"),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: SexualActivityRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "protectionUsed" to record.protectionUsed,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
