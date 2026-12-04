package dev.matinzd.healthconnect.records

import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test

class ReactSleepSessionRecordTest {
  private fun writeNotes(vararg notes: String): String? {
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T08:00:00Z",
      *notes,
    )
    return ReactSleepSessionRecord().parseWriteRecord(JavaOnlyArray.of(record)).single().notes
  }

  @Test
  fun parseWriteRecordReadsNotes() {
    // SleepSessionRecord in src/types/records.types.ts has `notes`, the same key the read side returns.
    assertEquals("Slept well", writeNotes("notes", "Slept well"))
    assertEquals("Slept well", writeNotes("notes", "Slept well", "description", "Legacy"))
    assertEquals(null, writeNotes())
  }

  @Test
  fun parseWriteRecordAcceptsLegacyDescription() {
    assertEquals("Slept well", writeNotes("description", "Slept well"))
  }
}
