package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.units.Power
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBasalMetabolicRateRecord : ReactHealthRecordImpl<BasalMetabolicRateRecord>(
  "BasalMetabolicRate", BasalMetabolicRateRecord::class, setOf(BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<BasalMetabolicRateRecord> {
    return records.toMapList().map {
      BasalMetabolicRateRecord(
        time = Instant.parse(it.getString("time")),
        basalMetabolicRate = getPowerFromJsMap(it.getMap("basalMetabolicRate")),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BasalMetabolicRateRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "basalMetabolicRate" to powerToJsMap(record.basalMetabolicRate),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "BASAL_CALORIES_TOTAL" to energyToJsMap(record[BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }

  // Unlike the shared util, this throws InvalidPower for a missing value.
  private fun getPowerFromJsMap(powerMap: ReadableMap?): Power {
    if (powerMap == null) {
      throw InvalidPower()
    }

    val value = powerMap.getDouble("value")
    return when (powerMap.getString("unit")) {
      "kilocaloriesPerDay" -> Power.kilocaloriesPerDay(value)
      "watts" -> Power.watts(value)
      else -> Power.kilocaloriesPerDay(value)
    }
  }
}
