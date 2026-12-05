package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.CervicalMucusRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactCervicalMucusRecord : ReactHealthRecordImpl<CervicalMucusRecord>("CervicalMucus", CervicalMucusRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<CervicalMucusRecord> {
    return records.toMapList().map {
      CervicalMucusRecord(
        time = Instant.parse(it.getString("time")),
        appearance = it.getSafeInt("appearance", CervicalMucusRecord.APPEARANCE_UNKNOWN),
        sensation = it.getSafeInt("sensation", CervicalMucusRecord.SENSATION_UNKNOWN),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: CervicalMucusRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "appearance" to record.appearance,
      "sensation" to record.sensation,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
