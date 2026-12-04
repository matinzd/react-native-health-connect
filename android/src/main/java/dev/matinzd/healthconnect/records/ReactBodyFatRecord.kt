package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.units.Percentage
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBodyFatRecord : ReactHealthRecordImpl<BodyFatRecord>("BodyFat", BodyFatRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<BodyFatRecord> {
    return records.toMapList().map {
      BodyFatRecord(
        time = Instant.parse(it.getString("time")),
        percentage = Percentage(it.getDouble("percentage")),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BodyFatRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "percentage" to record.percentage.value,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
