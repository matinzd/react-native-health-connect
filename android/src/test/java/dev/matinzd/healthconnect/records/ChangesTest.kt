package dev.matinzd.healthconnect.records

import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ChangesTest {
  // An SDK record type that has no adapter, such as one added in a newer SDK.
  private class UnsupportedRecord(override val metadata: Metadata) : Record

  @Test
  fun upsertedRecordsSkipRecordsWithoutAnAdapter() {
    val steps = StepsRecord(
      startTime = Instant.parse("2026-01-01T08:00:00Z"),
      startZoneOffset = null,
      endTime = Instant.parse("2026-01-01T09:00:00Z"),
      endZoneOffset = null,
      count = 100,
      metadata = Metadata.manualEntry(),
    )

    assertEquals(
      listOf(steps),
      ReactHealthRecord.upsertedRecords(
        listOf(
          UpsertionChange(UnsupportedRecord(Metadata.manualEntry())),
          UpsertionChange(steps),
          DeletionChange("deleted-id"),
        )
      ),
    )
  }
}
