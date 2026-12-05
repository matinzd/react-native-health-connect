package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.MealType.MEAL_TYPE_UNKNOWN
import androidx.health.connect.client.units.BloodGlucose
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.utils.*
import java.time.Instant

class ReactBloodGlucoseRecord : ReactHealthRecordImpl<BloodGlucoseRecord>("BloodGlucose", BloodGlucoseRecord::class) {
  override fun parseWriteRecord(records: ReadableArray): List<BloodGlucoseRecord> {
    return records.toMapList().map {
      BloodGlucoseRecord(
        time = Instant.parse(it.getString("time")),
        level = getBloodGlucoseFromJsMap(it.getMap("level")),
        specimenSource = it.getSafeInt(
          "specimenSource", BloodGlucoseRecord.SPECIMEN_SOURCE_UNKNOWN
        ),
        mealType = it.getSafeInt("mealType", MEAL_TYPE_UNKNOWN),
        relationToMeal = it.getSafeInt(
          "relationToMeal", BloodGlucoseRecord.RELATION_TO_MEAL_UNKNOWN
        ),
        zoneOffset = it.getZoneOffset("zoneOffset"),
        metadata = convertMetadataFromJSMap(it.getMap("metadata"))
      )
    }
  }

  override fun parseRecord(record: BloodGlucoseRecord): Map<String, Any?> {
    return mapOf(
      "time" to record.time.toString(),
      "zoneOffset" to zoneOffsetToJsMap(record.zoneOffset),
      "level" to bloodGlucoseToJsMap(record.level),
      "specimenSource" to record.specimenSource,
      "mealType" to record.mealType,
      "relationToMeal" to record.relationToMeal,
      "metadata" to convertMetadataToJSMap(record.metadata),
    )
  }

  private fun bloodGlucoseToJsMap(bloodGlucose: BloodGlucose): Map<String, Any?> {
    return mapOf(
      "inMillimolesPerLiter" to bloodGlucose.inMillimolesPerLiter,
      "inMilligramsPerDeciliter" to bloodGlucose.inMilligramsPerDeciliter,
    )
  }

  private fun getBloodGlucoseFromJsMap(bloodGlucoseMap: ReadableMap?): BloodGlucose {
    if (bloodGlucoseMap == null) {
      throw InvalidBloodGlucoseLevel()
    }

    val value = bloodGlucoseMap.getDouble("value")
    return when (bloodGlucoseMap.getString("unit")) {
      "milligramsPerDeciliter" -> BloodGlucose.milligramsPerDeciliter(value)
      "millimolesPerLiter" -> BloodGlucose.millimolesPerLiter(value)
      else -> BloodGlucose.milligramsPerDeciliter(value)
    }
  }
}
