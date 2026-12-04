package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactHeartRateVariabilityRmssdRecord : ReactHealthRecordImpl<HeartRateVariabilityRmssdRecord>(
  "HeartRateVariabilityRmssd", HeartRateVariabilityRmssdRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<HeartRateVariabilityRmssdRecord> {
    return records.toMapList().map { map ->
      HeartRateVariabilityRmssdRecord(
        time = Instant.parse(map.getString("time")),
        heartRateVariabilityMillis = map.getDouble("heartRateVariabilityMillis"),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: HeartRateVariabilityRmssdRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "heartRateVariabilityMillis" to record.heartRateVariabilityMillis,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
