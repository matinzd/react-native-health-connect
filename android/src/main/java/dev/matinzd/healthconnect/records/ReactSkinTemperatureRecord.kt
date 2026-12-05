package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.units.Temperature
import androidx.health.connect.client.units.TemperatureDelta
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactSkinTemperatureRecord : ReactHealthRecordImpl<SkinTemperatureRecord>(
  "SkinTemperature",
  SkinTemperatureRecord::class,
  setOf(
    SkinTemperatureRecord.TEMPERATURE_DELTA_AVG,
    SkinTemperatureRecord.TEMPERATURE_DELTA_MAX,
    SkinTemperatureRecord.TEMPERATURE_DELTA_MIN,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<SkinTemperatureRecord> {
    return records.toMapList().map {
      SkinTemperatureRecord(
        startTime = Instant.parse(it.getString("startTime")),
        endTime = Instant.parse(it.getString("endTime")),
        startZoneOffset = it.getZoneOffset("startZoneOffset"),
        endZoneOffset = it.getZoneOffset("endZoneOffset"),
        baseline = it.getMap("baseline")?.let { map -> getTemperatureFromJsMap(map) },
        deltas = it.getArray("deltas")?.toMapList()?.map { delta ->
          SkinTemperatureRecord.Delta(
            time = Instant.parse(delta.getString("time")),
            delta = getTemperatureDeltaFromJsMap(delta.getMap("delta"))
          )
        } ?: emptyList(),
        measurementLocation = it.getSafeInt(
          "measurementLocation",
          SkinTemperatureRecord.MEASUREMENT_LOCATION_UNKNOWN
        ),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: SkinTemperatureRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endTime" to record.endTime.toString(),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "baseline" to record.baseline?.let { temperatureToJsMap(it) },
      "measurementLocation" to record.measurementLocation,
      "deltas" to record.deltas.map {
        mapOf(
          "time" to it.time.toString(),
          "delta" to temperatureDeltaToJsMap(it.delta),
        )
      },
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "TEMPERATURE_DELTA_AVG" to temperatureDeltaToJsMap(record[SkinTemperatureRecord.TEMPERATURE_DELTA_AVG]),
      "TEMPERATURE_DELTA_MAX" to temperatureDeltaToJsMap(record[SkinTemperatureRecord.TEMPERATURE_DELTA_MAX]),
      "TEMPERATURE_DELTA_MIN" to temperatureDeltaToJsMap(record[SkinTemperatureRecord.TEMPERATURE_DELTA_MIN]),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }

  private fun getTemperatureFromJsMap(temperatureMap: ReadableMap?): Temperature {
    if (temperatureMap == null) {
      throw InvalidTemperature()
    }

    val value = temperatureMap.getDouble("value")
    return when (temperatureMap.getString("unit")) {
      "fahrenheit" -> Temperature.fahrenheit(value)
      "celsius" -> Temperature.celsius(value)
      else -> Temperature.celsius(value)
    }
  }

  private fun temperatureToJsMap(temperature: Temperature): Map<String, Any?> {
    return mapOf(
      "inFahrenheit" to temperature.inFahrenheit,
      "inCelsius" to temperature.inCelsius,
    )
  }

  private fun getTemperatureDeltaFromJsMap(temperatureDeltaMap: ReadableMap?): TemperatureDelta {
    if (temperatureDeltaMap == null) {
      throw InvalidTemperature()
    }

    val value = temperatureDeltaMap.getDouble("value")
    return when (temperatureDeltaMap.getString("unit")) {
      "fahrenheit" -> TemperatureDelta.fahrenheit(value)
      "celsius" -> TemperatureDelta.celsius(value)
      else -> TemperatureDelta.celsius(value)
    }
  }

  private fun temperatureDeltaToJsMap(temperatureDelta: TemperatureDelta?): Map<String, Any?> {
    return mapOf(
      "inFahrenheit" to (temperatureDelta?.inFahrenheit ?: 0.0),
      "inCelsius" to (temperatureDelta?.inCelsius ?: 0.0),
    )
  }
}
