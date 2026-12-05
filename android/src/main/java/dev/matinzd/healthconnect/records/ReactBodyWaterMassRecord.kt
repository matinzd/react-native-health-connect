package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BodyWaterMassRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBodyWaterMassRecord : ReactHealthRecordImpl<BodyWaterMassRecord>("BodyWaterMass", BodyWaterMassRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<BodyWaterMassRecord> {
    return records.toMapList().map {
      BodyWaterMassRecord(
        time = Instant.parse(it.getString("time")),
        mass = getMassFromJsMap(it.getMap("mass")),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BodyWaterMassRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "mass" to massToJsMap(record.mass),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
