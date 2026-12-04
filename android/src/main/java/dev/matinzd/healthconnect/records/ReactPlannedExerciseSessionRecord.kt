package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.ExerciseCompletionGoal
import androidx.health.connect.client.records.ExercisePerformanceTarget
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.PlannedExerciseBlock
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PlannedExerciseStep
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/**
 * Completion goals and performance targets are sealed classes in the SDK. In JS they are
 * `{ type, ...fields }`, with the SDK property names as field names.
 */
class ReactPlannedExerciseSessionRecord : ReactHealthRecordImpl<PlannedExerciseSessionRecord>(
  "PlannedExerciseSession", PlannedExerciseSessionRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<PlannedExerciseSessionRecord> {
    return records.toMapList().map {
      val startTime = Instant.parse(it.getString("startTime"))
      val endTime = Instant.parse(it.getString("endTime"))
      val blocks = it.getArray("blocks")?.toMapList()?.map(::parseBlock) ?: emptyList()
      val exerciseType = it.getSafeInt("exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT)
      val metadata = convertMetadataFromJSMap(it.getMap("metadata"))

      if (it.getSafeBoolean("hasExplicitTime", true)) {
        PlannedExerciseSessionRecord(
          startTime = startTime,
          startZoneOffset = it.getZoneOffset("startZoneOffset"),
          endTime = endTime,
          endZoneOffset = it.getZoneOffset("endZoneOffset"),
          metadata = metadata,
          blocks = blocks,
          exerciseType = exerciseType,
          title = it.getString("title"),
          notes = it.getString("notes"),
        )
      } else {
        // A plan for a day, without a time: the SDK stores it at noon of that day.
        PlannedExerciseSessionRecord(
          metadata = metadata,
          startDate = startTime.atZone(ZoneId.systemDefault()).toLocalDate(),
          duration = Duration.between(startTime, endTime),
          blocks = blocks,
          exerciseType = exerciseType,
          title = it.getString("title"),
          notes = it.getString("notes"),
        )
      }
    }
  }

  override fun parseRecord(record: PlannedExerciseSessionRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endTime" to record.endTime.toString(),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "hasExplicitTime" to record.hasExplicitTime,
      "exerciseType" to record.exerciseType,
      "title" to record.title,
      "notes" to record.notes,
      "blocks" to record.blocks.map { block ->
        mapOf(
          "repetitions" to block.repetitions,
          "description" to block.description,
          "steps" to block.steps.map { step ->
            mapOf(
              "exerciseType" to step.exerciseType,
              "exercisePhase" to step.exercisePhase,
              "description" to step.description,
              "completionGoal" to completionGoalToJsMap(step.completionGoal),
              "performanceTargets" to step.performanceTargets.map(::performanceTargetToJsMap),
            )
          },
        )
      },
      "completedExerciseSessionId" to record.completedExerciseSessionId,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  private fun parseBlock(block: ReadableMap) = PlannedExerciseBlock(
    repetitions = block.getInt("repetitions"),
    steps = block.getArray("steps")?.toMapList()?.map(::parseStep) ?: emptyList(),
    description = block.getString("description"),
  )

  private fun parseStep(step: ReadableMap) = PlannedExerciseStep(
    exerciseType = step.getInt("exerciseType"),
    exercisePhase = step.getInt("exercisePhase"),
    completionGoal = parseCompletionGoal(step.getMap("completionGoal")),
    performanceTargets = step.getArray("performanceTargets")?.toMapList()?.map(::parsePerformanceTarget) ?: emptyList(),
    description = step.getString("description"),
  )

  private fun parseCompletionGoal(goal: ReadableMap?): ExerciseCompletionGoal {
    requireNotNull(goal) { "completionGoal is required" }
    return when (val type = goal.getString("type")) {
      "distance" -> ExerciseCompletionGoal.DistanceGoal(getLengthFromJsMap(goal.getMap("distance")))
      "distanceAndDuration" -> ExerciseCompletionGoal.DistanceAndDurationGoal(
        getLengthFromJsMap(goal.getMap("distance")), getDurationFromJsMap(goal.getMap("duration"))
      )
      "steps" -> ExerciseCompletionGoal.StepsGoal(goal.getInt("steps"))
      "duration" -> ExerciseCompletionGoal.DurationGoal(getDurationFromJsMap(goal.getMap("duration")))
      "repetitions" -> ExerciseCompletionGoal.RepetitionsGoal(goal.getInt("repetitions"))
      "totalCaloriesBurned" -> ExerciseCompletionGoal.TotalCaloriesBurnedGoal(getEnergyFromJsMap(goal.getMap("totalCalories")))
      "activeCaloriesBurned" -> ExerciseCompletionGoal.ActiveCaloriesBurnedGoal(getEnergyFromJsMap(goal.getMap("activeCalories")))
      "manualCompletion" -> ExerciseCompletionGoal.ManualCompletion
      "unknown" -> ExerciseCompletionGoal.UnknownGoal
      else -> throw IllegalArgumentException("Unknown completion goal type: $type")
    }
  }

  private fun parsePerformanceTarget(target: ReadableMap): ExercisePerformanceTarget {
    return when (val type = target.getString("type")) {
      "power" -> ExercisePerformanceTarget.PowerTarget(
        getPowerFromJsMap(target.getMap("minPower")), getPowerFromJsMap(target.getMap("maxPower"))
      )
      "speed" -> ExercisePerformanceTarget.SpeedTarget(
        getVelocityFromJsMap(target.getMap("minSpeed")), getVelocityFromJsMap(target.getMap("maxSpeed"))
      )
      "cadence" -> ExercisePerformanceTarget.CadenceTarget(target.getDouble("minCadence"), target.getDouble("maxCadence"))
      "heartRate" -> ExercisePerformanceTarget.HeartRateTarget(target.getDouble("minHeartRate"), target.getDouble("maxHeartRate"))
      "weight" -> ExercisePerformanceTarget.WeightTarget(getMassFromJsMap(target.getMap("mass")))
      "rateOfPerceivedExertion" -> ExercisePerformanceTarget.RateOfPerceivedExertionTarget(target.getInt("rpe"))
      "amrap" -> ExercisePerformanceTarget.AmrapTarget
      "unknown" -> ExercisePerformanceTarget.UnknownTarget
      else -> throw IllegalArgumentException("Unknown performance target type: $type")
    }
  }

  private fun getDurationFromJsMap(duration: ReadableMap?): Duration {
    requireNotNull(duration) { "duration is required" }
    return Duration.ofMillis((duration.getDouble("inSeconds") * 1000).toLong())
  }

  private fun durationToJsMap(duration: Duration) = mapOf("inSeconds" to duration.toMillis() / 1000.0)

  private fun completionGoalToJsMap(goal: ExerciseCompletionGoal): Map<String, Any?> = when (goal) {
    is ExerciseCompletionGoal.DistanceGoal -> mapOf("type" to "distance", "distance" to lengthToJsMap(goal.distance))
    is ExerciseCompletionGoal.DistanceAndDurationGoal -> mapOf(
      "type" to "distanceAndDuration",
      "distance" to lengthToJsMap(goal.distance),
      "duration" to durationToJsMap(goal.duration),
    )
    is ExerciseCompletionGoal.StepsGoal -> mapOf("type" to "steps", "steps" to goal.steps)
    is ExerciseCompletionGoal.DurationGoal -> mapOf("type" to "duration", "duration" to durationToJsMap(goal.duration))
    is ExerciseCompletionGoal.RepetitionsGoal -> mapOf("type" to "repetitions", "repetitions" to goal.repetitions)
    is ExerciseCompletionGoal.TotalCaloriesBurnedGoal ->
      mapOf("type" to "totalCaloriesBurned", "totalCalories" to energyToJsMap(goal.totalCalories))
    is ExerciseCompletionGoal.ActiveCaloriesBurnedGoal ->
      mapOf("type" to "activeCaloriesBurned", "activeCalories" to energyToJsMap(goal.activeCalories))
    is ExerciseCompletionGoal.ManualCompletion -> mapOf("type" to "manualCompletion")
    // UnknownGoal, and any subtype that a newer SDK adds.
    else -> mapOf("type" to "unknown")
  }

  private fun performanceTargetToJsMap(target: ExercisePerformanceTarget): Map<String, Any?> = when (target) {
    is ExercisePerformanceTarget.PowerTarget ->
      mapOf("type" to "power", "minPower" to powerToJsMap(target.minPower), "maxPower" to powerToJsMap(target.maxPower))
    is ExercisePerformanceTarget.SpeedTarget ->
      mapOf("type" to "speed", "minSpeed" to velocityToJsMap(target.minSpeed), "maxSpeed" to velocityToJsMap(target.maxSpeed))
    is ExercisePerformanceTarget.CadenceTarget ->
      mapOf("type" to "cadence", "minCadence" to target.minCadence, "maxCadence" to target.maxCadence)
    is ExercisePerformanceTarget.HeartRateTarget ->
      mapOf("type" to "heartRate", "minHeartRate" to target.minHeartRate, "maxHeartRate" to target.maxHeartRate)
    is ExercisePerformanceTarget.WeightTarget -> mapOf("type" to "weight", "mass" to massToJsMap(target.mass))
    is ExercisePerformanceTarget.RateOfPerceivedExertionTarget -> mapOf("type" to "rateOfPerceivedExertion", "rpe" to target.rpe)
    is ExercisePerformanceTarget.AmrapTarget -> mapOf("type" to "amrap")
    // UnknownTarget, and any subtype that a newer SDK adds.
    else -> mapOf("type" to "unknown")
  }
}
