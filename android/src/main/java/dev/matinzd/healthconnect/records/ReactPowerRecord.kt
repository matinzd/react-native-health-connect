package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.PowerRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactPowerRecord : ReactHealthRecordImpl<PowerRecord>(
  "Power",
  PowerRecord::class,
  setOf(
    PowerRecord.POWER_AVG,
    PowerRecord.POWER_MAX,
    PowerRecord.POWER_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<PowerRecord> {
    return records.toMapList().map { map ->
      PowerRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        samples = map.getArray("samples")?.toMapList()?.map { sample ->
          PowerRecord.Sample(
            time = Instant.parse(sample.getString("time")),
            power = getPowerFromJsMap(sample.getMap("power"))
          )
        } ?: emptyList(),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: PowerRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "samples" to record.samples.map {
        mapOf(
          "time" to it.time.toString(),
          "power" to powerToJsMap(it.power),
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "POWER_AVG" to powerToJsMap(record[PowerRecord.POWER_AVG]),
      "POWER_MAX" to powerToJsMap(record[PowerRecord.POWER_MAX]),
      "POWER_MIN" to powerToJsMap(record[PowerRecord.POWER_MIN]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
