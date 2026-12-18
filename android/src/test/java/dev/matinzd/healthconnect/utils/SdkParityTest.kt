package dev.matinzd.healthconnect.utils

import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Percentage
import com.google.gson.GsonBuilder
import dev.matinzd.healthconnect.records.ReactHealthRecordImpl
import dev.matinzd.healthconnect.records.emptyAggregationResult
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier
import java.time.Instant
import java.time.ZoneOffset
import java.util.jar.JarFile
import kotlin.reflect.KClass
import kotlin.reflect.KParameter
import kotlin.reflect.KVisibility
import kotlin.reflect.full.companionObject
import kotlin.reflect.full.companionObjectInstance
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.jvmErasure

/**
 * Compares connect-client (on the test classpath) with the library: record types, fields,
 * aggregate metrics, permissions, int constants and client methods. Every gap must be listed in
 * `sdk-parity/baseline.json` with a reason. The TS side comes from `sdk-parity/ts-api.json`
 * (`yarn parity:ts`). Writes a report to `build/reports/sdk-parity.md`.
 *
 * `./gradlew :react-native-health-connect:testDebugUnitTest -PupdateParityBaseline` rewrites the
 * baseline: it keeps existing reasons, drops stale entries and adds new ones with reason "TODO".
 */
class SdkParityTest {
  private class TsApi(
    val recordTypes: List<String>,
    val records: Map<String, List<String>>,
    val results: Map<String, List<String>>,
    val aggregates: Map<String, List<String>>,
    val requestPermissions: List<String>,
    val grantedPermissions: List<String>,
    val constants: Map<String, Map<String, Int>>,
    val nativeMethods: List<String>,
  )

  private data class Entry(val dimension: String, val key: String, val reason: String)

  private data class Gap(val dimension: String, val key: String, val detail: String)

  private val gson = GsonBuilder().disableHtmlEscaping().create()
  private val ts = gson.fromJson(File("sdk-parity/ts-api.json").readText(), TsApi::class.java)
  private val baselineFile = File("sdk-parity/baseline.json")
  private val gaps = mutableListOf<Gap>()
  private val items = sortedMapOf<String, Int>()

  /** Counts one SDK item in [dimension]; records a gap if [detail] is not null. */
  private fun check(dimension: String, key: String, detail: String?) {
    items[dimension] = (items[dimension] ?: 0) + 1
    if (detail != null) gaps += Gap(dimension, key, detail)
  }

  // Constant groups that have a TS counterpart: SDK class, name prefix, TS object, and whether the
  // TS member keeps the prefix. A constant that matches no row is a gap.
  private class ConstantGroup(val sdkClass: String, val prefix: String, val tsObject: String, val keepPrefix: Boolean = false)

  private val constantGroups = listOf(
    ConstantGroup("HealthConnectClient", "SDK_", "SdkAvailabilityStatus", keepPrefix = true),
    ConstantGroup("ActivityIntensityRecord", "ACTIVITY_INTENSITY_TYPE_", "ActivityIntensityType"),
    // FEATURE_STATUS_ must come before FEATURE_: the first matching row wins.
    ConstantGroup("HealthConnectFeatures", "FEATURE_STATUS_", "FeatureStatus"),
    ConstantGroup("HealthConnectFeatures", "FEATURE_", "HealthConnectFeature"),
    ConstantGroup("BloodGlucoseRecord", "RELATION_TO_MEAL_", "RelationToMeal"),
    ConstantGroup("BloodGlucoseRecord", "SPECIMEN_SOURCE_", "SpecimenSource"),
    ConstantGroup("BloodPressureRecord", "BODY_POSITION_", "BloodPressureBodyPosition"),
    ConstantGroup("BloodPressureRecord", "MEASUREMENT_LOCATION_", "BloodPressureMeasurementLocation"),
    ConstantGroup("BodyTemperatureMeasurementLocation", "MEASUREMENT_LOCATION_", "TemperatureMeasurementLocation"),
    ConstantGroup("CervicalMucusRecord", "APPEARANCE_", "CervicalMucusAppearance"),
    ConstantGroup("CervicalMucusRecord", "SENSATION_", "CervicalMucusSensation"),
    ConstantGroup("ExerciseSegment", "EXERCISE_SEGMENT_TYPE_", "ExerciseSegmentType"),
    ConstantGroup("ExerciseSessionRecord", "EXERCISE_TYPE_", "ExerciseType"),
    ConstantGroup("MealType", "MEAL_TYPE_", "MealType"),
    ConstantGroup("MenstruationFlowRecord", "FLOW_", "MenstruationFlow"),
    ConstantGroup("MindfulnessSessionRecord", "MINDFULNESS_SESSION_TYPE_", "MindfulnessSessionType"),
    ConstantGroup("OvulationTestRecord", "RESULT_", "OvulationTestResult"),
    ConstantGroup("PlannedExerciseStep", "EXERCISE_PHASE_", "ExercisePhase"),
    ConstantGroup("SexualActivityRecord", "PROTECTION_USED_", "ProtectionUsed"),
    ConstantGroup("SkinTemperatureRecord", "MEASUREMENT_LOCATION_", "SkinTemperatureMeasurementLocation"),
    ConstantGroup("SleepSessionRecord", "STAGE_TYPE_", "SleepStageType"),
    ConstantGroup("Vo2MaxRecord", "MEASUREMENT_METHOD_", "Vo2MaxMeasurementMethod"),
    ConstantGroup("Device", "TYPE_", "DeviceType", keepPrefix = true),
    ConstantGroup("Metadata", "RECORDING_METHOD_", "RecordingMethod", keepPrefix = true),
  )

  // Special permissions and the JS `accessType:recordType` they map to (see PermissionUtils).
  private val specialPermissions = mapOf(
    HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE to "write:ExerciseRoute",
    HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND to "read:BackgroundAccessPermission",
    HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY to "read:ReadHealthDataHistory",
  )

  // SDK client API -> the native spec methods that use it. An empty list is an accessor whose
  // methods are checked under their own class (PermissionController, HealthConnectFeatures).
  private val clientMethods = mapOf(
    "HealthConnectClient.getSdkStatus" to listOf("getSdkStatus"),
    "HealthConnectClient.getOrCreate" to listOf("initialize"),
    "HealthConnectClient.getHealthConnectSettingsAction" to listOf("openHealthConnectSettings"),
    "HealthConnectClient.getHealthConnectManageDataIntent" to listOf("openHealthConnectDataManagement"),
    "HealthConnectClient.getPermissionController" to emptyList(),
    "HealthConnectClient.getFeatures" to emptyList(),
    "HealthConnectClient.insertRecords" to listOf("insertRecords"),
    "HealthConnectClient.readRecord" to listOf("readRecord"),
    "HealthConnectClient.readRecords" to listOf("readRecords"),
    "HealthConnectClient.deleteRecords" to listOf("deleteRecordsByUuids", "deleteRecordsByTimeRange"),
    "HealthConnectClient.aggregate" to listOf("aggregateRecord"),
    "HealthConnectClient.aggregateGroupByDuration" to listOf("aggregateGroupByDuration"),
    "HealthConnectClient.aggregateGroupByPeriod" to listOf("aggregateGroupByPeriod"),
    "HealthConnectClient.getChangesToken" to listOf("getChanges"),
    "HealthConnectClient.getChanges" to listOf("getChanges"),
    "HealthConnectClientExt.readRecord" to listOf("readRecord"),
    "HealthConnectClientExt.deleteRecords" to listOf("deleteRecordsByUuids", "deleteRecordsByTimeRange"),
    "HealthConnectFeatures.getFeatureStatus" to listOf("getFeatureStatus"),
    "PermissionController.getGrantedPermissions" to listOf("getGrantedPermissions"),
    "PermissionController.revokeAllPermissions" to listOf("revokeAllPermissions"),
    "PermissionController.createRequestPermissionResultContract" to listOf("requestPermission"),
    "contracts.HealthPermissionsRequestContract" to listOf("requestPermission"),
    "contracts.ExerciseRouteRequestContract" to listOf("requestExerciseRoute"),
  )

  private val clientPackage = "androidx/health/connect/client/"

  private val sdkClassNames: List<String> by lazy {
    val location = File(Record::class.java.protectionDomain!!.codeSource.location.toURI())
    val names = if (location.isDirectory) {
      location.walk().filter { it.isFile }.map { it.relativeTo(location).path }.toList()
    } else {
      JarFile(location).use { jar -> jar.entries().toList().map { it.name } }
    }
    names.filter { it.startsWith(clientPackage) && it.endsWith(".class") }
      .map { it.removeSuffix(".class").replace('/', '.') }
      .sorted()
  }

  private fun publicClasses(packagePrefix: String): List<Class<*>> = sdkClassNames
    .filter { it.startsWith(packagePrefix) && !it.endsWith("\$Companion") }
    .map { Class.forName(it, false, Record::class.java.classLoader) }
    .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && !it.isAnonymousClass }

  private val recordClasses: List<KClass<out Record>> by lazy {
    @Suppress("UNCHECKED_CAST")
    publicClasses("androidx.health.connect.client.records.")
      .filter { Record::class.java.isAssignableFrom(it) && !it.isInterface && !Modifier.isAbstract(it.modifiers) }
      .map { it.kotlin as KClass<out Record> }
  }

  private fun typeOf(k: KClass<*>) = k.java.simpleName.removeSuffix("Record")

  private fun publicProperties(k: KClass<*>) =
    k.memberProperties.filter { it.visibility == KVisibility.PUBLIC }.map { it.name }.toSortedSet()

  private fun constructorParameters(k: KClass<*>) = k.constructors
    .filter { it.visibility == KVisibility.PUBLIC }
    .flatMap { c -> c.parameters.mapNotNull { it.name } }
    .toSortedSet()

  private fun checkRecords() {
    for (k in recordClasses) {
      val type = typeOf(k)
      val handWritten = recordAdaptersBySdkClass[k]
      check("recordAdapter", type, if (handWritten == null) "no hand-written adapter" else null)
      check("recordTs", type, if (type !in ts.recordTypes) "not in the TS RecordType union" else null)

      // Without a TS interface the fields are not compared; the recordTs gap covers the type.
      ts.records[type]?.let { fields ->
        constructorParameters(k).forEach { check("recordField", "$type.$it", if (it !in fields) "SDK constructor parameter not in the TS record interface" else null) }
      }
      ts.results[type]?.let { fields ->
        publicProperties(k).forEach { check("resultField", "$type.$it", if (it !in fields) "SDK property not in the TS result interface" else null) }
      }
      if (handWritten != null) {
        val keys = parseSample(handWritten, k)
        publicProperties(k).forEach { check("adapterRead", "$type.$it", if (it !in keys) "SDK property not in the hand-written adapter's parseRecord map" else null) }
      }

      val metrics = k.java.fields
        .filter { Modifier.isStatic(it.modifiers) && AggregateMetric::class.java.isAssignableFrom(it.type) }
        .sortedBy { it.name }
      val resultKeys = handWritten?.takeIf { it.aggregateMetrics.isNotEmpty() }?.parseAggregationResult(emptyAggregationResult)?.keys
      for (field in metrics) {
        val key = "$type.${field.name}"
        check(
          "aggregateAdapter", key,
          when {
            handWritten == null -> "no hand-written adapter"
            field.get(null) !in handWritten.aggregateMetrics -> "metric not requested by the hand-written adapter"
            resultKeys?.contains(field.name) != true -> "requested, but parseAggregationResult has no ${field.name} key"
            else -> null
          },
        )
        check("aggregateTs", key, if (ts.aggregates[type]?.contains(field.name) != true) "metric not in the TS aggregate result" else null)
      }
    }
  }

  /** The keys of [adapter]'s parseRecord map for a minimal SDK instance of [k]. */
  private fun parseSample(adapter: ReactHealthRecordImpl<*>, k: KClass<out Record>): Set<String> {
    val errors = mutableListOf<String>()
    for (number in listOf(1.0, 50.0)) {
      try {
        @Suppress("UNCHECKED_CAST")
        return (adapter as ReactHealthRecordImpl<Record>).parseRecord(sample(k, number)).keys
      } catch (e: Exception) {
        errors += e.toString()
      }
    }
    throw AssertionError("cannot build a sample ${k.simpleName}: $errors")
  }

  /** An instance of [k] with only the required constructor parameters, every number set to [number]. */
  private fun sample(k: KClass<out Record>, number: Double): Record {
    val constructor = k.constructors.filter { it.visibility == KVisibility.PUBLIC }.maxBy { it.parameters.size }
    val args = constructor.parameters.filter { !it.isOptional }.associateWith { sampleValue(it, number) }
    return constructor.callBy(args)
  }

  private fun sampleValue(p: KParameter, number: Double): Any? {
    val k = p.type.jvmErasure
    return when {
      p.type.isMarkedNullable -> null
      k == Instant::class -> if (p.name!!.startsWith("end")) Instant.parse("2026-01-01T01:00:00Z") else Instant.parse("2026-01-01T00:00:00Z")
      k == ZoneOffset::class -> ZoneOffset.UTC
      k == Metadata::class -> Metadata.unknownRecordingMethod()
      k == Double::class -> number
      k == Long::class -> number.toLong()
      k == Int::class -> 0 // the UNKNOWN / OTHER value of int constants
      k == String::class -> "x"
      k == List::class -> emptyList<Any>()
      k == Percentage::class -> Percentage(number)
      else -> {
        // A unit: the first companion factory that takes a Double, e.g. Mass.kilograms(1.0).
        val factory = k.companionObject!!.memberFunctions.first { f ->
          f.parameters.size == 2 && f.parameters[1].type.jvmErasure == Double::class && f.returnType.jvmErasure == k
        }
        factory.call(k.companionObjectInstance, number)
      }
    }
  }

  private fun checkPermissions() {
    val recordPermissions = recordClasses.flatMap {
      listOf(HealthPermission.getReadPermission(it) to "read:${typeOf(it)}", HealthPermission.getWritePermission(it) to "write:${typeOf(it)}")
    }.toMap()
    // The *_PREFIX strings are permission name prefixes, not permissions.
    val sdkPermissions = HealthPermission::class.java.fields
      .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java && !it.name.endsWith("PREFIX") }
      .sortedBy { it.name }
    for (field in sdkPermissions) {
      val js = specialPermissions[field.get(null)] ?: recordPermissions[field.get(null)]
      check("permission", field.name, if (js == null) "no JS permission maps to it" else null)
      if (js != null) {
        check("permissionRequest", field.name, if (js !in ts.requestPermissions) "$js not accepted by requestPermission" else null)
        check("permissionGranted", field.name, if (js !in ts.grantedPermissions) "$js not in the getGrantedPermissions result type" else null)
      }
    }
  }

  private fun checkConstants() {
    val holders = publicClasses("androidx.health.connect.client.records.") +
      listOf("HealthConnectClient", "HealthConnectFeatures").map { Class.forName("androidx.health.connect.client.$it") }
    for (holder in holders) {
      val name = holder.name.substringAfterLast('.').replace('$', '.')
      val ints = holder.declaredFields
        .filter { Modifier.isPublic(it.modifiers) && Modifier.isStatic(it.modifiers) && it.type == Int::class.javaPrimitiveType && !it.isSynthetic }
        .sortedBy { it.name }
      for (field in ints) {
        val value = field.getInt(null)
        val group = constantGroups.firstOrNull { it.sdkClass == name && field.name.startsWith(it.prefix) }
        val detail = if (group == null) {
          "no TS constant group maps to it"
        } else {
          val member = if (group.keepPrefix) field.name else field.name.removePrefix(group.prefix)
          when (val tsValue = ts.constants[group.tsObject]?.get(member)) {
            null -> "${group.tsObject}.$member missing in TS"
            value -> null
            else -> "${group.tsObject}.$member is $tsValue in TS, $value in the SDK"
          }
        }
        check("constant", "$name.${field.name}", detail)
      }
    }
  }

  private fun checkClientMethods() {
    val sdk = listOf("HealthConnectClient", "HealthConnectClientExt", "PermissionController", "HealthConnectFeatures").flatMap { cls ->
      Class.forName("androidx.health.connect.client.$cls").declaredMethods
        .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && !it.isBridge && '$' !in it.name }
        .map { "$cls.${it.name}" }
    } + sdkClassNames.filter { it.startsWith("androidx.health.connect.client.contracts.") && '$' !in it }
      .map { "contracts." + it.substringAfterLast('.') }
    for (key in sdk.toSortedSet()) {
      val native = clientMethods[key]
      val detail = when {
        native == null -> "no native method uses it"
        native.any { it !in ts.nativeMethods } -> "mapped to ${native - ts.nativeMethods.toSet()}, missing in NativeHealthConnect.ts"
        else -> null
      }
      check("clientMethod", key, detail)
    }
  }

  private fun readBaseline(): List<Entry> =
    if (baselineFile.exists()) gson.fromJson(baselineFile.readText(), Array<Entry>::class.java).toList() else emptyList()

  private fun line(e: Entry) =
    "  { \"dimension\": ${gson.toJson(e.dimension)}, \"key\": ${gson.toJson(e.key)}, \"reason\": ${gson.toJson(e.reason)} }"

  private fun writeBaseline(entries: List<Entry>) {
    val sorted = entries.sortedWith(compareBy({ it.dimension }, { it.key }))
    baselineFile.writeText(sorted.joinToString(",\n", "[\n", "\n]\n") { line(it) })
  }

  private fun cell(s: String) = s.replace("|", "\\|")

  private fun report(baseline: List<Entry>, newGaps: List<Gap>, stale: List<Entry>): String = buildString {
    val reasons = baseline.associate { (it.dimension to it.key) to it.reason }
    appendLine("# SDK parity report\n")
    appendLine("SDK: connect-client on the test classpath. TS: `android/sdk-parity/ts-api.json`. Baseline: `android/sdk-parity/baseline.json`.\n")
    appendLine("| Dimension | SDK items | Covered | Baseline | New gaps | Stale baseline |")
    appendLine("| --- | --- | --- | --- | --- | --- |")
    for ((dimension, count) in items) {
      val dimGaps = gaps.count { it.dimension == dimension }
      appendLine(
        "| $dimension | $count | ${count - dimGaps} | ${dimGaps - newGaps.count { it.dimension == dimension }} | " +
          "${newGaps.count { it.dimension == dimension }} | ${stale.count { it.dimension == dimension }} |"
      )
    }
    if (newGaps.isNotEmpty()) {
      appendLine("\n## New gaps (fix, or add to the baseline)\n")
      newGaps.forEach { appendLine("- `${it.dimension}` `${it.key}`: ${it.detail}") }
    }
    if (stale.isNotEmpty()) {
      appendLine("\n## Stale baseline entries (remove)\n")
      stale.forEach { appendLine("- `${it.dimension}` `${it.key}`") }
    }
    if (gaps.isNotEmpty()) appendLine("\n<details>\n<summary>All gaps by dimension, with baseline reasons</summary>")
    for ((dimension, dimGaps) in gaps.groupBy { it.dimension }.toSortedMap()) {
      appendLine("\n## $dimension\n")
      appendLine("| Key | Gap | Reason |")
      appendLine("| --- | --- | --- |")
      dimGaps.sortedBy { it.key }.forEach {
        appendLine("| `${it.key}` | ${cell(it.detail)} | ${cell(reasons[it.dimension to it.key] ?: "**NEW**")} |")
      }
    }
    if (gaps.isNotEmpty()) appendLine("\n</details>")
  }

  @Test
  fun sdkParity() {
    checkRecords()
    checkPermissions()
    checkConstants()
    checkClientMethods()

    // An empty scan must not pass.
    assertTrue("SDK record classes: ${recordClasses.size}", recordClasses.size >= 40)
    for (dimension in listOf("recordAdapter", "recordField", "resultField", "adapterRead", "aggregateTs", "permission", "constant", "clientMethod")) {
      assertTrue("no SDK items for $dimension", (items[dimension] ?: 0) > 0)
    }

    val baseline = readBaseline()
    val gapKeys = gaps.map { it.dimension to it.key }.toSet()
    val newGaps = gaps.filter { (it.dimension to it.key) !in baseline.map { e -> e.dimension to e.key }.toSet() }
    val stale = baseline.filter { (it.dimension to it.key) !in gapKeys }

    if (System.getProperty("updateParityBaseline") == "true") {
      writeBaseline(baseline - stale.toSet() + newGaps.map { Entry(it.dimension, it.key, "TODO") })
      println("Updated ${baselineFile.path}: ${newGaps.size} added (reason TODO), ${stale.size} removed")
      return
    }

    val out = File("build/reports/sdk-parity.md")
    out.parentFile!!.mkdirs()
    out.writeText(report(baseline, newGaps, stale))

    val duplicates = baseline.groupBy { it.dimension to it.key }.filter { it.value.size > 1 }.keys
    val unexplained = baseline.filter { it.reason.isBlank() || it.reason.startsWith("TODO") }
    if (newGaps.isEmpty() && stale.isEmpty() && duplicates.isEmpty() && unexplained.isEmpty()) return

    fail(
      buildString {
        appendLine("SDK parity check failed. Report: ${out.absolutePath}")
        if (newGaps.isNotEmpty()) {
          appendLine("New gaps. Fix them, or add these lines to ${baselineFile.path} and replace TODO with a reason:")
          newGaps.forEach { appendLine(line(Entry(it.dimension, it.key, "TODO")) + ",  // ${it.detail}") }
        }
        if (stale.isNotEmpty()) {
          appendLine("Stale baseline entries (no longer a gap). Remove these lines from ${baselineFile.path}:")
          stale.forEach { appendLine(line(it)) }
        }
        if (duplicates.isNotEmpty()) appendLine("Duplicate baseline entries: $duplicates")
        if (unexplained.isNotEmpty()) appendLine("Baseline entries without a reason: ${unexplained.map { "${it.dimension} ${it.key}" }}")
        append("To regenerate the baseline on purpose: ./gradlew :react-native-health-connect:testDebugUnitTest -PupdateParityBaseline")
      }
    )
  }
}
