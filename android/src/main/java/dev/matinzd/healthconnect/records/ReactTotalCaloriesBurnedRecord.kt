package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactTotalCaloriesBurnedRecord : ReactHealthRecordImpl<TotalCaloriesBurnedRecord>(
  "TotalCaloriesBurned", TotalCaloriesBurnedRecord::class, setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<TotalCaloriesBurnedRecord> {
    return records.toMapList().map { map ->
      TotalCaloriesBurnedRecord(
        startTime = Instant.parse(map.getString("startTime")),
        endTime = Instant.parse(map.getString("endTime")),
        startZoneOffset = map.getZoneOffset("startZoneOffset"),
        endZoneOffset = map.getZoneOffset("endZoneOffset"),
        energy = getEnergyFromJsMap(map.getMap("energy")),
        metadata = convertMetadataFromJSMap(map.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: TotalCaloriesBurnedRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "endTime" to record.endTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "energy" to energyToJsMap(record.energy),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "ENERGY_TOTAL" to energyToJsMap(record[TotalCaloriesBurnedRecord.ENERGY_TOTAL]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
