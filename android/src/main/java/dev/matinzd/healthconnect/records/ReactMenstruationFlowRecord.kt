package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.MenstruationFlowRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactMenstruationFlowRecord : ReactHealthRecordImpl<MenstruationFlowRecord>(
  "MenstruationFlow", MenstruationFlowRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<MenstruationFlowRecord> {
    return records.toMapList().map { map ->
      MenstruationFlowRecord(
        time = Instant.parse(map.getString("time")),
        flow = map.getSafeInt("flow", MenstruationFlowRecord.FLOW_UNKNOWN),
        zoneOffset = map.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: MenstruationFlowRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "flow" to record.flow,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
