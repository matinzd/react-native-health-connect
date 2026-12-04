package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.StepsRecord
import dev.matinzd.healthconnect.utils.InvalidRecordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReactHealthRecordTest {
  // deleteRecordsByUuids and deleteRecordsByTimeRange use this lookup, so an unknown type
  // rejects with INVALID_RECORD_TYPE instead of leaving the promise pending.
  @Test
  fun getRecordByTypeThrowsForUnknownType() {
    assertEquals(StepsRecord::class, ReactHealthRecord.getRecordByType("Steps"))
    assertThrows(InvalidRecordType::class.java) { ReactHealthRecord.getRecordByType("NotARecord") }
  }
}
