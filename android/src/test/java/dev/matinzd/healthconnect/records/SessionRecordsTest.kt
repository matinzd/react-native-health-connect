@file:OptIn(androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi::class)

package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.MindfulnessSessionRecord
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
}
