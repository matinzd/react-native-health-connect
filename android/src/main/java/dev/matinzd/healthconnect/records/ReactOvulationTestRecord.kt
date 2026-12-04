package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.OvulationTestRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactOvulationTestRecord : ReactHealthRecordImpl<OvulationTestRecord>("OvulationTest", OvulationTestRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<OvulationTestRecord> {
    return records.toMapList().map { map ->
      OvulationTestRecord(
        time = Instant.parse(map.getString("time")),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        result = map.getSafeInt("result", OvulationTestRecord.RESULT_INCONCLUSIVE),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: OvulationTestRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "result" to record.result,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
