@file:OptIn(androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi::class)

package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseCompletionGoal
import androidx.health.connect.client.records.ExerciseLap
import androidx.health.connect.client.records.ExercisePerformanceTarget
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.PlannedExerciseBlock
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PlannedExerciseStep
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.Power
import androidx.health.connect.client.units.Pressure
import androidx.health.connect.client.units.Velocity
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.permissions.PermissionUtils
import dev.matinzd.healthconnect.utils.InvalidRecordField
import dev.matinzd.healthconnect.utils.InvalidRecordType
import dev.matinzd.healthconnect.utils.UnsupportedRecordField
import dev.matinzd.healthconnect.utils.resolveRecordAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.reflect.KClass

/**
 * Builds the fallback adapter directly for types that have a hand-written adapter, and compares
 * the two. The expected differences are listed per test; they document how the generic JS shape
 * differs from the hand-written one.
 */
class ReflectiveRecordAdapterTest {
  private fun <T : Record> fallback(type: String, k: KClass<T>) = ReflectiveRecordAdapter(type, k)

  /** Paths where two JS values differ. Numbers compare by value, so Int 4 equals Double 4.0. */
  private fun diff(a: Any?, b: Any?, path: String = ""): List<String> = when {
    a is Map<*, *> && b is Map<*, *> -> (a.keys + b.keys).map { it.toString() }.sorted().flatMap {
      val sub = if (path.isEmpty()) it else "$path.$it"
      if (!a.containsKey(it) || !b.containsKey(it)) listOf(sub) else diff(a[it], b[it], sub)
    }
    a is List<*> && b is List<*> && a.size == b.size -> a.indices.flatMap { diff(a[it], b[it], "$path[$it]") }
    a is Number && b is Number -> if (a.toDouble() == b.toDouble()) emptyList() else listOf(path)
    else -> if (a == b) emptyList() else listOf(path)
  }

  private fun <T : Record> assertSameAggregation(hand: ReactHealthRecordImpl<T>, fb: ReactHealthRecordImpl<T>) {
    assertEquals(hand.aggregateMetrics, fb.aggregateMetrics)
  }

  @Test
  fun speed() {
    val hand = ReactSpeedRecord()
    val fb = fallback("Speed", SpeedRecord::class)
    val record = SpeedRecord(
      startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
      samples = listOf(SpeedRecord.Sample(testTime, Velocity.metersPerSecond(3.0))), metadata = testMetadata,
    )

    assertEquals(emptyList<String>(), diff(hand.parseRecord(record), fb.parseRecord(record)))
    assertSameAggregation(hand, fb)
    assertEquals(
      listOf("SPEED_AVG", "SPEED_MAX", "SPEED_MIN"),
      diff(hand.parseAggregationResult(emptyAggregationResult), fb.parseAggregationResult(emptyAggregationResult)),
    )
    assertEquals(
      mapOf("SPEED_AVG" to null, "SPEED_MAX" to null, "SPEED_MIN" to null, "dataOrigins" to testDataOrigins),
      fb.parseAggregationResult(emptyAggregationResult),
    )

    // The JS shape that the hand-written adapter accepts also works for the fallback.
    val js = arrayOf<Any?>(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "samples", JavaOnlyArray.of(
        JavaOnlyMap.of("time", testTime.toString(), "speed", JavaOnlyMap.of("value", 3.0, "unit", "metersPerSecond"))
      ),
    )
    assertEquals(hand.writeOne(*js), fb.writeOne(*js))
  }

  @Test
  fun sleepSession() {
    val hand = ReactSleepSessionRecord()
    val fb = fallback("SleepSession", SleepSessionRecord::class)
    val stage = SleepSessionRecord.Stage(testTime, testTime.plusSeconds(1800), SleepSessionRecord.STAGE_TYPE_DEEP)
    val record = SleepSessionRecord(
      startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
      metadata = testMetadata, title = "Night", notes = "Slept well", stages = listOf(stage),
    )

    // Same keys and values; only `stage` is an Int in the fallback and a Double in the hand-written one.
    assertEquals(emptyList<String>(), diff(hand.parseRecord(record), fb.parseRecord(record)))
    assertEquals(SleepSessionRecord.STAGE_TYPE_DEEP, (fb.parseRecord(record)["stages"] as List<*>).map { (it as Map<*, *>)["stage"] }.single())
    assertSameAggregation(hand, fb)
    assertEquals(
      listOf("SLEEP_DURATION_TOTAL"),
      diff(hand.parseAggregationResult(emptyAggregationResult), fb.parseAggregationResult(emptyAggregationResult)),
    )

    // The fallback reads the notes from "notes"; the hand-written adapter reads "description".
    val expected = SleepSessionRecord(
      startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
      metadata = defaultWriteMetadata, title = "Night", notes = "Slept well", stages = listOf(stage),
    )
    assertEquals(
      expected,
      fb.writeOne(
        "startTime", testTime.toString(),
        "startZoneOffset", JavaOnlyMap.of("id", "-05:00", "totalSeconds", -18000.0),
        "endTime", testEndTime.toString(),
        "title", "Night",
        "notes", "Slept well",
        "stages", JavaOnlyArray.of(
          JavaOnlyMap.of(
            "startTime", testTime.toString(),
            "endTime", testTime.plusSeconds(1800).toString(),
            "stage", SleepSessionRecord.STAGE_TYPE_DEEP.toDouble(),
          )
        ),
      ),
    )
    // A record read back from the fallback can be written again, zone offset included.
    assertEquals(
      SleepSessionRecord(
        startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
        metadata = defaultWriteMetadata, title = "Night", notes = "Slept well", stages = listOf(stage),
      ),
      fb.parseWriteRecord(JavaOnlyArray.of(toJs(fb.parseRecord(record) - "metadata"))).single(),
    )
  }

  @Test
  fun exerciseSession() {
    val hand = ReactExerciseSessionRecord()
    val fb = fallback("ExerciseSession", ExerciseSessionRecord::class)
    val record = ExerciseSessionRecord(
      startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
      metadata = testMetadata, exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
      title = "Run", notes = null,
      laps = listOf(ExerciseLap(testTime, testTime.plusSeconds(600), Length.meters(1000.0))),
      segments = listOf(ExerciseSegment(testTime, testTime.plusSeconds(600), ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING, 3)),
    )

    // The fallback uses the SDK property names: `exerciseRouteResult` instead of `exerciseRoute`,
    // and it adds `plannedExerciseSessionId`.
    assertEquals(
      listOf("exerciseRoute", "exerciseRouteResult", "plannedExerciseSessionId"),
      diff(hand.parseRecord(record), fb.parseRecord(record)),
    )
    assertEquals(hand.parseRecord(record)["exerciseRoute"], fb.parseRecord(record)["exerciseRouteResult"])
    assertSameAggregation(hand, fb)

    // The hand-written adapter reads laps and segments both from "samples"; the fallback uses
    // the SDK names "laps" and "segments".
    assertEquals(
      ExerciseSessionRecord(
        startTime = testTime, startZoneOffset = null, endTime = testEndTime, endZoneOffset = null,
        metadata = defaultWriteMetadata, exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, title = "Run", notes = null,
        laps = listOf(ExerciseLap(testTime, testTime.plusSeconds(600), Length.meters(1000.0))),
        segments = listOf(ExerciseSegment(testTime, testTime.plusSeconds(600), ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING, 3)),
      ),
      fb.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING.toDouble(),
        "title", "Run",
        "laps", JavaOnlyArray.of(
          JavaOnlyMap.of(
            "startTime", testTime.toString(), "endTime", testTime.plusSeconds(600).toString(),
            "length", JavaOnlyMap.of("value", 1000.0, "unit", "meters"),
          )
        ),
        "segments", JavaOnlyArray.of(
          JavaOnlyMap.of(
            "startTime", testTime.toString(), "endTime", testTime.plusSeconds(600).toString(),
            "segmentType", ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING.toDouble(), "repetitions", 3.0,
          )
        ),
      ),
    )
  }

  @Test
  fun mindfulnessSession() {
    val hand = ReactMindfulnessSessionRecord()
    val fb = fallback("MindfulnessSession", MindfulnessSessionRecord::class)
    val record = MindfulnessSessionRecord(
      startTime = testTime, startZoneOffset = testZoneOffset, endTime = testEndTime, endZoneOffset = null,
      metadata = testMetadata, mindfulnessSessionType = MindfulnessSessionRecord.MINDFULNESS_SESSION_TYPE_MEDITATION,
      title = "Calm", notes = null,
    )

    assertEquals(emptyList<String>(), diff(hand.parseRecord(record), fb.parseRecord(record)))
    // The hand-written adapter does not aggregate, but the SDK class declares an aggregate metric,
    // so the fallback would.
    assertAggregationNotSupported(hand)
    assertEquals(setOf(MindfulnessSessionRecord.MINDFULNESS_DURATION_TOTAL), fb.aggregateMetrics)
    val js = arrayOf<Any?>(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "mindfulnessSessionType", MindfulnessSessionRecord.MINDFULNESS_SESSION_TYPE_MEDITATION.toDouble(),
      "title", "Calm",
    )
    assertEquals(hand.writeOne(*js), fb.writeOne(*js))
  }

  @Test
  fun weightBloodPressureAndBodyFat() {
    // The unit factories run on the JVM: the module's unit tests use the mockable android.jar.
    val weight = WeightRecord(testTime, testZoneOffset, Mass.kilograms(70.0), testMetadata)
    assertEquals(emptyList<String>(), diff(ReactWeightRecord().parseRecord(weight), fallback("Weight", WeightRecord::class).parseRecord(weight)))
    assertEquals(
      WeightRecord(testTime, null, Mass.kilograms(70.0), defaultWriteMetadata),
      fallback("Weight", WeightRecord::class).writeOne("time", testTime.toString(), "weight", JavaOnlyMap.of("value", 70.0, "unit", "kilograms")),
    )

    val pressure = BloodPressureRecord(
      time = testTime, zoneOffset = null, metadata = testMetadata,
      systolic = Pressure.millimetersOfMercury(120.0), diastolic = Pressure.millimetersOfMercury(80.0),
      bodyPosition = BloodPressureRecord.BODY_POSITION_SITTING_DOWN,
      measurementLocation = BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_UPPER_ARM,
    )
    val fbPressure = fallback("BloodPressure", BloodPressureRecord::class)
    assertEquals(emptyList<String>(), diff(ReactBloodPressureRecord().parseRecord(pressure), fbPressure.parseRecord(pressure)))
    assertEquals(
      BloodPressureRecord(
        time = testTime, zoneOffset = null, metadata = defaultWriteMetadata,
        systolic = Pressure.millimetersOfMercury(120.0), diastolic = Pressure.millimetersOfMercury(80.0),
        bodyPosition = BloodPressureRecord.BODY_POSITION_SITTING_DOWN,
        measurementLocation = BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_UPPER_ARM,
      ),
      fbPressure.writeOne(
        "time", testTime.toString(),
        "systolic", JavaOnlyMap.of("value", 120.0, "unit", "millimetersOfMercury"),
        "diastolic", JavaOnlyMap.of("value", 80.0, "unit", "millimetersOfMercury"),
        "bodyPosition", BloodPressureRecord.BODY_POSITION_SITTING_DOWN.toDouble(),
        "measurementLocation", BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_UPPER_ARM.toDouble(),
      ),
    )

    // Percentage is a bare number, as in the hand-written adapter.
    val fat = BodyFatRecord(testTime, null, Percentage(21.5), testMetadata)
    assertEquals(emptyList<String>(), diff(ReactBodyFatRecord().parseRecord(fat), fallback("BodyFat", BodyFatRecord::class).parseRecord(fat)))
    assertEquals(
      BodyFatRecord(testTime, null, Percentage(21.5), defaultWriteMetadata),
      fallback("BodyFat", BodyFatRecord::class).writeOne("time", testTime.toString(), "percentage", 21.5),
    )
  }

  @Test
  fun nutrition() {
    val hand = ReactNutritionRecord()
    val fb = fallback("Nutrition", NutritionRecord::class)
    val record = NutritionRecord(
      startTime = testTime, startZoneOffset = null, endTime = testEndTime, endZoneOffset = null,
      metadata = testMetadata, protein = Mass.grams(20.0), energy = Energy.kilocalories(300.0), name = "Lunch",
    )
    val handMap = hand.parseRecord(record)
    val fbMap = fb.parseRecord(record)

    // The hand-written adapter returns a zero unit map for a missing nutrient; the fallback returns null.
    val differences = diff(handMap, fbMap)
    assertTrue(differences.isNotEmpty())
    for (key in differences) {
      assertNull(key, fbMap[key])
      assertTrue(key, (handMap[key] as Map<*, *>).values.all { it == 0.0 })
    }
    println("Nutrition read keys that differ (zero map vs null): $differences")
    // The fallback finds every static metric; the hand-written adapter uses a subset.
    assertTrue(fb.aggregateMetrics.containsAll(hand.aggregateMetrics))
    println("Nutrition metrics only in the fallback: ${fb.aggregateMetrics.size - hand.aggregateMetrics.size}")
  }

  @Test
  fun plannedExerciseSessionHasNoHandWrittenAdapter() {
    val adapter = resolveRecordAdapter("PlannedExerciseSession") as ReflectiveRecordAdapter<*>
    assertEquals(PlannedExerciseSessionRecord::class, adapter.recordClass)
    assertSame(adapter, resolveRecordAdapter(PlannedExerciseSessionRecord::class))
    assertAggregationNotSupported(adapter)

    @Suppress("UNCHECKED_CAST")
    val written = (adapter as ReflectiveRecordAdapter<PlannedExerciseSessionRecord>).writeOne(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING.toDouble(),
      "title", "Intervals",
      "blocks", JavaOnlyArray.of(
        JavaOnlyMap.of(
          "repetitions", 2.0,
          "steps", JavaOnlyArray.of(
            JavaOnlyMap.of(
              "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING.toDouble(),
              "exercisePhase", PlannedExerciseStep.EXERCISE_PHASE_ACTIVE.toDouble(),
              "completionGoal", JavaOnlyMap.of("type", "DistanceGoal", "distance", JavaOnlyMap.of("value", 400.0, "unit", "meters")),
              "performanceTargets", JavaOnlyArray.of(
                JavaOnlyMap.of(
                  "type", "PowerTarget",
                  "minPower", JavaOnlyMap.of("value", 200.0, "unit", "watts"),
                  "maxPower", JavaOnlyMap.of("value", 250.0, "unit", "watts"),
                ),
              ),
            ),
          ),
        ),
      ),
    )
    val step = PlannedExerciseStep(
      exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
      exercisePhase = PlannedExerciseStep.EXERCISE_PHASE_ACTIVE,
      completionGoal = ExerciseCompletionGoal.DistanceGoal(Length.meters(400.0)),
      performanceTargets = listOf(ExercisePerformanceTarget.PowerTarget(Power.watts(200.0), Power.watts(250.0))),
    )
    assertEquals(
      PlannedExerciseSessionRecord(
        startTime = testTime, startZoneOffset = null, endTime = testEndTime, endZoneOffset = null,
        metadata = defaultWriteMetadata, blocks = listOf(PlannedExerciseBlock(2, listOf(step))),
        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, title = "Intervals",
      ),
      written,
    )

    val read = adapter.parseRecord(written)
    val readStep = ((read["blocks"] as List<*>).single() as Map<*, *>)["steps"].let { (it as List<*>).single() as Map<*, *> }
    assertEquals(
      mapOf("type" to "DistanceGoal", "distance" to mapOf("inMeters" to 400.0, "inKilometers" to 0.4, "inMiles" to Length.meters(400.0).inMiles, "inInches" to Length.meters(400.0).inInches, "inFeet" to Length.meters(400.0).inFeet)),
      readStep["completionGoal"],
    )
    assertEquals("PowerTarget", ((readStep["performanceTargets"] as List<*>).single() as Map<*, *>)["type"])
    // As with hand-written adapters, units are read as `in*` maps and written as { value, unit },
    // so a read result with units cannot be written back unchanged.
  }

  @Test
  fun invalidInputHasClearErrors() {
    val fb = fallback("Weight", WeightRecord::class)
    val missing = assertThrows(InvalidRecordField::class.java) { fb.writeOne("time", testTime.toString()) }
    assertEquals("Invalid value for Weight.weight: value is required", missing.message)
    val unit = assertThrows(InvalidRecordField::class.java) {
      fb.writeOne("time", testTime.toString(), "weight", JavaOnlyMap.of("value", 70.0, "unit", "stones"))
    }
    assertEquals("Invalid value for Weight.weight: unknown Mass unit 'stones'", unit.message)
    assertThrows(InvalidRecordField::class.java) {
      fb.writeOne("time", "yesterday", "weight", JavaOnlyMap.of("value", 70.0, "unit", "kilograms"))
    }
    assertThrows(InvalidRecordField::class.java) {
      fb.writeOne("time", testTime.toString(), "weight", "heavy")
    }
    // SDK validation keeps its IllegalArgumentException (ARGUMENT_VALIDATION_ERROR).
    assertThrows(IllegalArgumentException::class.java) {
      fallback("Speed", SpeedRecord::class).writeOne("startTime", testEndTime.toString(), "endTime", testTime.toString(), "samples", JavaOnlyArray())
    }
    assertThrows(InvalidRecordField::class.java) {
      fallback("PlannedExerciseSession", PlannedExerciseSessionRecord::class).writeOne(
        "startTime", testTime.toString(), "endTime", testEndTime.toString(), "exerciseType", 1.0,
        "blocks", JavaOnlyArray.of(JavaOnlyMap.of("repetitions", 1.0, "steps", JavaOnlyArray.of(
          JavaOnlyMap.of("exerciseType", 1.0, "exercisePhase", 1.0, "completionGoal", JavaOnlyMap.of("type", "NoSuchGoal")),
        ))),
      )
    }
  }

  @Test
  fun lookupOrder() {
    // A hand-written type resolves to its hand-written adapter, never to the fallback.
    assertTrue(resolveRecordAdapter("Steps") is ReactStepsRecord)
    assertTrue(resolveRecordAdapter(SpeedRecord::class) is ReactSpeedRecord)
    assertNull(ReflectiveRecordAdapter.forType("Steps"))

    // Unknown types keep their behaviour.
    assertNull(resolveRecordAdapter("NotARecord"))
    assertNull(resolveRecordAdapter(null as String?))
    assertThrows(InvalidRecordType::class.java) { ReactHealthRecord.getRecordByType("NotARecord") }
    assertNull(ReflectiveRecordAdapter.forType("../Steps"))

    // The Record interfaces of the SDK package and non-Record classes are rejected.
    assertNull(ReflectiveRecordAdapter.forType("Instantaneous"))
    assertNull(ReflectiveRecordAdapter.forType("Interval"))
    assertNull(ReflectiveRecordAdapter.forType("Series"))
    assertNull(ReflectiveRecordAdapter.forClass(String::class.java))
    assertNull(ReflectiveRecordAdapter.forClass(ExerciseLap::class.java))

    // The fallback adapter is cached.
    assertSame(resolveRecordAdapter("PlannedExerciseSession"), resolveRecordAdapter("PlannedExerciseSession"))
    assertEquals(PlannedExerciseSessionRecord::class, ReactHealthRecord.getRecordByType("PlannedExerciseSession"))
  }

  @Test
  fun grantedPermissionsOfFallbackTypes() {
    val adapters = PermissionUtils.fallbackAdaptersFor(
      setOf("android.permission.health.READ_PLANNED_EXERCISE", "android.permission.health.READ_STEPS", "not.a.permission")
    )
    assertTrue(adapters.any { it.recordType == "PlannedExerciseSession" })
    assertTrue(adapters.none { it.recordType == "Steps" })
  }

  @Test
  fun unsupportedFieldError() {
    val error = UnsupportedRecordField("Foo", "bar", "type java.io.File")
    assertEquals("Unsupported field Foo.bar: type java.io.File", error.message)
  }

  /** Converts a read result to the JS values the bridge sends back: every number is a Double. */
  private fun toJs(value: Any?): Any? = when (value) {
    is Map<*, *> -> JavaOnlyMap().apply {
      value.forEach { (k, v) ->
        when (val js = toJs(v)) {
          null -> putNull(k as String)
          is String -> putString(k as String, js)
          is Boolean -> putBoolean(k as String, js)
          is Double -> putDouble(k as String, js)
          is JavaOnlyMap -> putMap(k as String, js)
          is JavaOnlyArray -> putArray(k as String, js)
        }
      }
    }
    is List<*> -> JavaOnlyArray.from(value.map { toJs(it) })
    is Number -> value.toDouble()
    else -> value
  }
}
