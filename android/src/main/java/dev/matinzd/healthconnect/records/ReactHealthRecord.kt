package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.InsertRecordsResponse
import androidx.health.connect.client.response.ReadRecordResponse
import androidx.health.connect.client.response.ReadRecordsResponse
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap
import dev.matinzd.healthconnect.utils.InvalidRecordType
import dev.matinzd.healthconnect.utils.convertReactRequestOptionsFromJS
import dev.matinzd.healthconnect.utils.recordAdaptersBySdkClass
import dev.matinzd.healthconnect.utils.recordAdaptersByType
import kotlin.reflect.KClass

/**
 * Dispatches to the adapter for a record type, and converts the adapter's plain Kotlin
 * results to native React Native values. This is the only place where read results are
 * converted.
 */
@Suppress("UNCHECKED_CAST")
class ReactHealthRecord {
  companion object {
    private fun adapterFor(recordType: String?): ReactHealthRecordImpl<Record> {
      return (recordAdaptersByType[recordType] ?: throw InvalidRecordType()) as ReactHealthRecordImpl<Record>
    }

    fun getRecordByType(recordType: String): KClass<out Record> {
      return adapterFor(recordType).recordClass
    }

    fun parseWriteRecords(reactRecords: ReadableArray): List<Record> {
      val recordType = reactRecords.getMap(0)?.getString("recordType")
      return adapterFor(recordType).parseWriteRecord(reactRecords)
    }

    fun parseWriteResponse(response: InsertRecordsResponse?): WritableNativeArray {
      val ids = WritableNativeArray()
      response?.recordIdsList?.forEach { ids.pushString(it) }
      return ids
    }

    fun parseReadRequest(recordType: String, reactRequest: ReadableMap): ReadRecordsRequest<*> {
      return convertReactRequestOptionsFromJS(getRecordByType(recordType), reactRequest)
    }

    fun getAggregateRequest(recordType: String, reactRequest: ReadableMap): AggregateRequest {
      return adapterFor(recordType).getAggregateRequest(reactRequest)
    }

    fun getAggregateGroupByPeriodRequest(recordType: String, reactRequest: ReadableMap): AggregateGroupByPeriodRequest {
      return adapterFor(recordType).getAggregateGroupByPeriodRequest(reactRequest)
    }

    fun getAggregateGroupByDurationRequest(recordType: String, reactRequest: ReadableMap): AggregateGroupByDurationRequest {
      return adapterFor(recordType).getAggregateGroupByDurationRequest(reactRequest)
    }

    fun parseAggregationResult(recordType: String, result: AggregationResult): WritableNativeMap {
      return Arguments.makeNativeMap(adapterFor(recordType).parseAggregationResult(result))
    }

    fun parseAggregationResultGroupedByDuration(recordType: String, result: List<AggregationResultGroupedByDuration>): WritableNativeArray {
      return Arguments.makeNativeArray(adapterFor(recordType).parseAggregationResultGroupedByDuration(result))
    }

    fun parseAggregationResultGroupedByPeriod(recordType: String, result: List<AggregationResultGroupedByPeriod>): WritableNativeArray {
      return Arguments.makeNativeArray(adapterFor(recordType).parseAggregationResultGroupedByPeriod(result))
    }

    fun parseRecords(
      recordType: String,
      response: ReadRecordsResponse<out Record>
    ): WritableNativeMap {
      val adapter = adapterFor(recordType)
      return Arguments.makeNativeMap(
        mapOf(
          "pageToken" to response.pageToken,
          "records" to response.records.map { adapter.parseRecord(it) },
        )
      )
    }

    fun parseRecord(
      recordType: String,
      response: ReadRecordResponse<out Record>
    ): WritableNativeMap {
      return Arguments.makeNativeMap(adapterFor(recordType).parseRecord(response.record))
    }

    /**
     * Skips records whose SDK class has no adapter (for example a type added in a newer SDK),
     * so that one such change does not fail the whole call.
     */
    fun parseUpsertionChanges(changes: List<Change>): List<Map<String, Any?>> {
      return changes.filterIsInstance<UpsertionChange>().mapNotNull { change ->
        val adapter = recordAdaptersBySdkClass[change.record::class] as ReactHealthRecordImpl<Record>?
          ?: return@mapNotNull null
        mapOf("record" to adapter.parseRecord(change.record) + ("recordType" to adapter.recordType))
      }
    }
  }
}
