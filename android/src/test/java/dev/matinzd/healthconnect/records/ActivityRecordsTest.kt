package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsCadenceRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Power
import androidx.health.connect.client.units.Velocity
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityRecordsTest {
  private val sampleTime = testTime.plusSeconds(60)

  private fun intervalMap(vararg values: Pair<String, Any?>) = mapOf(
    "startTime" to testTime.toString(),
    "endTime" to testEndTime.toString(),
    "startZoneOffset" to testZoneOffsetMap,
    "endZoneOffset" to null,
    *values,
    "metadata" to expectedMetadataMap,
  )

  @Test
  fun activeCaloriesBurned() {
    val adapter = ReactActiveCaloriesBurnedRecord()

    assertEquals(
      ActiveCaloriesBurnedRecord(testTime, null, testEndTime, null, Energy.kilocalories(250.0), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "energy", JavaOnlyMap.of("value", 250.0, "unit", "kilocalories"),
      ),
    )
    assertEquals(
      intervalMap("energy" to mapOf(
        "inCalories" to 250000.0, "inJoules" to 1046000.0001648496,
        "inKilocalories" to 250.0, "inKilojoules" to 1046.0000001648496,
      )),
      adapter.parseRecord(
        ActiveCaloriesBurnedRecord(testTime, testZoneOffset, testEndTime, null, Energy.kilocalories(250.0), testMetadata)
      ),
    )
    assertAggregateRequests(adapter, setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL))
    assertEquals(
      mapOf("ACTIVE_CALORIES_TOTAL" to zeroEnergyMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun activityIntensity() {
    val adapter = ReactActivityIntensityRecord()
    val type = ActivityIntensityRecord.ACTIVITY_INTENSITY_TYPE_VIGOROUS

    assertEquals(
      ActivityIntensityRecord(testTime, null, testEndTime, null, defaultWriteMetadata, type),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "activityIntensityType", type,
      ),
    )
    assertEquals(
      intervalMap("activityIntensityType" to type),
      adapter.parseRecord(ActivityIntensityRecord(testTime, testZoneOffset, testEndTime, null, testMetadata, type)),
    )
    assertAggregateRequests(
      adapter,
      setOf(
        ActivityIntensityRecord.DURATION_TOTAL,
        ActivityIntensityRecord.MODERATE_DURATION_TOTAL,
        ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL,
        ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL,
      ),
    )
    assertEquals(
      mapOf(
        "DURATION_TOTAL" to mapOf("inSeconds" to 0.0),
        "MODERATE_DURATION_TOTAL" to mapOf("inSeconds" to 0.0),
        "VIGOROUS_DURATION_TOTAL" to mapOf("inSeconds" to 0.0),
        "INTENSITY_MINUTES_TOTAL" to 0.0,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun cyclingPedalingCadence() {
    val adapter = ReactCyclingPedalingCadenceRecord()
    val sample = CyclingPedalingCadenceRecord.Sample(sampleTime, 85.0)

    assertEquals(
      CyclingPedalingCadenceRecord(testTime, null, testEndTime, null, listOf(sample), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(JavaOnlyMap.of("time", sampleTime.toString(), "revolutionsPerMinute", 85.0)),
      ),
    )
    assertEquals(
      intervalMap("samples" to listOf(mapOf("time" to sampleTime.toString(), "revolutionsPerMinute" to 85.0))),
      adapter.parseRecord(
        CyclingPedalingCadenceRecord(testTime, testZoneOffset, testEndTime, null, listOf(sample), testMetadata)
      ),
    )
    assertAggregateRequests(
      adapter,
      setOf(CyclingPedalingCadenceRecord.RPM_AVG, CyclingPedalingCadenceRecord.RPM_MAX, CyclingPedalingCadenceRecord.RPM_MIN),
    )
    assertEquals(
      mapOf("RPM_AVG" to 0.0, "RPM_MAX" to 0.0, "RPM_MIN" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun distance() {
    val adapter = ReactDistanceRecord()

    assertEquals(
      DistanceRecord(testTime, null, testEndTime, null, Length.kilometers(5.0), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "distance", JavaOnlyMap.of("value", 5.0, "unit", "kilometers"),
      ),
    )
    assertEquals(
      intervalMap("distance" to mapOf(
        "inMeters" to 5000.0, "inKilometers" to 5.0, "inMiles" to 3.106863683249034,
        "inInches" to 196850.39370078742, "inFeet" to 16404.199475065616,
      )),
      adapter.parseRecord(DistanceRecord(testTime, testZoneOffset, testEndTime, null, Length.meters(5000.0), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(DistanceRecord.DISTANCE_TOTAL))
    assertEquals(
      mapOf("DISTANCE" to zeroLengthMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun elevationGained() {
    val adapter = ReactElevationGainedRecord()

    assertEquals(
      ElevationGainedRecord(testTime, null, testEndTime, null, Length.feet(30.0), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "elevation", JavaOnlyMap.of("value", 30.0, "unit", "feet"),
      ),
    )
    assertEquals(
      intervalMap("elevation" to mapOf(
        "inMeters" to 10.0, "inKilometers" to 0.01, "inMiles" to 0.006213727366498068,
        "inInches" to 393.7007874015748, "inFeet" to 32.808398950131235,
      )),
      adapter.parseRecord(ElevationGainedRecord(testTime, testZoneOffset, testEndTime, null, Length.meters(10.0), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(ElevationGainedRecord.ELEVATION_GAINED_TOTAL))
    assertEquals(
      mapOf("ELEVATION_GAINED_TOTAL" to zeroLengthMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun floorsClimbed() {
    val adapter = ReactFloorsClimbedRecord()

    assertEquals(
      FloorsClimbedRecord(testTime, null, testEndTime, null, 12.0, defaultWriteMetadata),
      adapter.writeOne("startTime", testTime.toString(), "endTime", testEndTime.toString(), "floors", 12.0),
    )
    assertEquals(
      intervalMap("floors" to 12.0),
      adapter.parseRecord(FloorsClimbedRecord(testTime, testZoneOffset, testEndTime, null, 12.0, testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL))
    assertEquals(
      mapOf("FLOORS_CLIMBED_TOTAL" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun power() {
    val adapter = ReactPowerRecord()
    val sample = PowerRecord.Sample(sampleTime, Power.watts(200.0))

    assertEquals(
      PowerRecord(testTime, null, testEndTime, null, listOf(sample), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(
          JavaOnlyMap.of("time", sampleTime.toString(), "power", JavaOnlyMap.of("value", 200.0, "unit", "watts"))
        ),
      ),
    )
    assertEquals(
      intervalMap(
        "samples" to listOf(mapOf(
          "time" to sampleTime.toString(),
          "power" to mapOf("inWatts" to 200.0, "inKilocaloriesPerDay" to 4130.019122669991),
        ))
      ),
      adapter.parseRecord(PowerRecord(testTime, testZoneOffset, testEndTime, null, listOf(sample), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(PowerRecord.POWER_AVG, PowerRecord.POWER_MAX, PowerRecord.POWER_MIN))
    assertEquals(
      mapOf(
        "POWER_AVG" to zeroPowerMap,
        "POWER_MAX" to zeroPowerMap,
        "POWER_MIN" to zeroPowerMap,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun speed() {
    val adapter = ReactSpeedRecord()
    val sample = SpeedRecord.Sample(sampleTime, Velocity.metersPerSecond(3.0))

    assertEquals(
      SpeedRecord(testTime, null, testEndTime, null, listOf(sample), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(
          JavaOnlyMap.of("time", sampleTime.toString(), "speed", JavaOnlyMap.of("value", 3.0, "unit", "metersPerSecond"))
        ),
      ),
    )
    assertEquals(
      intervalMap(
        "samples" to listOf(mapOf("time" to sampleTime.toString(), "speed" to mapOf(
          "inKilometersPerHour" to 10.799999999999999, "inMetersPerSecond" to 3.0, "inMilesPerHour" to 6.710803507520401,
        )))
      ),
      adapter.parseRecord(SpeedRecord(testTime, testZoneOffset, testEndTime, null, listOf(sample), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(SpeedRecord.SPEED_AVG, SpeedRecord.SPEED_MIN, SpeedRecord.SPEED_MAX))
    assertEquals(
      mapOf(
        "SPEED_AVG" to zeroVelocityMap,
        "SPEED_MAX" to zeroVelocityMap,
        "SPEED_MIN" to zeroVelocityMap,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun stepsCadence() {
    val adapter = ReactStepsCadenceRecord()
    val sample = StepsCadenceRecord.Sample(sampleTime, 160.0)

    // "count" is the legacy write key, still accepted for apps that worked around the old bug.
    assertEquals(
      StepsCadenceRecord(testTime, null, testEndTime, null, listOf(sample), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(JavaOnlyMap.of("time", sampleTime.toString(), "count", 160.0)),
      ),
    )
    assertEquals(
      intervalMap("samples" to listOf(mapOf("time" to sampleTime.toString(), "rate" to 160.0))),
      adapter.parseRecord(StepsCadenceRecord(testTime, testZoneOffset, testEndTime, null, listOf(sample), testMetadata)),
    )
    assertAggregateRequests(
      adapter,
      setOf(StepsCadenceRecord.RATE_AVG, StepsCadenceRecord.RATE_MAX, StepsCadenceRecord.RATE_MIN),
    )
    assertEquals(
      mapOf("RATE_AVG" to 0.0, "RATE_MAX" to 0.0, "RATE_MIN" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun stepsCadenceWriteReadsRate() {
    val adapter = ReactStepsCadenceRecord()

    // StepsCadenceSample in base.types.ts is { time, rate }, the same key the read side returns.
    assertEquals(
      listOf(StepsCadenceRecord.Sample(sampleTime, 160.0)),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "samples", JavaOnlyArray.of(JavaOnlyMap.of("time", sampleTime.toString(), "rate", 160.0)),
      ).samples,
    )
  }

  @Test
  fun totalCaloriesBurned() {
    val adapter = ReactTotalCaloriesBurnedRecord()

    assertEquals(
      TotalCaloriesBurnedRecord(testTime, null, testEndTime, null, Energy.kilojoules(900.0), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "energy", JavaOnlyMap.of("value", 900.0, "unit", "kilojoules"),
      ),
    )
    assertEquals(
      intervalMap("energy" to mapOf(
        "inCalories" to 2000000.0, "inJoules" to 8368000.001318797,
        "inKilocalories" to 2000.0, "inKilojoules" to 8368.000001318796,
      )),
      adapter.parseRecord(
        TotalCaloriesBurnedRecord(testTime, testZoneOffset, testEndTime, null, Energy.kilocalories(2000.0), testMetadata)
      ),
    )
    assertAggregateRequests(adapter, setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL))
    assertEquals(
      mapOf("ENERGY_TOTAL" to zeroEnergyMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun wheelchairPushes() {
    val adapter = ReactWheelchairPushesRecord()

    assertEquals(
      WheelchairPushesRecord(testTime, null, testEndTime, null, 120, defaultWriteMetadata),
      adapter.writeOne("startTime", testTime.toString(), "endTime", testEndTime.toString(), "count", 120.0),
    )
    assertEquals(
      intervalMap("count" to 120.0),
      adapter.parseRecord(WheelchairPushesRecord(testTime, testZoneOffset, testEndTime, null, 120, testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(WheelchairPushesRecord.COUNT_TOTAL))
    assertEquals(
      mapOf("COUNT_TOTAL" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }
}
