@file:OptIn(androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi::class)

package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionRecordsTest {
  @Test
  fun mindfulnessSession() {
    val adapter = ReactMindfulnessSessionRecord()
    val type = MindfulnessSessionRecord.MINDFULNESS_SESSION_TYPE_MEDITATION

    assertEquals(
      MindfulnessSessionRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        metadata = defaultWriteMetadata,
        mindfulnessSessionType = type,
        title = "Calm",
        notes = null,
      ),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "mindfulnessSessionType", type,
        "title", "Calm",
      ),
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endTime" to testEndTime.toString(),
        "endZoneOffset" to null,
        "mindfulnessSessionType" to type,
        "title" to "Calm",
        "notes" to null,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        MindfulnessSessionRecord(
          startTime = testTime,
          startZoneOffset = testZoneOffset,
          endTime = testEndTime,
          endZoneOffset = null,
          metadata = testMetadata,
          mindfulnessSessionType = type,
          title = "Calm",
          notes = null,
        )
      ),
    )
  }

  @Test
  fun sleepSession() {
    val adapter = ReactSleepSessionRecord()
    val stage = SleepSessionRecord.Stage(testTime, testTime.plusSeconds(1800), SleepSessionRecord.STAGE_TYPE_DEEP)

    // "description" is the legacy write key, still accepted when "notes" is absent.
    assertEquals(
      SleepSessionRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        metadata = defaultWriteMetadata,
        title = "Night",
        notes = "Slept well",
        stages = listOf(stage),
      ),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "title", "Night",
        "description", "Slept well",
        "stages", JavaOnlyArray.of(
          JavaOnlyMap.of(
            "startTime", testTime.toString(),
            "endTime", testTime.plusSeconds(1800).toString(),
            "stage", SleepSessionRecord.STAGE_TYPE_DEEP,
          )
        ),
      ),
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "endTime" to testEndTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endZoneOffset" to null,
        "title" to "Night",
        "notes" to null,
        "stages" to listOf(
          mapOf(
            "startTime" to testTime.toString(),
            "endTime" to testTime.plusSeconds(1800).toString(),
            "stage" to SleepSessionRecord.STAGE_TYPE_DEEP.toDouble(),
          )
        ),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(
        SleepSessionRecord(
          startTime = testTime,
          startZoneOffset = testZoneOffset,
          endTime = testEndTime,
          endZoneOffset = null,
          metadata = testMetadata,
          title = "Night",
          stages = listOf(stage),
        )
      ),
    )
    assertAggregateRequests(adapter, setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL))
    assertEquals(
      mapOf("SLEEP_DURATION_TOTAL" to 0.0, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }

  @Test
  fun sleepSessionWriteReadsNotes() {
    val adapter = ReactSleepSessionRecord()
    fun write(vararg notes: String) = adapter.writeOne(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      *notes,
    ).notes

    // SleepSessionRecord in records.types.ts has `notes`, the same key the read side returns.
    assertEquals("Slept well", write("notes", "Slept well"))
    assertEquals("Slept well", write("notes", "Slept well", "description", "Legacy"))
    assertEquals(null, write())
  }
}
