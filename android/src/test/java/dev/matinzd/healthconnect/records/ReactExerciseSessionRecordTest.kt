package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.ExerciseLap
import androidx.health.connect.client.records.ExerciseRoute
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Length
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ReactExerciseSessionRecordTest {
  @Test
  fun parseWriteRecordAcceptsRoutePointWithoutAccuracy() {
    val point = JavaOnlyMap.of(
      "time", "2026-01-01T00:00:00Z",
      "latitude", 37.78,
      "longitude", -122.4,
      "altitude", JavaOnlyMap.of("value", 12.5, "unit", "meters"),
    )
    val pointWithoutAltitude = JavaOnlyMap.of(
      "time", "2026-01-01T00:01:00Z",
      "latitude", 37.79,
      "longitude", -122.41,
    )
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T00:10:00Z",
      "exerciseRoute", JavaOnlyMap.of("route", JavaOnlyArray.of(point, pointWithoutAltitude)),
    )

    val parsed = ReactExerciseSessionRecord().parseWriteRecord(JavaOnlyArray.of(record)).single()
    val route = (parsed.exerciseRouteResult as ExerciseRouteResult.Data).exerciseRoute.route

    assertEquals(2, route.size)
    assertEquals(12.5, route[0].altitude!!.inMeters, 0.0)
    assertNull(route[0].horizontalAccuracy)
    assertNull(route[0].verticalAccuracy)
    assertNull(route[1].altitude)
    assertNull(route[1].horizontalAccuracy)
    assertNull(route[1].verticalAccuracy)
  }

  private val start = Instant.parse("2026-01-01T00:00:00Z")
  private val end = Instant.parse("2026-01-01T00:10:00Z")

  private fun lengthMap(meters: Double) = mapOf(
    "inMeters" to meters,
    "inKilometers" to Length.meters(meters).inKilometers,
    "inMiles" to Length.meters(meters).inMiles,
    "inInches" to Length.meters(meters).inInches,
    "inFeet" to Length.meters(meters).inFeet,
  )

  @Test
  fun parseRecordShapeWithRoute() {
    val record = ExerciseSessionRecord(
      startTime = start,
      startZoneOffset = ZoneOffset.UTC,
      endTime = end,
      endZoneOffset = null,
      exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
      title = "Morning run",
      notes = null,
      laps = listOf(ExerciseLap(start, start.plusSeconds(300), Length.meters(1000.0))),
      segments = listOf(
        ExerciseSegment(start, start.plusSeconds(300), ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING, 3)
      ),
      exerciseRoute = ExerciseRoute(
        listOf(
          ExerciseRoute.Location(
            time = start.plusSeconds(60),
            latitude = 37.78,
            longitude = -122.4,
            horizontalAccuracy = Length.meters(5.0),
            altitude = Length.meters(12.5),
          ),
          ExerciseRoute.Location(time = start.plusSeconds(120), latitude = 37.79, longitude = -122.41),
        )
      ),
      metadata = testMetadata,
    )

    assertEquals(
      mapOf(
        "startTime" to "2026-01-01T00:00:00Z",
        "startZoneOffset" to mapOf("id" to "Z", "totalSeconds" to 0),
        "endTime" to "2026-01-01T00:10:00Z",
        "endZoneOffset" to null,
        "notes" to null,
        "title" to "Morning run",
        "exerciseType" to ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        "laps" to listOf(
          mapOf(
            "startTime" to "2026-01-01T00:00:00Z",
            "endTime" to "2026-01-01T00:05:00Z",
            "length" to lengthMap(1000.0),
          )
        ),
        "segments" to listOf(
          mapOf(
            "startTime" to "2026-01-01T00:00:00Z",
            "endTime" to "2026-01-01T00:05:00Z",
            "repetitions" to 3.0,
            "segmentType" to ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING.toDouble(),
          )
        ),
        "exerciseRoute" to mapOf(
          "type" to "DATA",
          "route" to listOf(
            // Accuracy and altitude keys are absent, not null, when the point has none.
            mapOf(
              "time" to "2026-01-01T00:01:00Z",
              "latitude" to 37.78,
              "longitude" to -122.4,
              "horizontalAccuracy" to lengthMap(5.0),
              "altitude" to lengthMap(12.5),
            ),
            mapOf(
              "time" to "2026-01-01T00:02:00Z",
              "latitude" to 37.79,
              "longitude" to -122.41,
            ),
          ),
        ),
        "plannedExerciseSessionId" to null,
        "metadata" to expectedMetadataMap,
      ),
      ReactExerciseSessionRecord().parseRecord(record),
    )
  }

  @Test
  fun parseRecordWithoutRouteReportsNoData() {
    val record = ExerciseSessionRecord(
      startTime = start,
      startZoneOffset = null,
      endTime = end,
      endZoneOffset = null,
      exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT,
      metadata = testMetadata,
    )

    val parsed = ReactExerciseSessionRecord().parseRecord(record)

    assertEquals(mapOf("type" to "NO_DATA", "route" to emptyList<Any>()), parsed["exerciseRoute"])
    assertEquals(emptyList<Any>(), parsed["laps"])
    assertEquals(emptyList<Any>(), parsed["segments"])
  }

  @Test
  fun aggregateRequestsUseExerciseDurationTotal() {
    val adapter = ReactExerciseSessionRecord()
    val metrics = setOf(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
    val filter = TimeRangeFilter.between(start, Instant.parse("2026-01-02T00:00:00Z"))
    val origins = setOf(DataOrigin("com.example.app"))

    assertEquals(AggregateRequest(metrics, filter, origins), adapter.getAggregateRequest(aggregateOptions()))
    assertEquals(
      AggregateGroupByDurationRequest(metrics, filter, Duration.ofHours(1), origins),
      adapter.getAggregateGroupByDurationRequest(aggregateOptions()),
    )
  }

  @Test
  fun parseWriteRecordReadsLapsAndSegmentsFromTheirOwnKeys() {
    // Shapes of ExerciseLap and ExerciseSegment in src/types/base.types.ts.
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T00:10:00Z",
      "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
      "laps", JavaOnlyArray.of(
        JavaOnlyMap.of(
          "startTime", "2026-01-01T00:00:00Z",
          "endTime", "2026-01-01T00:05:00Z",
          "length", JavaOnlyMap.of("value", 1000.0, "unit", "meters"),
        )
      ),
      "segments", JavaOnlyArray.of(
        JavaOnlyMap.of(
          "startTime", "2026-01-01T00:05:00Z",
          "endTime", "2026-01-01T00:10:00Z",
          "segmentType", ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING,
          "repetitions", 3,
        )
      ),
    )

    val parsed = ReactExerciseSessionRecord().parseWriteRecord(JavaOnlyArray.of(record)).single()

    assertEquals(
      listOf(
        ExerciseLap(
          Instant.parse("2026-01-01T00:00:00Z"),
          Instant.parse("2026-01-01T00:05:00Z"),
          Length.meters(1000.0),
        )
      ),
      parsed.laps,
    )
    assertEquals(
      listOf(
        ExerciseSegment(
          Instant.parse("2026-01-01T00:05:00Z"),
          Instant.parse("2026-01-01T00:10:00Z"),
          ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING,
          3,
        )
      ),
      parsed.segments,
    )
  }

  @Test
  fun plannedExerciseSessionIdRoundTrips() {
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T00:10:00Z",
      "exerciseType", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
      "plannedExerciseSessionId", "plan-123",
    )

    val adapter = ReactExerciseSessionRecord()
    val sdkRecord = adapter.parseWriteRecord(JavaOnlyArray.of(record)).single()
    assertEquals("plan-123", sdkRecord.plannedExerciseSessionId)
    assertEquals("plan-123", adapter.parseRecord(sdkRecord)["plannedExerciseSessionId"])
  }
}
