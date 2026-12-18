package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.ActivityIntensityRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Duration
import java.time.Instant

class ReactActivityIntensityRecord : ReactHealthRecordImpl<ActivityIntensityRecord>(
  "ActivityIntensity",
  ActivityIntensityRecord::class,
  setOf(
    ActivityIntensityRecord.DURATION_TOTAL,
    ActivityIntensityRecord.MODERATE_DURATION_TOTAL,
    ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL,
    ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL,
  )
) {
  override fun parseWriteRecord(records: ReadableArray): List<ActivityIntensityRecord> {
    return records.toMapList().map {
      ActivityIntensityRecord(
        startTime = Instant.parse(it.getString("startTime")),
        startZoneOffset = it.getZoneOffset("startZoneOffset"),
        endTime = Instant.parse(it.getString("endTime")),
        endZoneOffset = it.getZoneOffset("endZoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata")),
        activityIntensityType = it.getInt("activityIntensityType"),
      )
    }
  }

  override fun parseRecord(record: ActivityIntensityRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endTime" to record.endTime.toString(),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "activityIntensityType" to record.activityIntensityType,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    fun seconds(duration: Duration?) = mapOf("inSeconds" to (duration?.seconds?.toDouble() ?: 0.0))

    return mapOf(
      "DURATION_TOTAL" to seconds(record[ActivityIntensityRecord.DURATION_TOTAL]),
      "MODERATE_DURATION_TOTAL" to seconds(record[ActivityIntensityRecord.MODERATE_DURATION_TOTAL]),
      "VIGOROUS_DURATION_TOTAL" to seconds(record[ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL]),
      "INTENSITY_MINUTES_TOTAL" to (record[ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL]?.toDouble() ?: 0.0),
      "dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins),
    )
  }
}
