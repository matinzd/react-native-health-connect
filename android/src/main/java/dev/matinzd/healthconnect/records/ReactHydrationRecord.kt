package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.HydrationRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactHydrationRecord : ReactHealthRecordImpl<HydrationRecord>(
  "Hydration", HydrationRecord::class, setOf(HydrationRecord.VOLUME_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<HydrationRecord> {
    return records.toMapList().map { map ->
      HydrationRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        volume = getVolumeFromJsMap(map.getMap("volume")),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: HydrationRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "volume" to volumeToJsMap(record.volume),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "VOLUME_TOTAL" to volumeToJsMap(record[HydrationRecord.VOLUME_TOTAL]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
