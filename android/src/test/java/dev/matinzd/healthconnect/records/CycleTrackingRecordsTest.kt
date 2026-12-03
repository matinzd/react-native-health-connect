package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.CervicalMucusRecord
import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.SexualActivityRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class CycleTrackingRecordsTest {
  @Test
  fun cervicalMucus() {
    val adapter = ReactCervicalMucusRecord()
    val appearance = CervicalMucusRecord.APPEARANCE_EGG_WHITE
    val sensation = CervicalMucusRecord.SENSATION_LIGHT

    assertEquals(
      CervicalMucusRecord(testTime, null, defaultWriteMetadata, appearance, sensation),
      adapter.writeOne("time", testTime.toString(), "appearance", appearance, "sensation", sensation),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "appearance" to appearance,
        "sensation" to sensation,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(CervicalMucusRecord(testTime, testZoneOffset, testMetadata, appearance, sensation)),
    )
  }

  @Test
  fun intermenstrualBleeding() {
    val adapter = ReactIntermenstrualBleedingRecord()

    assertEquals(
      IntermenstrualBleedingRecord(testTime, null, defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString()),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(IntermenstrualBleedingRecord(testTime, testZoneOffset, testMetadata)),
    )
  }

  @Test
  fun menstruationFlow() {
    val adapter = ReactMenstruationFlowRecord()
    val flow = MenstruationFlowRecord.FLOW_MEDIUM

    assertEquals(
      MenstruationFlowRecord(testTime, null, defaultWriteMetadata, flow),
      adapter.writeOne("time", testTime.toString(), "flow", flow),
    )
    assertEquals(
      MenstruationFlowRecord.FLOW_UNKNOWN,
      adapter.writeOne("time", testTime.toString()).flow,
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "flow" to flow,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(MenstruationFlowRecord(testTime, testZoneOffset, testMetadata, flow)),
    )
  }

  @Test
  fun menstruationPeriod() {
    val adapter = ReactMenstruationPeriodRecord()

    assertEquals(
      MenstruationPeriodRecord(testTime, null, testEndTime, null, defaultWriteMetadata),
      adapter.writeOne("startTime", testTime.toString(), "endTime", testEndTime.toString()),
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "endTime" to testEndTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endZoneOffset" to null,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(MenstruationPeriodRecord(testTime, testZoneOffset, testEndTime, null, testMetadata)),
    )
  }

  @Test
  fun ovulationTest() {
    val adapter = ReactOvulationTestRecord()
    val result = OvulationTestRecord.RESULT_POSITIVE

    assertEquals(
      OvulationTestRecord(testTime, null, result, defaultWriteMetadata),
      adapter.writeOne("time", testTime.toString(), "result", result),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "result" to result,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(OvulationTestRecord(testTime, testZoneOffset, result, testMetadata)),
    )
  }

  @Test
  fun sexualActivity() {
    val adapter = ReactSexualActivityRecord()
    val protection = SexualActivityRecord.PROTECTION_USED_PROTECTED

    assertEquals(
      SexualActivityRecord(testTime, null, defaultWriteMetadata, protection),
      adapter.writeOne("time", testTime.toString(), "protectionUsed", protection),
    )
    assertEquals(
      mapOf(
        "time" to testTime.toString(),
        "zoneOffset" to testZoneOffsetMap,
        "protectionUsed" to protection,
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(SexualActivityRecord(testTime, testZoneOffset, testMetadata, protection)),
    )
  }
}
