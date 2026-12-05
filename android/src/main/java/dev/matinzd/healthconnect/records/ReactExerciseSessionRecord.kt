package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.ExerciseLap
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactExerciseSessionRecord : ReactHealthRecordImpl<ExerciseSessionRecord>(
  "ExerciseSession", ExerciseSessionRecord::class, setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
) {
  override fun parseWriteRecord(records: ReadableArray): List<ExerciseSessionRecord> {
    return records.toMapList().map {
      val routeList = it.getMap("exerciseRoute")?.getArray("route")?.toMapList()?.map { sample ->
        ExerciseRoute.Location(
          time = Instant.parse(sample.getString("time")),
          latitude = sample.getDouble("latitude"),
          longitude = sample.getDouble("longitude"),
          horizontalAccuracy = sample.getMap("horizontalAccuracy")?.let { getLengthFromJsMap(it) },
          verticalAccuracy = sample.getMap("verticalAccuracy")?.let { getLengthFromJsMap(it) },
          altitude = sample.getMap("altitude")?.let { getLengthFromJsMap(it) },
        )
      } ?: emptyList()

      ExerciseSessionRecord(
        startTime = Instant.parse(it.getString("startTime")),
        endTime = Instant.parse(it.getString("endTime")),
        startZoneOffset = it.getZoneOffset("startZoneOffset"),
        endZoneOffset = it.getZoneOffset("endZoneOffset"),
        exerciseType = it.getSafeInt(
          "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
        ),
        notes = it.getString("notes"),
        title = it.getString("title"),
        laps = it.getArray("laps")?.toMapList()?.map { sample ->
          ExerciseLap(
            startTime = Instant.parse(sample.getString("startTime")),
            endTime = Instant.parse(sample.getString("endTime")),
            length = getLengthFromJsMap(sample.getMap("length")),
          )
        } ?: emptyList(),
        segments = it.getArray("segments")?.toMapList()?.map { sample ->
          ExerciseSegment(
            startTime = Instant.parse(sample.getString("startTime")),
            endTime = Instant.parse(sample.getString("endTime")),
            segmentType = sample.getSafeInt(
              "segmentType", ExerciseSegment.EXERCISE_SEGMENT_TYPE_UNKNOWN
            ),
            repetitions = sample.getSafeInt("repetitions", 0),
          )
        } ?: emptyList(),
        exerciseRoute = if (routeList.isNotEmpty()) {
          ExerciseRoute(
            route = routeList,
          )
        } else {
          null
        },
        plannedExerciseSessionId = it.getString("plannedExerciseSessionId"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: ExerciseSessionRecord): Map<String, Any?> {
    val exerciseRoute: Map<String, Any?> = when (val result = record.exerciseRouteResult) {
      is ExerciseRouteResult.Data -> mapOf(
        "type" to "DATA",
        "route" to parseExerciseRoute(result.exerciseRoute),
      )
      is ExerciseRouteResult.NoData -> mapOf("type" to "NO_DATA", "route" to emptyList<Any>())
      is ExerciseRouteResult.ConsentRequired -> mapOf("type" to "CONSENT_REQUIRED", "route" to emptyList<Any>())
      else -> emptyMap()
    }

    return mapOf(
      "startTime" to record.startTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endTime" to record.endTime.toString(),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "notes" to record.notes,
      "title" to record.title,
      "exerciseType" to record.exerciseType,
      "laps" to record.laps.map {
        mapOf(
          "startTime" to it.startTime.toString(),
          "endTime" to it.endTime.toString(),
          "length" to lengthToJsMap(it.length),
        )
      },
      "segments" to record.segments.map {
        mapOf(
          "startTime" to it.startTime.toString(),
          "endTime" to it.endTime.toString(),
          "repetitions" to it.repetitions.toDouble(),
          "segmentType" to it.segmentType.toDouble(),
        )
      },
      "exerciseRoute" to exerciseRoute,
      "plannedExerciseSessionId" to record.plannedExerciseSessionId,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    return mapOf(
      "EXERCISE_DURATION_TOTAL" to mapOf(
        "inSeconds" to (record[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.seconds?.toDouble() ?: 0.0)
      ),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }

  companion object {
    fun parseExerciseRoute(exerciseRoute: ExerciseRoute): List<Map<String, Any?>> {
      return exerciseRoute.route.map {
        buildMap {
          put("time", it.time.toString())
          put("latitude", it.latitude)
          put("longitude", it.longitude)
          it.horizontalAccuracy?.let { length -> put("horizontalAccuracy", lengthToJsMap(length)) }
          it.verticalAccuracy?.let { length -> put("verticalAccuracy", lengthToJsMap(length)) }
          it.altitude?.let { length -> put("altitude", lengthToJsMap(length)) }
        }
      }
    }
  }
}
