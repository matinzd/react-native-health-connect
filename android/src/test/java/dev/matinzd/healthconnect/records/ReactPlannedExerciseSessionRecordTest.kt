package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.ExerciseCompletionGoal
import androidx.health.connect.client.records.ExercisePerformanceTarget
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.PlannedExerciseBlock
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PlannedExerciseStep
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Power
import androidx.health.connect.client.units.Velocity
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class ReactPlannedExerciseSessionRecordTest {
  private val adapter = ReactPlannedExerciseSessionRecord()
  private val running = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
  private val active = PlannedExerciseStep.EXERCISE_PHASE_ACTIVE

  private fun unit(value: Double, unit: String) = JavaOnlyMap.of("value", value, "unit", unit)
  private fun seconds(value: Double) = JavaOnlyMap.of("inSeconds", value)

  // Every completion goal subtype: the JS input and the SDK value it parses to.
  private val goals: List<Pair<JavaOnlyMap, ExerciseCompletionGoal>> = listOf(
    JavaOnlyMap.of("type", "distance", "distance", unit(5000.0, "meters")) to
      ExerciseCompletionGoal.DistanceGoal(Length.meters(5000.0)),
    JavaOnlyMap.of("type", "distanceAndDuration", "distance", unit(1.0, "kilometers"), "duration", seconds(300.0)) to
      ExerciseCompletionGoal.DistanceAndDurationGoal(Length.kilometers(1.0), Duration.ofMinutes(5)),
    JavaOnlyMap.of("type", "steps", "steps", 1000) to ExerciseCompletionGoal.StepsGoal(1000),
    JavaOnlyMap.of("type", "duration", "duration", seconds(90.5)) to
      ExerciseCompletionGoal.DurationGoal(Duration.ofMillis(90_500)),
    JavaOnlyMap.of("type", "repetitions", "repetitions", 12) to ExerciseCompletionGoal.RepetitionsGoal(12),
    JavaOnlyMap.of("type", "totalCaloriesBurned", "totalCalories", unit(300.0, "kilocalories")) to
      ExerciseCompletionGoal.TotalCaloriesBurnedGoal(Energy.kilocalories(300.0)),
    JavaOnlyMap.of("type", "activeCaloriesBurned", "activeCalories", unit(200.0, "kilocalories")) to
      ExerciseCompletionGoal.ActiveCaloriesBurnedGoal(Energy.kilocalories(200.0)),
    JavaOnlyMap.of("type", "manualCompletion") to ExerciseCompletionGoal.ManualCompletion,
    JavaOnlyMap.of("type", "unknown") to ExerciseCompletionGoal.UnknownGoal,
  )

  // Every performance target subtype.
  private val targets: List<Pair<JavaOnlyMap, ExercisePerformanceTarget>> = listOf(
    JavaOnlyMap.of("type", "power", "minPower", unit(200.0, "watts"), "maxPower", unit(250.0, "watts")) to
      ExercisePerformanceTarget.PowerTarget(Power.watts(200.0), Power.watts(250.0)),
    JavaOnlyMap.of(
      "type", "speed", "minSpeed", unit(3.0, "metersPerSecond"), "maxSpeed", unit(4.0, "metersPerSecond")
    ) to ExercisePerformanceTarget.SpeedTarget(Velocity.metersPerSecond(3.0), Velocity.metersPerSecond(4.0)),
    JavaOnlyMap.of("type", "cadence", "minCadence", 80.0, "maxCadence", 90.0) to
      ExercisePerformanceTarget.CadenceTarget(80.0, 90.0),
    JavaOnlyMap.of("type", "heartRate", "minHeartRate", 140.0, "maxHeartRate", 160.0) to
      ExercisePerformanceTarget.HeartRateTarget(140.0, 160.0),
    JavaOnlyMap.of("type", "weight", "mass", unit(60.0, "kilograms")) to
      ExercisePerformanceTarget.WeightTarget(Mass.kilograms(60.0)),
    JavaOnlyMap.of("type", "rateOfPerceivedExertion", "rpe", 7) to
      ExercisePerformanceTarget.RateOfPerceivedExertionTarget(7),
    JavaOnlyMap.of("type", "amrap") to ExercisePerformanceTarget.AmrapTarget,
    JavaOnlyMap.of("type", "unknown") to ExercisePerformanceTarget.UnknownTarget,
  )

  // One step per goal; every target is on the first step.
  private fun jsBlocks() = JavaOnlyArray.of(
    JavaOnlyMap.of(
      "repetitions", 2,
      "description", "Intervals",
      "steps", JavaOnlyArray.from(goals.mapIndexed { i, (goal, _) ->
        JavaOnlyMap.of(
          "exerciseType", running,
          "exercisePhase", active,
          "completionGoal", goal,
          "performanceTargets", JavaOnlyArray.from(if (i == 0) targets.map { it.first } else emptyList()),
          "description", "Step $i",
        )
      }),
    )
  )

  private val sdkBlocks = listOf(
    PlannedExerciseBlock(
      repetitions = 2,
      description = "Intervals",
      steps = goals.mapIndexed { i, (_, goal) ->
        PlannedExerciseStep(
          exerciseType = running,
          exercisePhase = active,
          completionGoal = goal,
          performanceTargets = if (i == 0) targets.map { it.second } else emptyList(),
          description = "Step $i",
        )
      },
    )
  )

  @Test
  fun parseWriteRecordCoversEveryGoalAndTarget() {
    assertEquals(
      PlannedExerciseSessionRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        metadata = defaultWriteMetadata,
        blocks = sdkBlocks,
        exerciseType = running,
        title = "Tempo",
        notes = "Easy start",
      ),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "exerciseType", running,
        "title", "Tempo",
        "notes", "Easy start",
        "blocks", jsBlocks(),
      ),
    )
  }

  @Test
  fun parseWriteRecordKeepsZoneOffsets() {
    val record = adapter.writeOne(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "startZoneOffset", JavaOnlyMap.of("id", "-05:00", "totalSeconds", -18000),
      "endZoneOffset", JavaOnlyMap.of("id", "+01:00", "totalSeconds", 3600.0),
      "blocks", JavaOnlyArray(),
    )

    assertEquals(testZoneOffset, record.startZoneOffset)
    assertEquals(ZoneOffset.ofHours(1), record.endZoneOffset)
  }

  @Test
  fun parseWriteRecordWithoutExplicitTimeUsesTheDate() {
    val record = adapter.writeOne(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "hasExplicitTime", false,
      "exerciseType", running,
    )

    assertEquals(
      PlannedExerciseSessionRecord(
        metadata = defaultWriteMetadata,
        startDate = testTime.atZone(ZoneId.systemDefault()).toLocalDate(),
        duration = Duration.ofHours(1),
        blocks = emptyList(),
        exerciseType = running,
      ),
      record,
    )
    assertEquals(false, record.hasExplicitTime)
  }

  @Test
  fun parseWriteRecordRejectsAnUnknownGoalType() {
    val step = JavaOnlyMap.of(
      "exerciseType", running,
      "exercisePhase", active,
      "completionGoal", JavaOnlyMap.of("type", "laps"),
    )

    assertThrows(IllegalArgumentException::class.java) {
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "blocks", JavaOnlyArray.of(JavaOnlyMap.of("repetitions", 1, "steps", JavaOnlyArray.of(step))),
      )
    }
  }

  @Test
  fun parseRecord() {
    val record = PlannedExerciseSessionRecord(
      startTime = testTime,
      startZoneOffset = testZoneOffset,
      endTime = testEndTime,
      endZoneOffset = null,
      metadata = testMetadata,
      blocks = sdkBlocks,
      exerciseType = running,
      title = "Tempo",
      notes = null,
    )

    val energy = { kcal: Double -> energyToJsMap(Energy.kilocalories(kcal)) }
    val expectedGoals = listOf(
      mapOf("type" to "distance", "distance" to lengthToJsMap(Length.meters(5000.0))),
      mapOf(
        "type" to "distanceAndDuration",
        "distance" to lengthToJsMap(Length.kilometers(1.0)),
        "duration" to mapOf("inSeconds" to 300.0),
      ),
      mapOf("type" to "steps", "steps" to 1000),
      mapOf("type" to "duration", "duration" to mapOf("inSeconds" to 90.5)),
      mapOf("type" to "repetitions", "repetitions" to 12),
      mapOf("type" to "totalCaloriesBurned", "totalCalories" to energy(300.0)),
      mapOf("type" to "activeCaloriesBurned", "activeCalories" to energy(200.0)),
      mapOf("type" to "manualCompletion"),
      mapOf("type" to "unknown"),
    )
    val expectedTargets = listOf(
      mapOf("type" to "power", "minPower" to powerToJsMap(Power.watts(200.0)), "maxPower" to powerToJsMap(Power.watts(250.0))),
      mapOf(
        "type" to "speed",
        "minSpeed" to velocityToJsMap(Velocity.metersPerSecond(3.0)),
        "maxSpeed" to velocityToJsMap(Velocity.metersPerSecond(4.0)),
      ),
      mapOf("type" to "cadence", "minCadence" to 80.0, "maxCadence" to 90.0),
      mapOf("type" to "heartRate", "minHeartRate" to 140.0, "maxHeartRate" to 160.0),
      mapOf("type" to "weight", "mass" to massToJsMap(Mass.kilograms(60.0))),
      mapOf("type" to "rateOfPerceivedExertion", "rpe" to 7),
      mapOf("type" to "amrap"),
      mapOf("type" to "unknown"),
    )

    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endTime" to testEndTime.toString(),
        "endZoneOffset" to null,
        "hasExplicitTime" to true,
        "exerciseType" to running,
        "title" to "Tempo",
        "notes" to null,
        "blocks" to listOf(
          mapOf(
            "repetitions" to 2,
            "description" to "Intervals",
            "steps" to expectedGoals.mapIndexed { i, goal ->
              mapOf(
                "exerciseType" to running,
                "exercisePhase" to active,
                "description" to "Step $i",
                "completionGoal" to goal,
                "performanceTargets" to if (i == 0) expectedTargets else emptyList(),
              )
            },
          )
        ),
        "completedExerciseSessionId" to null,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(record),
    )
  }

  @Test
  fun parseRecordReturnsTheCompletedSessionId() {
    // Only Health Connect sets completedExerciseSessionId; its constructor is not public API.
    val record = PlannedExerciseSessionRecord::class.java.getDeclaredConstructor(
      Instant::class.java, ZoneOffset::class.java, Instant::class.java, ZoneOffset::class.java,
      Metadata::class.java, Boolean::class.javaPrimitiveType, Int::class.javaPrimitiveType,
      String::class.java, List::class.java, String::class.java, String::class.java,
    ).newInstance(testTime, null, testEndTime, null, testMetadata, true, running, "session-1", emptyList<Any>(), null, null)

    assertEquals("session-1", adapter.parseRecord(record)["completedExerciseSessionId"])
  }

  @Test
  fun aggregationIsNotSupported() {
    assertAggregationNotSupported(adapter)
  }
}
