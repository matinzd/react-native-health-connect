package dev.matinzd.healthconnect.records

// TEMPORARY (record adapter refactor, stage 1). Adapters not yet migrated to the
// ReactHealthRecordImpl base class implement this old interface and are wrapped by
// LegacyRecordAdapter in the registry. Delete this whole file once every adapter
// extends ReactHealthRecordImpl directly.

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap
import kotlin.reflect.KClass

interface LegacyReactHealthRecordImpl<T : Record> {
  fun parseWriteRecord(records: ReadableArray): List<T>
  fun parseRecord(record: T): WritableNativeMap
  fun getAggregateRequest(record: ReadableMap): AggregateRequest
  fun getAggregateGroupByDurationRequest(record: ReadableMap): AggregateGroupByDurationRequest
  fun getAggregateGroupByPeriodRequest(record: ReadableMap): AggregateGroupByPeriodRequest
  fun parseAggregationResult(record: AggregationResult): WritableNativeMap
  fun parseAggregationResultGroupedByDuration(record: List<AggregationResultGroupedByDuration>): WritableNativeArray
  fun parseAggregationResultGroupedByPeriod(record: List<AggregationResultGroupedByPeriod>): WritableNativeArray
}

@Suppress("UNCHECKED_CAST")
class LegacyRecordAdapter<T : Record>(
  recordType: String,
  recordClass: KClass<T>,
  private val legacy: LegacyReactHealthRecordImpl<T>,
) : ReactHealthRecordImpl<T>(recordType, recordClass) {
  override fun parseWriteRecord(records: ReadableArray): List<T> = legacy.parseWriteRecord(records)

  override fun parseRecord(record: T): Map<String, Any?> = legacy.parseRecord(record).toHashMap()

  override fun getAggregateRequest(record: ReadableMap): AggregateRequest =
    legacy.getAggregateRequest(record)

  override fun getAggregateGroupByDurationRequest(record: ReadableMap): AggregateGroupByDurationRequest =
    legacy.getAggregateGroupByDurationRequest(record)

  override fun getAggregateGroupByPeriodRequest(record: ReadableMap): AggregateGroupByPeriodRequest =
    legacy.getAggregateGroupByPeriodRequest(record)

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> =
    legacy.parseAggregationResult(record).toHashMap()

  override fun parseAggregationResultGroupedByDuration(
    record: List<AggregationResultGroupedByDuration>
  ): List<Map<String, Any?>> =
    legacy.parseAggregationResultGroupedByDuration(record).toArrayList() as List<Map<String, Any?>>

  override fun parseAggregationResultGroupedByPeriod(
    record: List<AggregationResultGroupedByPeriod>
  ): List<Map<String, Any?>> =
    legacy.parseAggregationResultGroupedByPeriod(record).toArrayList() as List<Map<String, Any?>>
}

// Let legacy adapters keep calling putMap/putArray with the shared converters,
// which now return plain Kotlin maps and lists.
fun WritableNativeMap.putMap(key: String, value: Map<String, Any?>?) =
  putMap(key, value?.let { Arguments.makeNativeMap(it) })

fun WritableNativeMap.putArray(key: String, value: List<*>?) =
  putArray(key, value?.let { Arguments.makeNativeArray(it) })
