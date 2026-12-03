package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Temperature
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.massToJsMap
import org.junit.Assert.assertEquals
import org.junit.Test

class BodyMeasurementRecordsTest {
  private val mouth = BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_MOUTH
  private val temperatureMap = mapOf(
    "inFahrenheit" to Temperature.celsius(37.0).inFahrenheit,
    "inCelsius" to 37.0,
  )

  @Test
  fun basalBodyTemperature() {
    val adapter = ReactBasalBodyTemperatureRecord()

    assertEquals(
      BasalBodyTemperatureRecord(
        time = testTime,
        zoneOffset = null,
        metadata = defaultWriteMetadata,
        temperature = Temperature.fahrenheit(98.6),
        measurementLocation = mouth,
      ),
      adapter.writeOne(
        "time", testTime.toString(),
        "temperature", JavaOnlyMap.of("value", 98.6, "unit", "fahrenheit"),
        "measurementLocation", mouth,
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "measurementLocation" to mouth,
        "temperature" to temperatureMap,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        BasalBodyTemperatureRecord(
          time = testTime,
          zoneOffset = testZoneOffset,
          metadata = testMetadata,
          temperature = Temperature.celsius(37.0),
          measurementLocation = mouth,
        )
      ),
    )
  }

  @Test
  fun bodyTemperature() {
    val adapter = ReactBodyTemperatureRecord()

    assertEquals(
      BodyTemperatureRecord(testTime, null, defaultWriteMetadata, Temperature.celsius(37.0), mouth),
      adapter.writeOne(
        "time", testTime.toString(),
        "temperature", JavaOnlyMap.of("value", 37.0, "unit", "celsius"),
        "measurementLocation", mouth,
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to null,
        "measurementLocation" to mouth,
        "temperature" to temperatureMap,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(BodyTemperatureRecord(testTime, null, testMetadata, Temperature.celsius(37.0), mouth)),
    )
  }

  @Test
  fun bodyWaterMass() {
    val adapter = ReactBodyWaterMassRecord()

    assertEquals(
      BodyWaterMassRecord(testTime, null, Mass.kilograms(40.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "mass", JavaOnlyMap.of("value", 40.0, "unit", "kilograms")),
    )
    assertEquals(
      massRecordMap(Mass.kilograms(40.0)),
      adapter.parseRecord(BodyWaterMassRecord(testTime, testZoneOffset, Mass.kilograms(40.0), testMetadata)),
    )
  }

  @Test
  fun boneMass() {
    val adapter = ReactBoneMassRecord()

    assertEquals(
      BoneMassRecord(testTime, null, Mass.pounds(6.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "mass", JavaOnlyMap.of("value", 6.0, "unit", "pounds")),
    )
    assertEquals(
      massRecordMap(Mass.kilograms(3.0)),
      adapter.parseRecord(BoneMassRecord(testTime, testZoneOffset, Mass.kilograms(3.0), testMetadata)),
    )
  }

  @Test
  fun leanBodyMass() {
    val adapter = ReactLeanBodyMassRecord()

    assertEquals(
      LeanBodyMassRecord(testTime, null, Mass.kilograms(55.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "mass", JavaOnlyMap.of("value", 55.0, "unit", "kilograms")),
    )
    assertEquals(
      massRecordMap(Mass.kilograms(55.0)),
      adapter.parseRecord(LeanBodyMassRecord(testTime, testZoneOffset, Mass.kilograms(55.0), testMetadata)),
    )
  }

  private fun massRecordMap(mass: Mass) = mapOf(
    "time" to testTime.toString(),
    "zoneOffset" to testZoneOffsetMap,
    "mass" to massToJsMap(mass),
    "metadata" to expectedMetadataMap,
  )
}
