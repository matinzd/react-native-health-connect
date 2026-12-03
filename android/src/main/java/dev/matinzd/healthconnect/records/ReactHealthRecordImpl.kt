package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.AggregationNotSupported
import dev.matinzd.healthconnect.utils.convertJsToDataOriginSet
import dev.matinzd.healthconnect.utils.getTimeRangeFilter
import dev.matinzd.healthconnect.utils.getTimeRangeFilterLocal
import dev.matinzd.healthconnect.utils.mapJsDurationToDuration
import dev.matinzd.healthconnect.utils.mapJsPeriodToPeriod
import kotlin.reflect.KClass

/**
 * Adapter between one Health Connect record type and its JS shape.
 *
 * Read-side methods return plain Kotlin maps and lists. [ReactHealthRecord] converts them to
 * native React Native values once, at the bridge boundary. Put Long values as Double, so that
 * large numbers do not lose precision on the bridge.
 *
 * An adapter with empty [aggregateMetrics] does not support aggregation.
 */
abstract class ReactHealthRecordImpl<T : Record>(
  val recordType: String,
  val recordClass: KClass<T>,
  val aggregateMetrics: Set<AggregateMetric<*>> = emptySet(),
) {
  abstract fun parseWriteRecord(records: ReadableArray): List<T>

  abstract fun parseRecord(record: T): Map<String, Any?>

  open fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    throw AggregationNotSupported()
  }

  // The methods below are open only so that LegacyRecordAdapter can delegate them.
  // Make them final when it is removed.

  open fun getAggregateRequest(record: ReadableMap): AggregateRequest {
    requireAggregation()
    return AggregateRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilter("timeRangeFilter"),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  open fun getAggregateGroupByDurationRequest(record: ReadableMap): AggregateGroupByDurationRequest {
    requireAggregation()
    return AggregateGroupByDurationRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilter("timeRangeFilter"),
      timeRangeSlicer = mapJsDurationToDuration(record.getMap("timeRangeSlicer")),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  open fun getAggregateGroupByPeriodRequest(record: ReadableMap): AggregateGroupByPeriodRequest {
    requireAggregation()
    return AggregateGroupByPeriodRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilterLocal("timeRangeFilter"),
      timeRangeSlicer = mapJsPeriodToPeriod(record.getMap("timeRangeSlicer")),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  open fun parseAggregationResultGroupedByDuration(
    record: List<AggregationResultGroupedByDuration>
  ): List<Map<String, Any?>> {
    requireAggregation()
    return record.map {
      mapOf(
        "result" to parseAggregationResult(it.result),
        "startTime" to it.startTime.toString(),
        "endTime" to it.endTime.toString(),
        "zoneOffset" to it.zoneOffset.toString(),
      )
    }
  }

  open fun parseAggregationResultGroupedByPeriod(
    record: List<AggregationResultGroupedByPeriod>
  ): List<Map<String, Any?>> {
    requireAggregation()
    return record.map {
      mapOf(
        "result" to parseAggregationResult(it.result),
        "startTime" to it.startTime.toString(),
        "endTime" to it.endTime.toString(),
      )
    }
  }

  private fun requireAggregation() {
    if (aggregateMetrics.isEmpty()) {
      throw AggregationNotSupported()
    }
  }
}
