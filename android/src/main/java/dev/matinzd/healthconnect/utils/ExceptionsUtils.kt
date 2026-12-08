package dev.matinzd.healthconnect.utils

import android.health.connect.HealthConnectException
import android.os.Build
import android.os.RemoteException
import androidx.annotation.RequiresApi
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.WritableMap
import okio.IOException

class ExerciseRouteAccessDenied : Exception("Request to access exercise route denied")
class ClientNotInitialized : Exception("Health Connect client is not initialized")
class InvalidRecordType : Exception("Record type is not valid")
class InvalidTemperature : Exception("Temperature is not valid")
class InvalidEnergy : Exception("Energy is not valid")
class InvalidVelocity : Exception("Velocity is not valid")
class InvalidPower : Exception("Power is not valid")
class InvalidBloodGlucoseLevel : Exception("Blood glucose level is not valid")
class InvalidBloodPressure : Exception("Blood pressure is not valid")
class InvalidMass : Exception("Mass is not valid")
class InvalidLength : Exception("Length is not valid")
class InvalidVolume : Exception("Volume is not valid")
class InvalidTimeRangeFilter(message: String) : Exception(message)
class AggregationNotSupported : Exception("Aggregation is not supported for this record")
class ActivityNotAvailable : Exception("No activity is currently available to launch the dialog")
class RequestAlreadyInProgress : Exception("A similar request is already in progress")

/** What JS receives for a rejected promise: `error.code`, plus `error.userInfo`. */
internal data class ErrorDetails(
  val code: String,
  /** `HealthConnectException.errorCode`; only Android 14+ (framework Health Connect) provides one. */
  val nativeErrorCode: Int?,
  /** Class name of the original exception: the `HealthConnectException` if there is one. */
  val nativeExceptionType: String,
  /** Message of the original exception: the `HealthConnectException` if there is one. */
  val nativeMessage: String?,
)

fun Promise.rejectWithException(exception: Exception) = rejectWithException(exception, Arguments.createMap())

/** Takes the map to fill, so JVM tests can pass a `JavaOnlyMap` instead of a native map. */
internal fun Promise.rejectWithException(exception: Exception, userInfo: WritableMap) {
  val details = errorDetails(exception)
  userInfo.apply {
    details.nativeErrorCode?.let { putInt("nativeErrorCode", it) } ?: putNull("nativeErrorCode")
    putString("nativeExceptionType", details.nativeExceptionType)
    putString("nativeMessage", details.nativeMessage)
  }
  this.reject(details.code, exception.message, exception, userInfo)
}

/** [sdkInt] and [errorCodeOf] are parameters only so JVM tests can stand in for Android 14+. */
internal fun errorDetails(
  exception: Exception,
  sdkInt: Int = Build.VERSION.SDK_INT,
  errorCodeOf: (Throwable) -> Int = ::healthConnectErrorCodeOf,
): ErrorDetails {
  // On Android 14+ the Jetpack client wraps the framework's HealthConnectException: it becomes the
  // cause of an IllegalStateException, IOException, SecurityException or IllegalArgumentException.
  val healthConnectException = listOfNotNull(exception, exception.cause)
    .firstOrNull { it.javaClass.name == HEALTH_CONNECT_EXCEPTION_CLASS }
  val nativeErrorCode = healthConnectException
    ?.takeIf { sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE }
    ?.let { errorCodeOf(it) }
  val original = healthConnectException ?: exception
  val code = nativeErrorCode?.let { codeForHealthConnectError(it) } ?: codeForException(exception)
  return ErrorDetails(code, nativeErrorCode, original.javaClass.name, original.message)
}

private const val HEALTH_CONNECT_EXCEPTION_CLASS = "android.health.connect.HealthConnectException"

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private fun healthConnectErrorCodeOf(throwable: Throwable): Int = (throwable as HealthConnectException).errorCode

/** Codes for `HealthConnectException.errorCode` (Android 14+). Null means: map by exception type. */
internal fun codeForHealthConnectError(errorCode: Int): String? = when (errorCode) {
  HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED -> "RATE_LIMIT_EXCEEDED"
  HealthConnectException.ERROR_DATA_SYNC_IN_PROGRESS -> "DATA_SYNC_IN_PROGRESS"
  HealthConnectException.ERROR_UNSUPPORTED_OPERATION -> "UNSUPPORTED_OPERATION"
  HealthConnectException.ERROR_INTERNAL -> "INTERNAL_ERROR"
  HealthConnectException.ERROR_IO -> "IO_EXCEPTION"
  HealthConnectException.ERROR_SECURITY -> "PERMISSION_ERROR"
  HealthConnectException.ERROR_INVALID_ARGUMENT -> "ARGUMENT_VALIDATION_ERROR"
  HealthConnectException.ERROR_REMOTE -> "UNDERLYING_ERROR"
  else -> null
}

/**
 * On Android 13 and below the Health Connect app reports an exceeded quota without an error code
 * the client knows, so only the service's message says so: "Request rejected. Rate limited request
 * quota has been exceeded. Please wait until quota has replenished before making further requests."
 * On an Android 13 emulator with Health Connect 2026.10 and connect-client 1.1.0 it arrives as a
 * RemoteException. The client can also turn an unknown error code into an
 * UnsupportedOperationException, so the message is checked before the exception type.
 */
internal fun isRateLimitMessage(message: String?): Boolean =
  message?.contains("quota has been exceeded", ignoreCase = true) == true

private fun codeForException(exception: Exception): String = when {
  isRateLimitMessage(exception.message) -> "RATE_LIMIT_EXCEEDED"
  else -> codeForExceptionType(exception)
}

private fun codeForExceptionType(exception: Exception): String = when (exception) {
  is SecurityException -> "PERMISSION_ERROR"
  is UnsupportedOperationException -> "SDK_VERSION_ERROR"
  is IOException -> "IO_EXCEPTION"
  is IllegalStateException -> "SERVICE_UNAVAILABLE"
  is IllegalArgumentException -> "ARGUMENT_VALIDATION_ERROR"
  is RemoteException -> "UNDERLYING_ERROR"
  is InvalidRecordType -> "INVALID_RECORD_TYPE"
  is ClientNotInitialized -> "CLIENT_NOT_INITIALIZED"
  is InvalidTemperature -> "INVALID_TEMPERATURE"
  is InvalidEnergy -> "INVALID_ENERGY"
  is InvalidPower -> "INVALID_POWER"
  is InvalidBloodGlucoseLevel -> "INVALID_BLOOD_GLUCOSE_LEVEL"
  is InvalidBloodPressure -> "INVALID_BLOOD_PRESSURE"
  is InvalidMass -> "INVALID_MASS"
  is InvalidVelocity -> "INVALID_VELOCITY"
  is InvalidLength -> "INVALID_LENGTH"
  is InvalidVolume -> "INVALID_VOLUME"
  is InvalidTimeRangeFilter -> "INVALID_TIME_RANGE_FILTER"
  is ExerciseRouteAccessDenied -> "EXERCISE_ROUTE_ACCESS_DENIED"
  is AggregationNotSupported -> "AGGREGATION_NOT_SUPPORTED"
  is ActivityNotAvailable -> "ACTIVITY_NOT_AVAILABLE"
  is RequestAlreadyInProgress -> "REQUEST_ALREADY_IN_PROGRESS"
  else -> "UNKNOWN_ERROR"
}
