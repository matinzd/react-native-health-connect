package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.RespiratoryRateRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactRespiratoryRateRecord : ReactHealthRecordImpl<RespiratoryRateRecord>(
  "RespiratoryRate", RespiratoryRateRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<RespiratoryRateRecord> {
    return records.toMapList().map { map ->
      RespiratoryRateRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        rate = map.getDouble("rate"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: RespiratoryRateRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "rate" to record.rate,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
