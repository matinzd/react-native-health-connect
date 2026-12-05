package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.units.Percentage
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactOxygenSaturationRecord : ReactHealthRecordImpl<OxygenSaturationRecord>(
  "OxygenSaturation", OxygenSaturationRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<OxygenSaturationRecord> {
    return records.toMapList().map { map ->
      OxygenSaturationRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        percentage = Percentage(map.getDouble("percentage")),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: OxygenSaturationRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "percentage" to record.percentage.value,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
