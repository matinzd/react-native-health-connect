@file:OptIn(androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi::class)

package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.MindfulnessSessionRecord
import com.facebook.react.bridge.ReadableArray
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactMindfulnessSessionRecord : ReactHealthRecordImpl<MindfulnessSessionRecord>(
  "MindfulnessSession", MindfulnessSessionRecord::class
) {
  override fun parseWriteRecord(records: ReadableArray): List<MindfulnessSessionRecord> {
    return records.toMapList().map {
      MindfulnessSessionRecord(
        startTime = Instant.parse(it.getString("startTime")),
        endTime = Instant.parse(it.getString("endTime")),
        startZoneOffset = it.getZoneOffset("startZoneOffset"),
        endZoneOffset = it.getZoneOffset("endZoneOffset"),
        mindfulnessSessionType = it.getSafeInt(
          "mindfulnessSessionType", MindfulnessSessionRecord.MINDFULNESS_SESSION_TYPE_UNKNOWN
        ),
        title = it.getString("title"),
        notes = it.getString("notes"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: MindfulnessSessionRecord): Map<String, Any?> {
    return mapOf(
      "startTime" to record.startTime.toString(),
      "startZoneOffset" to zoneOffsetToJsMap(record.startZoneOffset),
      "endTime" to record.endTime.toString(),
      "endZoneOffset" to zoneOffsetToJsMap(record.endZoneOffset),
      "mindfulnessSessionType" to record.mindfulnessSessionType,
      "title" to record.title,
      "notes" to record.notes,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }
}
