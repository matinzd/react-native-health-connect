package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Power
import androidx.health.connect.client.units.Temperature
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.InvalidPower
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
      massRecordMap(
        mapOf(
          "inGrams" to 40000.0, "inKilograms" to 40.0, "inMilligrams" to 4.0E7,
          "inMicrograms" to 4.0E10, "inOunces" to 1410.9586335147826, "inPounds" to 88.18490487395103,
        )
      ),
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
      massRecordMap(
        mapOf(
          "inGrams" to 3000.0, "inKilograms" to 3.0, "inMilligrams" to 3000000.0,
          "inMicrograms" to 3.0E9, "inOunces" to 105.8218975136087, "inPounds" to 6.613867865546327,
        )
      ),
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
      massRecordMap(
        mapOf(
          "inGrams" to 55000.0, "inKilograms" to 55.0, "inMilligrams" to 5.5E7,
          "inMicrograms" to 5.5E10, "inOunces" to 1940.068121082826, "inPounds" to 121.25424420168267,
        )
      ),
      adapter.parseRecord(LeanBodyMassRecord(testTime, testZoneOffset, Mass.kilograms(55.0), testMetadata)),
    )
  }

  private fun massRecordMap(massMap: Map<String, Any?>) = mapOf(
    "time" to testTime.toString(),
    "zoneOffset" to testZoneOffsetMap,
    "mass" to massMap,
    "metadata" to expectedMetadataMap,
  )

  @Test
  fun basalMetabolicRate() {
    val adapter = ReactBasalMetabolicRateRecord()

    assertEquals(
      BasalMetabolicRateRecord(testTime, null, Power.watts(80.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "basalMetabolicRate", JavaOnlyMap.of("value", 80.0, "unit", "watts")),
    )
    // This adapter keeps its own parser, which throws InvalidPower (the shared one throws InvalidVelocity).
    assertThrows(InvalidPower::class.java) { adapter.writeOne("time", testTime.toString()) }
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "basalMetabolicRate" to mapOf("inWatts" to 77.48148144, "inKilocaloriesPerDay" to 1600.0),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        BasalMetabolicRateRecord(testTime, testZoneOffset, Power.kilocaloriesPerDay(1600.0), testMetadata)
      ),
    )
    assertAggregateRequests(adapter, setOf(BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL))
    assertEquals(
      mapOf("BASAL_CALORIES_TOTAL" to zeroEnergyMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun height() {
    val adapter = ReactHeightRecord()

    assertEquals(
      HeightRecord(testTime, null, Length.inches(70.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "height", JavaOnlyMap.of("value", 70.0, "unit", "inches")),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "height" to mapOf(
          "inMeters" to 1.8, "inKilometers" to 0.0018, "inMiles" to 0.0011184709259696522,
          "inInches" to 70.86614173228347, "inFeet" to 5.905511811023622,
        ),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(HeightRecord(testTime, testZoneOffset, Length.meters(1.8), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(HeightRecord.HEIGHT_AVG, HeightRecord.HEIGHT_MAX, HeightRecord.HEIGHT_MIN))
    assertEquals(
      mapOf(
        "HEIGHT_AVG" to zeroLengthMap,
        "HEIGHT_MIN" to zeroLengthMap,
        "HEIGHT_MAX" to zeroLengthMap,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun weight() {
    val adapter = ReactWeightRecord()

    assertEquals(
      WeightRecord(testTime, null, Mass.kilograms(70.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "weight", JavaOnlyMap.of("value", 70.0, "unit", "kilograms")),
    )
    assertEquals(
      WeightRecord(testTime, testZoneOffset, Mass.kilograms(70.0), defaultWriteMetadata),
      adapter.writeOne(
        "time", testTime.toString(),
        "zoneOffset", JavaOnlyMap.of("id", "-05:00", "totalSeconds", -18000),
        "weight", JavaOnlyMap.of("value", 70.0, "unit", "kilograms"),
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "weight" to mapOf(
          "inGrams" to 70000.0, "inKilograms" to 70.0, "inMilligrams" to 7.0E7,
          "inMicrograms" to 7.0E10, "inOunces" to 2469.17760865087, "inPounds" to 154.3235835294143,
        ),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(WeightRecord(testTime, testZoneOffset, Mass.kilograms(70.0), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(WeightRecord.WEIGHT_AVG, WeightRecord.WEIGHT_MAX, WeightRecord.WEIGHT_MIN))
    assertEquals(
      mapOf(
        "WEIGHT_AVG" to zeroMassMap,
        "WEIGHT_MAX" to zeroMassMap,
        "WEIGHT_MIN" to zeroMassMap,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }
}
