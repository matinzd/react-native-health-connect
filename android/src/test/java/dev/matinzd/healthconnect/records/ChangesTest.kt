package dev.matinzd.healthconnect.records

import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangesTest {
  // An SDK record type that has no adapter, such as one added in a newer SDK.
  private class UnsupportedRecord(override val metadata: Metadata) : Record

  @Test
  fun upsertionChangesSkipRecordsWithoutAnAdapter() {
    val steps = StepsRecord(
      startTime = testTime,
      startZoneOffset = testZoneOffset,
      endTime = testEndTime,
      endZoneOffset = testZoneOffset,
      count = 100,
      metadata = testMetadata,
    )

    assertEquals(
      listOf(mapOf("record" to ReactStepsRecord().parseRecord(steps) + ("recordType" to "Steps"))),
      ReactHealthRecord.parseUpsertionChanges(
        listOf(
          UpsertionChange(UnsupportedRecord(testMetadata)),
          UpsertionChange(steps),
          DeletionChange("deleted-id"),
        )
      ),
    )
  }
}
