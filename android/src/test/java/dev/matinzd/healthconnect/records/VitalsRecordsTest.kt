package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.units.BloodGlucose
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.Temperature
import androidx.health.connect.client.units.TemperatureDelta
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VitalsRecordsTest {
  @Test
  fun bloodGlucose() {
    val adapter = ReactBloodGlucoseRecord()
    val source = BloodGlucoseRecord.SPECIMEN_SOURCE_CAPILLARY_BLOOD
    val meal = MealType.MEAL_TYPE_BREAKFAST
    val relation = BloodGlucoseRecord.RELATION_TO_MEAL_AFTER_MEAL

    assertEquals(
      BloodGlucoseRecord(
        time = testTime,
        zoneOffset = null,
        metadata = defaultWriteMetadata,
        level = BloodGlucose.millimolesPerLiter(5.5),
        specimenSource = source,
        mealType = meal,
        relationToMeal = relation,
      ),
      adapter.writeOne(
        "time", testTime.toString(),
        "level", JavaOnlyMap.of("value", 5.5, "unit", "millimolesPerLiter"),
        "specimenSource", source,
        "mealType", meal,
        "relationToMeal", relation,
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "level" to mapOf(
          "inMillimolesPerLiter" to 5.5,
          "inMilligramsPerDeciliter" to BloodGlucose.millimolesPerLiter(5.5).inMilligramsPerDeciliter,
        ),
        "specimenSource" to source,
        "mealType" to meal,
        "relationToMeal" to relation,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        BloodGlucoseRecord(
          time = testTime,
          zoneOffset = testZoneOffset,
          metadata = testMetadata,
          level = BloodGlucose.millimolesPerLiter(5.5),
          specimenSource = source,
          mealType = meal,
          relationToMeal = relation,
        )
      ),
    )
  }

  @Test
  fun heartRateVariabilityRmssd() {
    val adapter = ReactHeartRateVariabilityRmssdRecord()

    assertEquals(
      HeartRateVariabilityRmssdRecord(testTime, null, 42.5, defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "heartRateVariabilityMillis", 42.5),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "heartRateVariabilityMillis" to 42.5,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(HeartRateVariabilityRmssdRecord(testTime, testZoneOffset, 42.5, testMetadata)),
    )
  }

  @Test
  fun oxygenSaturation() {
    val adapter = ReactOxygenSaturationRecord()

    assertEquals(
      OxygenSaturationRecord(testTime, null, Percentage(97.0), defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "percentage", 97.0),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "percentage" to 97.0,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(OxygenSaturationRecord(testTime, testZoneOffset, Percentage(97.0), testMetadata)),
    )
  }

  @Test
  fun respiratoryRate() {
    val adapter = ReactRespiratoryRateRecord()

    assertEquals(
      RespiratoryRateRecord(testTime, null, 16.0, defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "rate", 16.0),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "rate" to 16.0,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(RespiratoryRateRecord(testTime, testZoneOffset, 16.0, testMetadata)),
    )
  }

  @Test
  fun skinTemperature() {
    val adapter = ReactSkinTemperatureRecord()
    val wrist = SkinTemperatureRecord.MEASUREMENT_LOCATION_WRIST
    val delta = SkinTemperatureRecord.Delta(testTime.plusSeconds(60), TemperatureDelta.celsius(0.5))

    assertEquals(
      SkinTemperatureRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        deltas = listOf(delta),
        baseline = Temperature.celsius(33.0),
        measurementLocation = wrist,
        metadata = defaultWriteMetadata,
      ),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "baseline", JavaOnlyMap.of("value", 33.0, "unit", "celsius"),
        "deltas", JavaOnlyArray.of(
          JavaOnlyMap.of(
            "time", testTime.plusSeconds(60).toString(),
            "delta", JavaOnlyMap.of("value", 0.5, "unit", "celsius"),
          )
        ),
        "measurementLocation", wrist,
      ),
    )

    val record = SkinTemperatureRecord(
      startTime = testTime,
      startZoneOffset = testZoneOffset,
      endTime = testEndTime,
      endZoneOffset = null,
      deltas = listOf(delta),
      baseline = Temperature.celsius(33.0),
      measurementLocation = wrist,
      metadata = testMetadata,
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endTime" to testEndTime.toString(),
        "endZoneOffset" to null,
        "baseline" to mapOf("inFahrenheit" to Temperature.celsius(33.0).inFahrenheit, "inCelsius" to 33.0),
        "measurementLocation" to wrist,
        "deltas" to listOf(
          mapOf(
            "time" to testTime.plusSeconds(60).toString(),
            "delta" to mapOf("inFahrenheit" to TemperatureDelta.celsius(0.5).inFahrenheit, "inCelsius" to 0.5),
          )
        ),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(record),
    )

    // A record without a baseline still has the key, with a null value.
    val withoutBaseline = adapter.parseRecord(
      SkinTemperatureRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        deltas = emptyList(),
        metadata = testMetadata,
      )
    )
    assertTrue(withoutBaseline.containsKey("baseline"))
    assertEquals(null, withoutBaseline["baseline"])
    assertEquals(emptyList<Any>(), withoutBaseline["deltas"])
  }

  @Test
  fun vo2Max() {
    val adapter = ReactVo2MaxRecord()
    val method = Vo2MaxRecord.MEASUREMENT_METHOD_COOPER_TEST

    assertEquals(
      Vo2MaxRecord(testTime, null, defaultWriteMetadata, 45.0, method),
      adapter.writeOne(
        "time", testTime.toString(),
        "vo2MillilitersPerMinuteKilogram", 45.0,
        "measurementMethod", method,
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "vo2MillilitersPerMinuteKilogram" to 45.0,
        "measurementMethod" to method,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(Vo2MaxRecord(testTime, testZoneOffset, testMetadata, 45.0, method)),
    )
  }
}
