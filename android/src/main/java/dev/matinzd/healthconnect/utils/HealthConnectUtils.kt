@file:OptIn(androidx.health.connect.client.feature.ExperimentalMindfulnessSessionApi::class)

package dev.matinzd.healthconnect.utils

import androidx.health.connect.client.records.*
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.*
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import dev.matinzd.healthconnect.records.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.Duration
import java.time.Period
import kotlin.reflect.KClass

fun <T : Record> convertReactRequestOptionsFromJS(
  recordType: KClass<T>, options: ReadableMap
): ReadRecordsRequest<T> {
  // Move to refined version
  // inline fun <reified T : Record> ReadRecordsRequest()
  // link: https://android-review.googlesource.com/#/q/If58a5c2c9acea1c22b322537daa4fa513065e393
  return ReadRecordsRequest(
    recordType,
    timeRangeFilter = options.getTimeRangeFilter("timeRangeFilter"),
    dataOriginFilter = convertJsToDataOriginSet(options.getArray("dataOriginFilter")),
    ascendingOrder = options.getSafeBoolean("ascendingOrder", true),
    pageSize = options.getSafeInt("pageSize", 1000),
    pageToken = if (options.hasKey("pageToken")) options.getString("pageToken") else null,
  )
}

fun convertDataOriginsToJsArray(dataOrigin: Set<DataOrigin>): List<String> {
  return dataOrigin.map { it.packageName }
}

fun convertJsToDataOriginSet(readableArray: ReadableArray?): Set<DataOrigin> {
  if (readableArray == null) {
    return emptySet()
  }

  return readableArray.toArrayList().mapNotNull { DataOrigin(it.toString()) }.toSet()
}

fun convertJsToRecordTypeSet(readableArray: ReadableArray?): Set<KClass<out Record>> {
  if (readableArray == null) {
    return emptySet()
  }

  return readableArray.toArrayList().mapNotNull { recordAdaptersByType[it.toString()]?.recordClass }.toSet()
}

fun ReadableArray.toMapList(): List<ReadableMap> {
  val list = mutableListOf<ReadableMap>()
  for (i in 0 until size()) {
    val item = getMap(i)
    if (null != item) {
      list.add(item)
    }
  }
  return list
}

fun ReadableMap.getSafeInt(key: String, default: Int): Int {
  return if (this.hasKey(key)) this.getInt(key) else default
}

fun ReadableMap.getSafeBoolean(key: String, default: Boolean): Boolean {
  return if (this.hasKey(key)) this.getBoolean(key) else default
}

fun ReadableMap.getSafeString(key: String, default: String): String {
  return if (this.hasKey(key)) this.getString(key) ?: default else default
}

fun ReadableMap.getSafeDouble(key: String, default: Double): Double {
  return if (this.hasKey(key)) this.getDouble(key) else default
}

fun ReadableMap.getTimeRangeFilter(key: String? = null): TimeRangeFilter {
  val timeRangeFilter = if (key != null) this.getMap(key)
    ?: throw InvalidTimeRangeFilter("Time range filter should be provided") else this

  val operator = timeRangeFilter.getString("operator")

  val startTime =
    if (timeRangeFilter.hasKey("startTime")) Instant.parse(timeRangeFilter.getString("startTime")) else null

  val endTime =
    if (timeRangeFilter.hasKey("endTime")) Instant.parse(timeRangeFilter.getString("endTime")) else null

  when (operator) {
    "between" -> {
      if (startTime == null || endTime == null) {
        throw InvalidTimeRangeFilter("Start time and end time should be provided")
      }

      return TimeRangeFilter.between(startTime, endTime)
    }
    "after" -> {
      if (startTime == null) {
        throw InvalidTimeRangeFilter("Start time should be provided")
      }

      return TimeRangeFilter.after(startTime)
    }
    "before" -> {
      if (endTime == null) {
        throw InvalidTimeRangeFilter("End time should be provided")
      }

      return TimeRangeFilter.before(endTime)
    }
    else -> {
      if (startTime == null || endTime == null) {
        throw InvalidTimeRangeFilter("Start time and end time should be provided")
      }

      return TimeRangeFilter.between(startTime, endTime)
    }
  }
}

/**
 * Builds a [LocalDateTime] filter in the device time zone. Use it only for
 * AggregateGroupByPeriodRequest, which requires it. Duration requests must use
 * [getTimeRangeFilter]: with a local filter, Android 14+ returns bucket times
 * shifted by the UTC offset.
 */
fun ReadableMap.getTimeRangeFilterLocal(key: String? = null): TimeRangeFilter {
  val timeRangeFilter = if (key != null) this.getMap(key)
    ?: throw InvalidTimeRangeFilter("Time range filter should be provided") else this

  val operator = timeRangeFilter.getString("operator")
  val zone = ZoneId.systemDefault()

  val startTime: LocalDateTime? =
    if (timeRangeFilter.hasKey("startTime")) Instant.parse(timeRangeFilter.getString("startTime")).atZone(zone).toLocalDateTime() else null

  val endTime: LocalDateTime? =
    if (timeRangeFilter.hasKey("endTime")) Instant.parse(timeRangeFilter.getString("endTime")).atZone(zone).toLocalDateTime() else null

  when (operator) {
    "between" -> {
      if (startTime == null || endTime == null) {
        throw InvalidTimeRangeFilter("Start time and end time should be provided")
      }

      return TimeRangeFilter.between(startTime, endTime)
    }
    "after" -> {
      if (startTime == null) {
        throw InvalidTimeRangeFilter("Start time should be provided")
      }

      return TimeRangeFilter.after(startTime)
    }
    "before" -> {
      if (endTime == null) {
        throw InvalidTimeRangeFilter("End time should be provided")
      }

      return TimeRangeFilter.before(endTime)
    }
    else -> {
      if (startTime == null || endTime == null) {
        throw InvalidTimeRangeFilter("Start time and end time should be provided")
      }

      return TimeRangeFilter.between(startTime, endTime)
    }
  }
}

fun convertMetadataFromJSMap(meta: ReadableMap?): Metadata {
  if (meta == null) {
    return Metadata.unknownRecordingMethod()
  }

  val clientRecordId = meta.getString("clientRecordId")
  val clientRecordVersion = meta.getSafeDouble("clientRecordVersion", 0.0).toLong()
  val device = meta.getMap("device")?.let {
    Device(
      type = it.getSafeInt("type", Device.TYPE_UNKNOWN),
      manufacturer = it.getString("manufacturer"),
      model = it.getString("model"),
    )
  } ?: Device(type = Device.TYPE_UNKNOWN)

  // beta02 made the Metadata constructor internal; build via the recording-method
  // factories. id / dataOrigin / lastModifiedTime are assigned by Health Connect on write.
  return when (meta.getSafeInt("recordingMethod", Metadata.RECORDING_METHOD_UNKNOWN)) {
    Metadata.RECORDING_METHOD_ACTIVELY_RECORDED ->
      if (clientRecordId != null) Metadata.activelyRecorded(device, clientRecordId, clientRecordVersion)
      else Metadata.activelyRecorded(device)

    Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED ->
      if (clientRecordId != null) Metadata.autoRecorded(device, clientRecordId, clientRecordVersion)
      else Metadata.autoRecorded(device)

    Metadata.RECORDING_METHOD_MANUAL_ENTRY ->
      if (clientRecordId != null) Metadata.manualEntry(clientRecordId, clientRecordVersion, device)
      else Metadata.manualEntry(device)

    else ->
      if (clientRecordId != null) Metadata.unknownRecordingMethod(clientRecordId, clientRecordVersion, device)
      else Metadata.unknownRecordingMethod(device)
  }
}

fun convertMetadataToJSMap(meta: Metadata): Map<String, Any?> {
  return mapOf(
    "id" to meta.id,
    "clientRecordId" to meta.clientRecordId,
    "clientRecordVersion" to meta.clientRecordVersion.toDouble(),
    "dataOrigin" to meta.dataOrigin.packageName,
    "lastModifiedTime" to meta.lastModifiedTime.toString(),
    "device" to convertDeviceToJSMap(meta.device),
    "recordingMethod" to meta.recordingMethod,
    "manufacturer" to meta.device?.manufacturer,
    "model" to meta.device?.model,
  )
}

fun convertDeviceToJSMap(device: Device?): Map<String, Any?>? {
  if (device == null) {
    return null
  }

  return mapOf(
    "type" to device.type,
    "manufacturer" to device.manufacturer,
    "model" to device.model,
  )
}

/**
 * The single registry of record adapters. The order is kept stable because
 * [dev.matinzd.healthconnect.permissions.PermissionUtils.mapPermissionResult] iterates it.
 *
 * TEMPORARY: entries wrapped in LegacyRecordAdapter are adapters not yet migrated to the
 * ReactHealthRecordImpl base class.
 */
val recordAdapters: List<ReactHealthRecordImpl<*>> = listOf(
  LegacyRecordAdapter("ActiveCaloriesBurned", ActiveCaloriesBurnedRecord::class, ReactActiveCaloriesBurnedRecord()),
  LegacyRecordAdapter("BasalBodyTemperature", BasalBodyTemperatureRecord::class, ReactBasalBodyTemperatureRecord()),
  LegacyRecordAdapter("BasalMetabolicRate", BasalMetabolicRateRecord::class, ReactBasalMetabolicRateRecord()),
  LegacyRecordAdapter("BloodGlucose", BloodGlucoseRecord::class, ReactBloodGlucoseRecord()),
  LegacyRecordAdapter("BloodPressure", BloodPressureRecord::class, ReactBloodPressureRecord()),
  ReactBodyFatRecord(),
  LegacyRecordAdapter("BodyTemperature", BodyTemperatureRecord::class, ReactBodyTemperatureRecord()),
  LegacyRecordAdapter("BodyWaterMass", BodyWaterMassRecord::class, ReactBodyWaterMassRecord()),
  LegacyRecordAdapter("BoneMass", BoneMassRecord::class, ReactBoneMassRecord()),
  LegacyRecordAdapter("CervicalMucus", CervicalMucusRecord::class, ReactCervicalMucusRecord()),
  LegacyRecordAdapter("CyclingPedalingCadence", CyclingPedalingCadenceRecord::class, ReactCyclingPedalingCadenceRecord()),
  LegacyRecordAdapter("Distance", DistanceRecord::class, ReactDistanceRecord()),
  LegacyRecordAdapter("ElevationGained", ElevationGainedRecord::class, ReactElevationGainedRecord()),
  ReactExerciseSessionRecord(),
  LegacyRecordAdapter("FloorsClimbed", FloorsClimbedRecord::class, ReactFloorsClimbedRecord()),
  LegacyRecordAdapter("HeartRate", HeartRateRecord::class, ReactHeartRateRecord()),
  LegacyRecordAdapter("HeartRateVariabilityRmssd", HeartRateVariabilityRmssdRecord::class, ReactHeartRateVariabilityRmssdRecord()),
  LegacyRecordAdapter("Height", HeightRecord::class, ReactHeightRecord()),
  LegacyRecordAdapter("Hydration", HydrationRecord::class, ReactHydrationRecord()),
  LegacyRecordAdapter("LeanBodyMass", LeanBodyMassRecord::class, ReactLeanBodyMassRecord()),
  LegacyRecordAdapter("MenstruationFlow", MenstruationFlowRecord::class, ReactMenstruationFlowRecord()),
  LegacyRecordAdapter("MindfulnessSession", MindfulnessSessionRecord::class, ReactMindfulnessSessionRecord()),
  LegacyRecordAdapter("Nutrition", NutritionRecord::class, ReactNutritionRecord()),
  LegacyRecordAdapter("OvulationTest", OvulationTestRecord::class, ReactOvulationTestRecord()),
  LegacyRecordAdapter("OxygenSaturation", OxygenSaturationRecord::class, ReactOxygenSaturationRecord()),
  LegacyRecordAdapter("Power", PowerRecord::class, ReactPowerRecord()),
  LegacyRecordAdapter("RespiratoryRate", RespiratoryRateRecord::class, ReactRespiratoryRateRecord()),
  LegacyRecordAdapter("RestingHeartRate", RestingHeartRateRecord::class, ReactRestingHeartRateRecord()),
  LegacyRecordAdapter("SexualActivity", SexualActivityRecord::class, ReactSexualActivityRecord()),
  LegacyRecordAdapter("SkinTemperature", SkinTemperatureRecord::class, ReactSkinTemperatureRecord()),
  LegacyRecordAdapter("SleepSession", SleepSessionRecord::class, ReactSleepSessionRecord()),
  LegacyRecordAdapter("Speed", SpeedRecord::class, ReactSpeedRecord()),
  LegacyRecordAdapter("StepsCadence", StepsCadenceRecord::class, ReactStepsCadenceRecord()),
  ReactStepsRecord(),
  LegacyRecordAdapter("TotalCaloriesBurned", TotalCaloriesBurnedRecord::class, ReactTotalCaloriesBurnedRecord()),
  LegacyRecordAdapter("Vo2Max", Vo2MaxRecord::class, ReactVo2MaxRecord()),
  LegacyRecordAdapter("Weight", WeightRecord::class, ReactWeightRecord()),
  LegacyRecordAdapter("WheelchairPushes", WheelchairPushesRecord::class, ReactWheelchairPushesRecord()),
  LegacyRecordAdapter("IntermenstrualBleeding", IntermenstrualBleedingRecord::class, ReactIntermenstrualBleedingRecord()),
  LegacyRecordAdapter("MenstruationPeriod", MenstruationPeriodRecord::class, ReactMenstruationPeriodRecord())
)

val recordAdaptersByType: Map<String, ReactHealthRecordImpl<*>> = recordAdapters.associateBy { it.recordType }

val recordAdaptersBySdkClass: Map<KClass<out Record>, ReactHealthRecordImpl<*>> =
  recordAdapters.associateBy { it.recordClass }

fun massToJsMap(mass: Mass?): Map<String, Any?> {
  return mapOf(
    "inGrams" to (mass?.inGrams ?: 0.0),
    "inKilograms" to (mass?.inKilograms ?: 0.0),
    "inMilligrams" to (mass?.inMilligrams ?: 0.0),
    "inMicrograms" to (mass?.inMicrograms ?: 0.0),
    "inOunces" to (mass?.inOunces ?: 0.0),
    "inPounds" to (mass?.inPounds ?: 0.0),
  )
}

fun getMassFromJsMap(massMap: ReadableMap?): Mass {
  if (massMap == null) {
    throw InvalidMass()
  }

  val value = massMap.getDouble("value")
  return when (massMap.getString("unit")) {
    "grams" -> Mass.grams(value)
    "kilograms" -> Mass.kilograms(value)
    "milligrams" -> Mass.milligrams(value)
    "micrograms" -> Mass.micrograms(value)
    "ounces" -> Mass.ounces(value)
    "pounds" -> Mass.pounds(value)
    else -> Mass.grams(value)
  }
}

fun getLengthFromJsMap(length: ReadableMap?): Length {
  if (length == null) {
    throw InvalidLength()
  }

  val value = length.getDouble("value")
  return when (length.getString("unit")) {
    "meters" -> Length.meters(value)
    "kilometers" -> Length.kilometers(value)
    "miles" -> Length.miles(value)
    "inches" -> Length.inches(value)
    "feet" -> Length.feet(value)
    else -> Length.meters(value)
  }
}

fun lengthToJsMap(length: Length?): Map<String, Any?> {
  return mapOf(
    "inMeters" to (length?.inMeters ?: 0.0),
    "inKilometers" to (length?.inKilometers ?: 0.0),
    "inMiles" to (length?.inMiles ?: 0.0),
    "inInches" to (length?.inInches ?: 0.0),
    "inFeet" to (length?.inFeet ?: 0.0),
  )
}

fun zoneOffsetToJsMap(zoneOffset: ZoneOffset?): Map<String, Any?>? {
  if (zoneOffset == null) {
    return null
  }

  return mapOf(
    "id" to zoneOffset.id,
    "totalSeconds" to zoneOffset.totalSeconds,
  )
}

fun getVolumeFromJsMap(volume: ReadableMap?): Volume {
  if (volume == null) {
    throw InvalidVolume()
  }

  val value = volume.getDouble("value")
  return when (volume.getString("unit")) {
    "fluidOuncesUs" -> Volume.fluidOuncesUs(value)
    "liters" -> Volume.liters(value)
    "milliliters" -> Volume.milliliters(value)
    else -> Volume.liters(value)
  }
}

fun volumeToJsMap(volume: Volume?): Map<String, Any?> {
  return mapOf(
    "inLiters" to (volume?.inLiters ?: 0.0),
    "inFluidOuncesUs" to (volume?.inFluidOuncesUs ?: 0.0),
    "inMilliliters" to (volume?.inMilliliters ?: 0.0),
  )
}

fun getEnergyFromJsMap(energyMap: ReadableMap?): Energy {
  if (energyMap == null) {
    throw InvalidEnergy()
  }

  val value = energyMap.getDouble("value")
  return when (energyMap.getString("unit")) {
    "kilojoules" -> Energy.kilojoules(value)
    "kilocalories" -> Energy.kilocalories(value)
    "joules" -> Energy.joules(value)
    "calories" -> Energy.calories(value)
    else -> Energy.calories(value)
  }
}

fun energyToJsMap(energy: Energy?): Map<String, Any?> {
  return mapOf(
    "inCalories" to (energy?.inCalories ?: 0.0),
    "inJoules" to (energy?.inJoules ?: 0.0),
    "inKilocalories" to (energy?.inKilocalories ?: 0.0),
    "inKilojoules" to (energy?.inKilojoules ?: 0.0),
  )
}

fun getVelocityFromJsMap(velocityMap: ReadableMap?): Velocity {
  if (velocityMap == null) {
    throw InvalidVelocity()
  }

  val value = velocityMap.getDouble("value")
  return when (velocityMap.getString("unit")) {
    "kilometersPerHour" -> Velocity.kilometersPerHour(value)
    "metersPerSecond" -> Velocity.metersPerSecond(value)
    "milesPerHour" -> Velocity.milesPerHour(value)
    else -> Velocity.kilometersPerHour(value)
  }
}

fun velocityToJsMap(velocity: Velocity?): Map<String, Any?> {
  return mapOf(
    "inKilometersPerHour" to (velocity?.inKilometersPerHour ?: 0.0),
    "inMetersPerSecond" to (velocity?.inMetersPerSecond ?: 0.0),
    "inMilesPerHour" to (velocity?.inMilesPerHour ?: 0.0),
  )
}

fun getPowerFromJsMap(powerMap: ReadableMap?): Power {
  if (powerMap == null) {
    throw InvalidPower()
  }

  val value = powerMap.getDouble("value")
  return when (powerMap.getString("unit")) {
    "watts" -> Power.watts(value)
    "kilocaloriesPerDay" -> Power.kilocaloriesPerDay(value)
    else -> Power.kilocaloriesPerDay(value)
  }
}

fun powerToJsMap(power: Power?): Map<String, Any?> {
  return mapOf(
    "inWatts" to (power?.inWatts ?: 0.0),
    "inKilocaloriesPerDay" to (power?.inKilocaloriesPerDay ?: 0.0),
  )
}

fun convertChangesTokenRequestOptionsFromJS(options: ReadableMap): ChangesTokenRequest {
  return ChangesTokenRequest(
    recordTypes = convertJsToRecordTypeSet(options.getArray("recordTypes")),
    // `dataOriginFilter` is the documented name; `dataOriginFilters` was the only one read before.
    dataOriginFilters = convertJsToDataOriginSet(
      options.getArray("dataOriginFilter") ?: options.getArray("dataOriginFilters")
    ),
  )
}

fun mapJsDurationToDuration(duration: ReadableMap?): Duration {
  if (duration == null) {
    return Duration.ofDays(0)
  }
  val length = duration.getInt("length").toLong()
  return when (duration.getString("duration")) {
    "MILLIS" -> Duration.ofMillis(length)
    "SECONDS" -> Duration.ofSeconds(length)
    "MINUTES" -> Duration.ofMinutes(length)
    "HOURS" -> Duration.ofHours(length)
    "DAYS" -> Duration.ofDays(length)
    else -> Duration.ofDays(length)
  }
}

fun mapJsPeriodToPeriod(period: ReadableMap?): Period {
  if (period == null) {
    return Period.ofDays(0)
  }
  val length = period.getInt("length")
  return when (period.getString("period")) {
    "DAYS" -> Period.ofDays(length)
    "WEEKS" -> Period.ofWeeks(length)
    "MONTHS" -> Period.ofMonths(length)
    "YEARS" -> Period.ofYears(length)
    else -> Period.ofDays(length)
  }
}
