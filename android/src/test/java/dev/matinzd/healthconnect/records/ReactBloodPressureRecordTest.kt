package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import org.junit.Assert.assertEquals
import org.junit.Test

class ReactBloodPressureRecordTest {
  @Test
  fun aggregateReturnsEveryRequestedMetric() {
    // A different value per metric, so a key that reads the wrong metric fails.
    val values = mapOf(
      BloodPressureRecord.SYSTOLIC_AVG to 120.0,
      BloodPressureRecord.SYSTOLIC_MIN to 110.0,
      BloodPressureRecord.SYSTOLIC_MAX to 130.0,
      BloodPressureRecord.DIASTOLIC_AVG to 80.0,
      BloodPressureRecord.DIASTOLIC_MIN to 70.0,
      BloodPressureRecord.DIASTOLIC_MAX to 90.0,
    )
    val result = AggregationResult(
      emptyMap(),
      values.mapKeys { it.key.metricKey },
      setOf(DataOrigin("com.example.app")),
    )

    assertEquals(
      mapOf(
        "SYSTOLIC_AVG" to 120.0,
        "SYSTOLIC_MIN" to 110.0,
        "SYSTOLIC_MAX" to 130.0,
        "DIASTOLIC_AVG" to 80.0,
        "DIASTOLIC_MIN" to 70.0,
        "DIASTOLIC_MAX" to 90.0,
      ),
      ReactBloodPressureRecord().aggregateValuesInMillimetersOfMercury(result),
    )
  }
}
