package dev.matinzd.healthconnect.utils

import dev.matinzd.healthconnect.records.ReactHealthRecord
import dev.matinzd.healthconnect.records.assertAggregationNotSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class RecordAdapterRegistryTest {
  @Test
  fun everyRecordTypeAndSdkClassIsRegisteredOnce() {
    assertEquals(41, recordAdapters.size)
    assertEquals(41, recordAdaptersByType.size)
    assertEquals(41, recordAdaptersBySdkClass.size)
  }

  @Test
  fun everyJsRecordTypeHasAnAdapter() {
    // The `recordType` literals of the HealthConnectRecord union, from which the JS RecordType
    // union derives. Gradle runs unit tests from the android/ module directory.
    val tsTypes = Regex("""recordType: '(\w+)';""")
      .findAll(File("../src/types/records.types.ts").readText())
      .map { it.groupValues[1] }
      .toSet()

    assertEquals(41, tsTypes.size)
    assertEquals(tsTypes, recordAdaptersByType.keys)
  }

  @Test
  fun everyAdapterResolvesByTypeAndSdkClass() {
    for (adapter in recordAdapters) {
      val type = adapter.recordType
      assertEquals("React${type}Record", adapter::class.simpleName)
      assertEquals("${type}Record", adapter.recordClass.simpleName)
      assertSame(adapter, recordAdaptersByType[type])
      assertSame(adapter, recordAdaptersBySdkClass[adapter.recordClass])
      assertEquals(adapter.recordClass, ReactHealthRecord.getRecordByType(type))
    }
  }

  @Test
  fun nonAggregableAdaptersThrowAggregationNotSupported() {
    val nonAggregable = setOf(
      "BasalBodyTemperature", "BloodGlucose", "BodyFat", "BodyTemperature", "BodyWaterMass", "BoneMass",
      "CervicalMucus", "HeartRateVariabilityRmssd", "IntermenstrualBleeding", "LeanBodyMass",
      "MenstruationFlow", "MenstruationPeriod", "MindfulnessSession", "OvulationTest", "OxygenSaturation",
      "PlannedExerciseSession",
      "RespiratoryRate", "SexualActivity", "SkinTemperature", "Vo2Max",
    )

    assertEquals(nonAggregable, recordAdapters.filter { it.aggregateMetrics.isEmpty() }.map { it.recordType }.toSet())
    nonAggregable.forEach { assertAggregationNotSupported(recordAdaptersByType.getValue(it)) }
  }

  @Test
  fun unknownRecordType() {
    assertNull(recordAdaptersByType["NotARecord"])
    assertThrows(InvalidRecordType::class.java) { ReactHealthRecord.getRecordByType("NotARecord") }
  }
}
