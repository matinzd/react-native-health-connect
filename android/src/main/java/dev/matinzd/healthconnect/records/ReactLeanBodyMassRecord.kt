package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.LeanBodyMassRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactLeanBodyMassRecord : ReactHealthRecordImpl<LeanBodyMassRecord>("LeanBodyMass", LeanBodyMassRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<LeanBodyMassRecord> {
    return records.toMapList().map {
      LeanBodyMassRecord(
        time = Instant.parse(it.getString("time")),
        mass = getMassFromJsMap(it.getMap("mass")),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: LeanBodyMassRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "mass" to massToJsMap(record.mass),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
