package dev.matinzd.healthconnect.utils

import android.os.RemoteException
import com.facebook.react.bridge.Promise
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

private fun fieldLabel(recordType: String, field: String) = if (field.isEmpty()) recordType else "$recordType.$field"

/** A JS value that the reflective record adapter cannot convert to the SDK type. */
class InvalidRecordField(recordType: String, field: String, reason: String) :
  Exception("Invalid value for ${fieldLabel(recordType, field)}: $reason")

/** A record type or field that the reflective record adapter cannot handle. */
class UnsupportedRecordField(recordType: String, field: String, reason: String, cause: Throwable? = null) :
  Exception("Unsupported field ${fieldLabel(recordType, field)}: $reason", cause)

fun Promise.rejectWithException(exception: Exception) {
  val code = when (exception) {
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
    is InvalidRecordField -> "INVALID_RECORD_FIELD"
    is UnsupportedRecordField -> "UNSUPPORTED_RECORD_FIELD"
    else -> "UNKNOWN_ERROR"
  }

  this.reject(code, exception.message, exception)
}
