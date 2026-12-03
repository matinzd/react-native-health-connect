package dev.matinzd.healthconnect.utils

import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import dev.matinzd.healthconnect.records.ReactBodyFatRecord
import dev.matinzd.healthconnect.records.ReactExerciseSessionRecord
import dev.matinzd.healthconnect.records.ReactHealthRecord
import dev.matinzd.healthconnect.records.ReactStepsRecord
import dev.matinzd.healthconnect.records.assertAggregationNotSupported
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordAdapterRegistryTest {
  @Test
  fun everyRecordTypeAndSdkClassIsRegisteredOnce() {
    assertEquals(40, recordAdapters.size)
    assertEquals(40, recordAdaptersByType.size)
    assertEquals(40, recordAdaptersBySdkClass.size)
  }

  @Test
  fun migratedAdaptersResolveByTypeAndSdkClass() {
    val cases = listOf(
      Triple("Steps", StepsRecord::class, ReactStepsRecord::class),
      Triple("BodyFat", BodyFatRecord::class, ReactBodyFatRecord::class),
      Triple("ExerciseSession", ExerciseSessionRecord::class, ReactExerciseSessionRecord::class),
    )

    for ((type, sdkClass, adapterClass) in cases) {
      val byType = recordAdaptersByType[type]!!
      assertTrue(adapterClass.isInstance(byType))
      assertEquals(sdkClass, byType.recordClass)
      assertSame(byType, recordAdaptersBySdkClass[sdkClass])
      assertEquals(sdkClass, ReactHealthRecord.getRecordByType(type))
    }
  }

  @Test
  fun nonAggregableAdaptersThrowAggregationNotSupported() {
    val nonAggregable = setOf(
      "BasalBodyTemperature", "BloodGlucose", "BodyFat", "BodyTemperature", "BodyWaterMass", "BoneMass",
      "CervicalMucus", "HeartRateVariabilityRmssd", "IntermenstrualBleeding", "LeanBodyMass",
      "MenstruationFlow", "MenstruationPeriod", "MindfulnessSession", "OvulationTest", "OxygenSaturation",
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
