package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.units.Pressure
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBloodPressureRecord : ReactHealthRecordImpl<BloodPressureRecord>(
  "BloodPressure",
  BloodPressureRecord::class,
  setOf(
    BloodPressureRecord.SYSTOLIC_AVG,
    BloodPressureRecord.SYSTOLIC_MIN,
    BloodPressureRecord.SYSTOLIC_MAX,
    BloodPressureRecord.DIASTOLIC_AVG,
    BloodPressureRecord.DIASTOLIC_MIN,
    BloodPressureRecord.DIASTOLIC_MAX
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<BloodPressureRecord> {
    return records.toMapList().map {
      BloodPressureRecord(
        time = Instant.parse(it.getString("time")),
        systolic = getBloodPressureFromJsMap(it.getMap("systolic")),
        diastolic = getBloodPressureFromJsMap(it.getMap("diastolic")),
        bodyPosition = it.getSafeInt("bodyPosition", BloodPressureRecord.BODY_POSITION_UNKNOWN),
        measurementLocation = it.getSafeInt(
          "measurementLocation", BloodPressureRecord.MEASUREMENT_LOCATION_UNKNOWN
        ),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BloodPressureRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "measurementLocation" to record.measurementLocation,
      "bodyPosition" to record.bodyPosition,
      "systolic" to pressureToJsMap(record.systolic),
      "diastolic" to pressureToJsMap(record.diastolic),
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "SYSTOLIC_AVG" to pressureToJsMap(record[BloodPressureRecord.SYSTOLIC_AVG]),
      "SYSTOLIC_MIN" to pressureToJsMap(record[BloodPressureRecord.SYSTOLIC_MIN]),
      "SYSTOLIC_MAX" to pressureToJsMap(record[BloodPressureRecord.SYSTOLIC_MAX]),
      "DIASTOLIC_AVG" to pressureToJsMap(record[BloodPressureRecord.DIASTOLIC_AVG]),
      "DIASTOLIC_MIN" to pressureToJsMap(record[BloodPressureRecord.DIASTOLIC_MIN]),
      "DIASTOLIC_MAX" to pressureToJsMap(record[BloodPressureRecord.DIASTOLIC_MAX]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }

  private fun pressureToJsMap(pressure: Pressure?): Map<String, Any?> {
    return mapOf("inMillimetersOfMercury" to (pressure?.inMillimetersOfMercury ?: 0.0))
  }

  private fun getBloodPressureFromJsMap(bloodPressureMap: ReadableMap?): Pressure {
    if (bloodPressureMap == null) {
      throw InvalidBloodPressure()
    }

    val value = bloodPressureMap.getDouble("value")
    return Pressure.millimetersOfMercury(value)
  }
}
