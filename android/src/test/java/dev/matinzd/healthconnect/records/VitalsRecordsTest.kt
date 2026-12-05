package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.units.BloodGlucose
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.Pressure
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

    assertAggregateRequests(
      adapter,
      setOf(
        SkinTemperatureRecord.TEMPERATURE_DELTA_AVG,
        SkinTemperatureRecord.TEMPERATURE_DELTA_MAX,
        SkinTemperatureRecord.TEMPERATURE_DELTA_MIN,
      ),
    )
    val zeroDelta = mapOf("inFahrenheit" to 0.0, "inCelsius" to 0.0)
    assertEquals(
      mapOf(
        "TEMPERATURE_DELTA_AVG" to zeroDelta,
        "TEMPERATURE_DELTA_MAX" to zeroDelta,
        "TEMPERATURE_DELTA_MIN" to zeroDelta,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
    val deltaValues = mapOf(
      SkinTemperatureRecord.TEMPERATURE_DELTA_AVG to 0.25,
      SkinTemperatureRecord.TEMPERATURE_DELTA_MAX to 0.5,
      SkinTemperatureRecord.TEMPERATURE_DELTA_MIN to -0.1,
    )
    val aggResult = AggregationResult(
      emptyMap(),
      deltaValues.mapKeys { it.key.metricKey },
      setOf(DataOrigin("com.example.app")),
    )
    fun deltaMap(celsius: Double) = mapOf(
      "inFahrenheit" to TemperatureDelta.celsius(celsius).inFahrenheit,
      "inCelsius" to celsius,
    )
    assertEquals(
      mapOf(
        "TEMPERATURE_DELTA_AVG" to deltaMap(0.25),
        "TEMPERATURE_DELTA_MAX" to deltaMap(0.5),
        "TEMPERATURE_DELTA_MIN" to deltaMap(-0.1),
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(aggResult),
    )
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

  @Test
  fun bloodPressure() {
    val adapter = ReactBloodPressureRecord()
    val position = BloodPressureRecord.BODY_POSITION_SITTING_DOWN
    val location = BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_UPPER_ARM

    assertEquals(
      BloodPressureRecord(
        time = testTime,
        zoneOffset = null,
        metadata = defaultWriteMetadata,
        systolic = Pressure.millimetersOfMercury(120.0),
        diastolic = Pressure.millimetersOfMercury(80.0),
        bodyPosition = position,
        measurementLocation = location,
      ),
      adapter.writeOne(
        "time", testTime.toString(),
        "systolic", JavaOnlyMap.of("value", 120.0, "unit", "millimetersOfMercury"),
        "diastolic", JavaOnlyMap.of("value", 80.0, "unit", "millimetersOfMercury"),
        "bodyPosition", position,
        "measurementLocation", location,
      ),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "measurementLocation" to location,
        "bodyPosition" to position,
        "systolic" to mapOf("inMillimetersOfMercury" to 120.0),
        "diastolic" to mapOf("inMillimetersOfMercury" to 80.0),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        BloodPressureRecord(
          time = testTime,
          zoneOffset = testZoneOffset,
          metadata = testMetadata,
          systolic = Pressure.millimetersOfMercury(120.0),
          diastolic = Pressure.millimetersOfMercury(80.0),
          bodyPosition = position,
          measurementLocation = location,
        )
      ),
    )
    assertAggregateRequests(
      adapter,
      setOf(
        BloodPressureRecord.SYSTOLIC_AVG,
        BloodPressureRecord.SYSTOLIC_MIN,
        BloodPressureRecord.SYSTOLIC_MAX,
        BloodPressureRecord.DIASTOLIC_AVG,
        BloodPressureRecord.DIASTOLIC_MIN,
        BloodPressureRecord.DIASTOLIC_MAX,
      ),
    )
    val zeroPressure = mapOf("inMillimetersOfMercury" to 0.0)
    assertEquals(
      mapOf(
        "SYSTOLIC_AVG" to zeroPressure,
        "SYSTOLIC_MIN" to zeroPressure,
        "SYSTOLIC_MAX" to zeroPressure,
        "DIASTOLIC_AVG" to zeroPressure,
        "DIASTOLIC_MIN" to zeroPressure,
        "DIASTOLIC_MAX" to zeroPressure,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
    // A different value per metric, so a key that reads the wrong metric fails.
    val values = mapOf(
      BloodPressureRecord.SYSTOLIC_AVG to 120.0,
      BloodPressureRecord.SYSTOLIC_MIN to 110.0,
      BloodPressureRecord.SYSTOLIC_MAX to 130.0,
      BloodPressureRecord.DIASTOLIC_AVG to 80.0,
      BloodPressureRecord.DIASTOLIC_MIN to 70.0,
      BloodPressureRecord.DIASTOLIC_MAX to 90.0,
    )
    val result = AggregationResult(
      emptyMap(),
      values.mapKeys { it.key.metricKey },
      setOf(DataOrigin("com.example.app")),
    )
    fun mmHg(value: Double) = mapOf("inMillimetersOfMercury" to value)
    assertEquals(
      mapOf(
        "SYSTOLIC_AVG" to mmHg(120.0),
        "SYSTOLIC_MIN" to mmHg(110.0),
        "SYSTOLIC_MAX" to mmHg(130.0),
        "DIASTOLIC_AVG" to mmHg(80.0),
        "DIASTOLIC_MIN" to mmHg(70.0),
        "DIASTOLIC_MAX" to mmHg(90.0),
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(result),
    )
  }

  @Test
  fun heartRate() {
    val adapter = ReactHeartRateRecord()
    val sample = HeartRateRecord.Sample(testTime.plusSeconds(60), 72)

    assertEquals(
      HeartRateRecord(testTime, null, testEndTime, null, listOf(sample), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(JavaOnlyMap.of("time", testTime.plusSeconds(60).toString(), "beatsPerMinute", 72.0)),
      ),
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "endTime" to testEndTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endZoneOffset" to null,
        "samples" to listOf(mapOf("time" to testTime.plusSeconds(60).toString(), "beatsPerMinute" to 72.0)),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(HeartRateRecord(testTime, testZoneOffset, testEndTime, null, listOf(sample), testMetadata)),
    )
    assertAggregateRequests(
      adapter,
      setOf(HeartRateRecord.BPM_AVG, HeartRateRecord.BPM_MAX, HeartRateRecord.BPM_MIN, HeartRateRecord.MEASUREMENTS_COUNT),
    )
    assertEquals(
      mapOf(
        "BPM_AVG" to 0.0,
        "BPM_MAX" to 0.0,
        "BPM_MIN" to 0.0,
        "MEASUREMENTS_COUNT" to 0.0,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun restingHeartRate() {
    val adapter = ReactRestingHeartRateRecord()

    assertEquals(
      RestingHeartRateRecord(testTime, null, 58, defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "beatsPerMinute", 58.0),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "beatsPerMinute" to 58.0,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(RestingHeartRateRecord(testTime, testZoneOffset, 58, testMetadata)),
    )
    assertAggregateRequests(
      adapter,
      setOf(RestingHeartRateRecord.BPM_AVG, RestingHeartRateRecord.BPM_MAX, RestingHeartRateRecord.BPM_MIN),
    )
    assertEquals(
      mapOf("BPM_AVG" to 0.0, "BPM_MAX" to 0.0, "BPM_MIN" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }
}
