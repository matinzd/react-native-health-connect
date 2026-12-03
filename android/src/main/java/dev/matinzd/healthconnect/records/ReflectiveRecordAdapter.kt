package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.Power
import androidx.health.connect.client.units.Velocity
import androidx.health.connect.client.units.Volume
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType
import dev.matinzd.healthconnect.utils.InvalidRecordField
import dev.matinzd.healthconnect.utils.UnsupportedRecordField
import dev.matinzd.healthconnect.utils.convertDataOriginsToJsArray
import dev.matinzd.healthconnect.utils.convertDeviceToJSMap
import dev.matinzd.healthconnect.utils.convertMetadataFromJSMap
import dev.matinzd.healthconnect.utils.convertMetadataToJSMap
import dev.matinzd.healthconnect.utils.energyToJsMap
import dev.matinzd.healthconnect.utils.lengthToJsMap
import dev.matinzd.healthconnect.utils.massToJsMap
import dev.matinzd.healthconnect.utils.powerToJsMap
import dev.matinzd.healthconnect.utils.recordAdaptersByType
import dev.matinzd.healthconnect.utils.toMapList
import dev.matinzd.healthconnect.utils.velocityToJsMap
import dev.matinzd.healthconnect.utils.volumeToJsMap
import dev.matinzd.healthconnect.utils.zoneOffsetToJsMap
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Modifier
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass
import kotlin.reflect.KFunction
import kotlin.reflect.KParameter
import kotlin.reflect.KProperty1
import kotlin.reflect.KType
import kotlin.reflect.KVisibility
import kotlin.reflect.full.companionObjectInstance
import kotlin.reflect.full.functions
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

/**
 * Generic adapter for a record type that has no hand-written adapter. It maps JS keys to the
 * SDK constructor parameters and SDK properties to JS keys with kotlin-reflect.
 *
 * It is only a fallback: [resolveRecordAdapter] always prefers a hand-written adapter. The JS
 * shape follows the SDK names, which can differ from the shape of a hand-written adapter.
 */
class ReflectiveRecordAdapter<T : Record> private constructor(
  recordType: String,
  recordClass: KClass<T>,
  private val metricsByName: Map<String, AggregateMetric<*>>,
) : ReactHealthRecordImpl<T>(recordType, recordClass, metricsByName.values.toSet()) {

  constructor(recordType: String, recordClass: KClass<T>) :
    this(recordType, recordClass, aggregateMetricsOf(recordClass))

  override fun parseWriteRecord(records: ReadableArray): List<T> {
    return records.toMapList().map { map ->
      @Suppress("UNCHECKED_CAST")
      guard { decodeObject(recordClass, readMap(map), "", map.getMap("metadata")) as T }
    }
  }

  override fun parseRecord(record: T): Map<String, Any?> {
    return guard { encodeObject(record, "") }
  }

  override fun parseAggregationResult(record: AggregationResult): Map<String, Any?> {
    if (metricsByName.isEmpty()) {
      return super.parseAggregationResult(record)
    }
    return guard {
      metricsByName.mapValues { (name, metric) -> encode(record[metric], name) } +
        ("dataOrigins" to convertDataOriginsToJsArray(record.dataOrigins))
    }
  }

  // ---------- JS -> SDK ----------

  private fun decode(type: KType, value: Any?, path: String): Any? {
    if (value == null) {
      if (type.isMarkedNullable) return null
      throw InvalidRecordField(recordType, path, "value is required")
    }
    val k = type.classifier as? KClass<*>
      ?: throw UnsupportedRecordField(recordType, path, "generic type $type")
    return when {
      k == String::class -> value as? String ?: invalid(path, "expected a string")
      k == Boolean::class -> value as? Boolean ?: invalid(path, "expected a boolean")
      k == Int::class -> number(value, path).toInt()
      k == Long::class -> number(value, path).toLong()
      k == Double::class -> number(value, path).toDouble()
      k == Float::class -> number(value, path).toFloat()
      k == Instant::class -> parse(path) { Instant.parse(value as String) }
      k == LocalDate::class -> parse(path) { LocalDate.parse(value as String) }
      k == LocalDateTime::class -> parse(path) { LocalDateTime.parse(value as String) }
      k == ZoneOffset::class -> decodeZoneOffset(value, path)
      k == Duration::class -> decodeDuration(value, path)
      k == List::class || k == Collection::class || k == Set::class -> {
        val list = value as? List<*> ?: invalid(path, "expected an array")
        val itemType = type.arguments.firstOrNull()?.type
          ?: throw UnsupportedRecordField(recordType, path, "list without an item type")
        val items = list.mapIndexed { i, item -> decode(itemType, item, "$path[$i]") }
        if (k == Set::class) items.toSet() else items
      }
      k == Percentage::class -> Percentage(number(value, path).toDouble())
      k.java.isEnum -> {
        val name = value as? String ?: invalid(path, "expected an enum name")
        k.java.enumConstants.firstOrNull { (it as Enum<*>).name == name } ?: invalid(path, "unknown value '$name'")
      }
      isUnit(k) -> decodeUnit(k, value, path)
      isPolymorphic(k) -> decodeSubtype(k, value, path)
      isSdkClass(k) -> decodeObject(k, value as? Map<*, *> ?: invalid(path, "expected an object"), path, null)
      else -> throw UnsupportedRecordField(recordType, path, "type ${k.qualifiedName}")
    }
  }

  private fun decodeObject(k: KClass<*>, map: Map<*, *>, path: String, metadata: ReadableMap?): Any {
    if (k.objectInstance != null) return k.objectInstance!!
    val ctor = chooseConstructor(k, map, path)
    val args = mutableMapOf<KParameter, Any?>()
    for (param in ctor.parameters) {
      val name = param.name ?: continue
      val fieldPath = join(path, name)
      when {
        param.type.classifier == Metadata::class -> args[param] = convertMetadataFromJSMap(metadata)
        map.containsKey(name) -> args[param] = decode(param.type, map[name], fieldPath)
        param.isOptional -> Unit
        param.type.isMarkedNullable -> args[param] = null
        else -> invalid(fieldPath, "value is required")
      }
    }
    return call(ctor, args)
  }

  /**
   * The primary constructor when it is public. Otherwise the public constructor whose required
   * parameters are all present, preferring the one that uses most of the given keys.
   */
  private fun chooseConstructor(k: KClass<*>, map: Map<*, *>, path: String): KFunction<Any> {
    k.primaryConstructor?.takeIf { it.visibility == KVisibility.PUBLIC }?.let { return it }
    return k.constructors
      .filter { it.visibility == KVisibility.PUBLIC }
      .filter { ctor ->
        ctor.parameters.all {
          it.isOptional || it.type.isMarkedNullable || it.type.classifier == Metadata::class || map.containsKey(it.name)
        }
      }
      .maxByOrNull { ctor -> ctor.parameters.count { map.containsKey(it.name) } }
      ?: throw UnsupportedRecordField(recordType, path, "no public constructor of ${k.simpleName} matches the given keys")
  }

  /** `{ value: 70, unit: "kilograms" }` -> `Mass.kilograms(70.0)`, found by name on the companion. */
  private fun decodeUnit(k: KClass<*>, value: Any, path: String): Any {
    val map = value as? Map<*, *> ?: invalid(path, "expected { value, unit }")
    val unit = map["unit"] as? String ?: invalid(path, "unit is required")
    val amount = number(map["value"] ?: invalid(path, "value is required"), path).toDouble()
    val companion = k.companionObjectInstance
      ?: throw UnsupportedRecordField(recordType, path, "${k.simpleName} has no unit factories")
    val factory = companion::class.functions.firstOrNull {
      it.name == unit && it.parameters.size == 2 && it.parameters[1].type.classifier == Double::class
    } ?: invalid(path, "unknown ${k.simpleName} unit '$unit'")
    return call(factory, mapOf(factory.parameters[0] to companion, factory.parameters[1] to amount))!!
  }

  /** A sealed or abstract SDK class value is an object with a `type` key that names the subclass. */
  private fun decodeSubtype(k: KClass<*>, value: Any, path: String): Any {
    val map = value as? Map<*, *> ?: invalid(path, "expected an object")
    val type = map["type"] as? String ?: invalid(path, "type is required")
    val subclass = subtypesOf(k).firstOrNull { it.simpleName == type }
      ?: invalid(path, "unknown ${k.simpleName} type '$type'")
    return decodeObject(subclass, map, path, null)
  }

  private fun decodeZoneOffset(value: Any, path: String): ZoneOffset = parse(path) {
    when (value) {
      is String -> ZoneOffset.of(value)
      is Map<*, *> -> (value["totalSeconds"] as? Number)?.let { ZoneOffset.ofTotalSeconds(it.toInt()) }
        ?: ZoneOffset.of(value["id"] as String)
      else -> invalid(path, "expected an offset id or { id, totalSeconds }")
    }
  }

  private fun decodeDuration(value: Any, path: String): Duration = parse(path) {
    when (value) {
      is Number -> Duration.ofMillis((value.toDouble() * 1000).toLong())
      is String -> Duration.parse(value)
      is Map<*, *> -> Duration.ofMillis(((value["inSeconds"] as Number).toDouble() * 1000).toLong())
      else -> invalid(path, "expected seconds, an ISO duration or { inSeconds }")
    }
  }

  // ---------- SDK -> JS ----------

  private fun encode(value: Any?, path: String): Any? = when (value) {
    null, is String, is Boolean, is Int, is Double -> value
    is Long -> value.toDouble()
    is Float -> value.toDouble()
    is Instant, is LocalDate, is LocalDateTime -> value.toString()
    is ZoneOffset -> zoneOffsetToJsMap(value)
    is Duration -> mapOf("inSeconds" to value.toMillis() / 1000.0)
    is Enum<*> -> value.name
    is Metadata -> convertMetadataToJSMap(value)
    is Device -> convertDeviceToJSMap(value)
    is ExerciseRouteResult -> encodeExerciseRouteResult(value)
    is Percentage -> value.value
    is Mass -> massToJsMap(value)
    is Length -> lengthToJsMap(value)
    is Energy -> energyToJsMap(value)
    is Velocity -> velocityToJsMap(value)
    is Power -> powerToJsMap(value)
    is Volume -> volumeToJsMap(value)
    is Collection<*> -> value.mapIndexed { i, item -> encode(item, "$path[$i]") }
    else -> when {
      isUnit(value::class) -> encodeUnit(value)
      isSdkClass(value::class) -> encodeObject(value, path)
      else -> throw UnsupportedRecordField(recordType, path, "type ${value::class.qualifiedName}")
    }
  }

  private fun encodeObject(value: Any, path: String): Map<String, Any?> {
    val k = value::class
    val fields = publicProperties(k).associate { p -> p.name to encode(p.getter.call(value), join(path, p.name)) }
    // A subclass of a sealed or abstract SDK class carries its name, so that the write side can
    // rebuild it.
    val polymorphic = k.supertypes.any { (it.classifier as? KClass<*>)?.let(::isPolymorphic) == true }
    return if (polymorphic) fields + ("type" to k.simpleName) else fields
  }

  /** Units without a shared converter: every public `in*` property. */
  private fun encodeUnit(value: Any): Map<String, Any?> {
    return publicProperties(value::class)
      .filter { it.name.startsWith("in") && it.returnType.classifier == Double::class }
      .associate { it.name to it.getter.call(value) }
  }

  /** Same shape as [ReactExerciseSessionRecord]. */
  private fun encodeExerciseRouteResult(result: ExerciseRouteResult): Map<String, Any?> = when (result) {
    is ExerciseRouteResult.Data -> mapOf(
      "type" to "DATA",
      "route" to ReactExerciseSessionRecord.parseExerciseRoute(result.exerciseRoute),
    )
    is ExerciseRouteResult.NoData -> mapOf("type" to "NO_DATA", "route" to emptyList<Any>())
    is ExerciseRouteResult.ConsentRequired -> mapOf("type" to "CONSENT_REQUIRED", "route" to emptyList<Any>())
    else -> throw UnsupportedRecordField(recordType, "exerciseRouteResult", "type ${result::class.qualifiedName}")
  }

  // ---------- helpers ----------

  private fun number(value: Any, path: String): Number = value as? Number ?: invalid(path, "expected a number")

  private fun invalid(path: String, reason: String): Nothing = throw InvalidRecordField(recordType, path, reason)

  private inline fun <R> parse(path: String, block: () -> R): R = try {
    block()
  } catch (e: InvalidRecordField) {
    throw e
  } catch (e: Exception) {
    throw InvalidRecordField(recordType, path, e.message ?: e.toString())
  }

  private fun <R> call(function: KFunction<R>, args: Map<KParameter, Any?>): R = try {
    function.callBy(args)
  } catch (e: InvocationTargetException) {
    // The SDK validates values in its constructors. Keep its IllegalArgumentException, so that
    // the error code is ARGUMENT_VALIDATION_ERROR, as for hand-written adapters.
    throw e.targetException
  }

  /** Library exceptions and SDK validation errors pass. Any other reflection failure is wrapped. */
  private inline fun <R> guard(block: () -> R): R = try {
    block()
  } catch (e: InvalidRecordField) {
    throw e
  } catch (e: UnsupportedRecordField) {
    throw e
  } catch (e: IllegalArgumentException) {
    throw e
  } catch (e: Throwable) {
    throw UnsupportedRecordField(recordType, "", e.toString(), e)
  }

  companion object {
    private const val RECORDS_PACKAGE = "androidx.health.connect.client.records"
    private val validTypeName = Regex("^[A-Za-z0-9]+$")
    private val cache = ConcurrentHashMap<KClass<*>, ReflectiveRecordAdapter<*>>()
    private val propertiesCache = ConcurrentHashMap<KClass<*>, List<KProperty1<Any, *>>>()

    /** The fallback adapter for a JS record type, or null if the SDK has no such record class. */
    fun forType(recordType: String): ReflectiveRecordAdapter<*>? {
      if (!validTypeName.matches(recordType) || recordType in recordAdaptersByType) {
        return null
      }
      val javaClass = try {
        Class.forName("$RECORDS_PACKAGE.${recordType}Record", false, Record::class.java.classLoader)
      } catch (e: ClassNotFoundException) {
        return null
      }
      return forClass(javaClass)
    }

    /** The fallback adapter for a concrete SDK record class, or null if it is not one. */
    fun forClass(javaClass: Class<*>): ReflectiveRecordAdapter<*>? {
      if (!Record::class.java.isAssignableFrom(javaClass) ||
        javaClass.isInterface || Modifier.isAbstract(javaClass.modifiers)
      ) {
        return null
      }
      @Suppress("UNCHECKED_CAST")
      val k = javaClass.kotlin as KClass<Record>
      return cache.getOrPut(k) { ReflectiveRecordAdapter(k.java.simpleName.removeSuffix("Record"), k) }
    }

    /** The fallback adapters built so far, for example to list their granted permissions. */
    fun cached(): Collection<ReflectiveRecordAdapter<*>> = cache.values

    /** Aggregate metrics are the static `AggregateMetric` fields of the record class, by name. */
    private fun aggregateMetricsOf(recordClass: KClass<*>): Map<String, AggregateMetric<*>> {
      return recordClass.java.fields
        .filter { Modifier.isStatic(it.modifiers) && AggregateMetric::class.java.isAssignableFrom(it.type) }
        .sortedBy { it.name }
        .associate { it.name to it.get(null) as AggregateMetric<*> }
    }

    private fun isUnit(k: KClass<*>) = k.java.name.startsWith("androidx.health.connect.client.units.")

    private fun isSdkClass(k: KClass<*>) = k.java.name.startsWith("androidx.health.connect.client.")

    /**
     * Sealed classes, and abstract SDK classes such as ExerciseCompletionGoal whose subclasses
     * are nested in them.
     */
    private fun isPolymorphic(k: KClass<*>) = isSdkClass(k) && !k.java.isInterface && (k.isSealed || k.isAbstract)

    private fun subtypesOf(k: KClass<*>): List<KClass<*>> =
      if (k.isSealed) k.sealedSubclasses else k.nestedClasses.filter { it != k && k.java.isAssignableFrom(it.java) }

    @Suppress("UNCHECKED_CAST")
    private fun publicProperties(k: KClass<*>): List<KProperty1<Any, *>> = propertiesCache.getOrPut(k) {
      k.memberProperties.filter { it.visibility == KVisibility.PUBLIC }.sortedBy { it.name } as List<KProperty1<Any, *>>
    }

    private fun join(path: String, name: String) = if (path.isEmpty()) name else "$path.$name"

    /** Converts a JS map to plain Kotlin values, walking nested maps and arrays. */
    private fun readMap(map: ReadableMap): Map<String, Any?> {
      val result = mutableMapOf<String, Any?>()
      val keys = map.keySetIterator()
      while (keys.hasNextKey()) {
        val key = keys.nextKey()
        result[key] = when (map.getType(key)) {
          ReadableType.Null -> null
          ReadableType.Boolean -> map.getBoolean(key)
          ReadableType.Number -> map.getDouble(key)
          ReadableType.String -> map.getString(key)
          ReadableType.Map -> map.getMap(key)?.let { readMap(it) }
          ReadableType.Array -> map.getArray(key)?.let { readArray(it) }
        }
      }
      return result
    }

    private fun readArray(array: ReadableArray): List<Any?> = (0 until array.size()).map { i ->
      when (array.getType(i)) {
        ReadableType.Null -> null
        ReadableType.Boolean -> array.getBoolean(i)
        ReadableType.Number -> array.getDouble(i)
        ReadableType.String -> array.getString(i)
        ReadableType.Map -> array.getMap(i)?.let { readMap(it) }
        ReadableType.Array -> array.getArray(i)?.let { readArray(it) }
      }
    }
  }
}
