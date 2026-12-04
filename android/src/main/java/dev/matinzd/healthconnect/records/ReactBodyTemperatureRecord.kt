package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.units.Temperature
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBodyTemperatureRecord : ReactHealthRecordImpl<BodyTemperatureRecord>(
  "BodyTemperature", BodyTemperatureRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<BodyTemperatureRecord> {
    return records.toMapList().map {
      BodyTemperatureRecord(
        time = Instant.parse(it.getString("time")),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        temperature = getTemperatureFromJsMap(it.getMap("temperature")),
        measurementLocation = it.getSafeInt(
          "measurementLocation",
          BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_UNKNOWN
        ),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BodyTemperatureRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "measurementLocation" to record.measurementLocation,
      "temperature" to temperatureToJsMap(record.temperature),
      "metadata" to convertMetadataToJSMap(record.metadata),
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
}
