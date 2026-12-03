package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.units.Pressure
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBloodPressureRecord : LegacyReactHealthRecordImpl<BloodPressureRecord> {
  private val aggregateMetrics = setOf(
    BloodPressureRecord.SYSTOLIC_AVG,
    BloodPressureRecord.SYSTOLIC_MIN,
    BloodPressureRecord.SYSTOLIC_MAX,
    BloodPressureRecord.DIASTOLIC_AVG,
    BloodPressureRecord.DIASTOLIC_MIN,
    BloodPressureRecord.DIASTOLIC_MAX
  )

  override fun parseWriteRecord(records: ReadableArray): List<BloodPressureRecord> {
    return records.toMapList().map {
      BloodPressureRecord(
        time = Instant.parse(it.getString("time")),
        systolic = getBloodPressureFromJsMap(it.getMap("systolic")),
        diastolic = getBloodPressureFromJsMap(it.getMap("diastolic")),
        bodyPosition = it.getSafeInt("bodyPosition", BloodPressureRecord.BODY_POSITION_UNKNOWN),
        measurementLocation = it.getSafeInt(
          "measurementLocation", BloodPressureRecord.MEASUREMENT_LOCATION_UNKNOWN
        ),
        zoneOffset = null,
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BloodPressureRecord): WritableNativeMap {
    return WritableNativeMap().apply {
      putString("time", record.time.toString())
      putMap("zoneOffset", zoneOffsetToJsMap(record.zoneOffset))
      putInt("measurementLocation", record.measurementLocation)
      putInt("bodyPosition", record.bodyPosition)
      putMap("systolic", bloodPressureToJsMap(record.systolic))
      putMap("diastolic", bloodPressureToJsMap(record.diastolic))
      putMap("metadata", convertMetadataToJSMap(record.metadata))
    }
  }

  override fun getAggregateRequest(record: ReadableMap): AggregateRequest {
    return AggregateRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilter("timeRangeFilter"),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  override fun getAggregateGroupByDurationRequest(record: ReadableMap): AggregateGroupByDurationRequest {
    return AggregateGroupByDurationRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilter("timeRangeFilter"),
      timeRangeSlicer = mapJsDurationToDuration(record.getMap("timeRangeSlicer")),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  override fun getAggregateGroupByPeriodRequest(record: ReadableMap): AggregateGroupByPeriodRequest {
    return AggregateGroupByPeriodRequest(
      metrics = aggregateMetrics,
      timeRangeFilter = record.getTimeRangeFilterLocal("timeRangeFilter"),
      timeRangeSlicer = mapJsPeriodToPeriod(record.getMap("timeRangeSlicer")),
      dataOriginFilter = convertJsToDataOriginSet(record.getArray("dataOriginFilter"))
    )
  }

  override fun parseAggregationResult(record: AggregationResult): WritableNativeMap {
    return WritableNativeMap().apply {
      aggregateValuesInMillimetersOfMercury(record).forEach { (key, value) ->
        putMap(key, getPressureMap(value))
      }
      putArray("dataOrigins", convertDataOriginsToJsArray(record.dataOrigins))
    }
  }

  // Plain values, so that the JS keys can be tested on the JVM.
  internal fun aggregateValuesInMillimetersOfMercury(record: AggregationResult): Map<String, Double> {
    return mapOf(
      "SYSTOLIC_AVG" to BloodPressureRecord.SYSTOLIC_AVG,
      "SYSTOLIC_MIN" to BloodPressureRecord.SYSTOLIC_MIN,
      "SYSTOLIC_MAX" to BloodPressureRecord.SYSTOLIC_MAX,
      "DIASTOLIC_AVG" to BloodPressureRecord.DIASTOLIC_AVG,
      "DIASTOLIC_MIN" to BloodPressureRecord.DIASTOLIC_MIN,
      "DIASTOLIC_MAX" to BloodPressureRecord.DIASTOLIC_MAX,
    ).mapValues { (_, metric) -> record[metric]?.inMillimetersOfMercury ?: 0.0 }
  }

  override fun parseAggregationResultGroupedByDuration(record: List<AggregationResultGroupedByDuration>): WritableNativeArray {
    return WritableNativeArray().apply {
      record.forEach {
        val map = WritableNativeMap().apply {
          putMap("result", parseAggregationResult(it.result))
          putString("startTime", it.startTime.toString())
          putString("endTime", it.endTime.toString())
          putString("zoneOffset", it.zoneOffset.toString())
        }
        pushMap(map)
      }
    }
  }

  override fun parseAggregationResultGroupedByPeriod(record: List<AggregationResultGroupedByPeriod>): WritableNativeArray {
    return WritableNativeArray().apply {
      record.forEach {
        val map = WritableNativeMap().apply {
          putMap("result", parseAggregationResult(it.result))
          putString("startTime", it.startTime.toString())
          putString("endTime", it.endTime.toString())
        }
        pushMap(map)
      }
    }
  }

  private fun bloodPressureToJsMap(pressure: Pressure): WritableNativeMap {
    return WritableNativeMap().apply {
      putDouble("inMillimetersOfMercury", pressure.inMillimetersOfMercury)
    }
  }

  private fun getBloodPressureFromJsMap(bloodPressureMap: ReadableMap?): Pressure {
    if (bloodPressureMap == null) {
      throw InvalidBloodPressure()
    }

    val value = bloodPressureMap.getDouble("value")
    return Pressure.millimetersOfMercury(value)
  }

  private fun getPressureMap(inMillimetersOfMercury: Double): WritableNativeMap {
    return WritableNativeMap().apply {
      putDouble("inMillimetersOfMercury", inMillimetersOfMercury)
    }
  }
}
