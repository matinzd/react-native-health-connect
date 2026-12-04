package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.StepsCadenceRecord
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ReactStepsCadenceRecordTest {
  private val sampleTime = Instant.parse("2026-01-01T00:01:00Z")

  private fun writeSamples(sample: JavaOnlyMap): List<StepsCadenceRecord.Sample> {
    val record = JavaOnlyMap.of(
      "startTime", "2026-01-01T00:00:00Z",
      "endTime", "2026-01-01T00:10:00Z",
      "samples", JavaOnlyArray.of(sample),
    )
    return ReactStepsCadenceRecord().parseWriteRecord(JavaOnlyArray.of(record)).single().samples
  }

  @Test
  fun parseWriteRecordReadsRate() {
    // StepsCadenceSample in src/types/base.types.ts is { time, rate }.
    assertEquals(
      listOf(StepsCadenceRecord.Sample(sampleTime, 160.0)),
      writeSamples(JavaOnlyMap.of("time", sampleTime.toString(), "rate", 160.0)),
    )
  }

  @Test
  fun parseWriteRecordAcceptsLegacyCount() {
    // Apps that worked around the old bug send "count".
    assertEquals(
      listOf(StepsCadenceRecord.Sample(sampleTime, 160.0)),
      writeSamples(JavaOnlyMap.of("time", sampleTime.toString(), "count", 160.0)),
    )
  }
}
