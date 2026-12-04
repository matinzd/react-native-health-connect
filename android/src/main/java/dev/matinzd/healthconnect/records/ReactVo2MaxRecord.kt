package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.Vo2MaxRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactVo2MaxRecord : ReactHealthRecordImpl<Vo2MaxRecord>("Vo2Max", Vo2MaxRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<Vo2MaxRecord> {
    return records.toMapList().map { map ->
      Vo2MaxRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        vo2MillilitersPerMinuteKilogram = map.getDouble("vo2MillilitersPerMinuteKilogram"),
        measurementMethod = map.getSafeInt(
          "measurementMethod",
          Vo2MaxRecord.MEASUREMENT_METHOD_OTHER
        ),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: Vo2MaxRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "vo2MillilitersPerMinuteKilogram" to record.vo2MillilitersPerMinuteKilogram,
      "measurementMethod" to record.measurementMethod,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
