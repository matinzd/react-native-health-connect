package dev.matinzd.healthconnect.utils

import android.health.connect.HealthConnectException
import com.facebook.react.bridge.JavaOnlyMap
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.WritableMap
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private fun codeFor(exception: Exception): String = errorDetails(exception).code

/** Records what [rejectWithException] passes to JS. */
private class RecordingPromise : Promise {
  var code: String? = null
  var message: String? = null
  var userInfo: WritableMap? = null

  override fun reject(code: String?, message: String?, throwable: Throwable?, userInfo: WritableMap?) {
    this.code = code
    this.message = message
    this.userInfo = userInfo
  }

  override fun resolve(value: Any?) = error("unexpected resolve")
  override fun reject(code: String?, message: String?) = error("unexpected")
  override fun reject(code: String?, throwable: Throwable?) = error("unexpected")
  override fun reject(code: String?, message: String?, throwable: Throwable?) = error("unexpected")
  override fun reject(throwable: Throwable) = error("unexpected")
  override fun reject(throwable: Throwable, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, throwable: Throwable?, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, message: String?, userInfo: WritableMap) = error("unexpected")
  @Deprecated("Prefer passing a module-specific error code to JS.")
  override fun reject(message: String) = error("unexpected")
}

/**
 * A framework `HealthConnectException`. The JVM test android.jar has no public constructor and no
 * working `getErrorCode`, so the tests create it reflectively and pass the error code to [errorDetails].
 */
private fun healthConnectException(): RuntimeException =
  HealthConnectException::class.java.getDeclaredConstructor().apply { isAccessible = true }.newInstance()

/** Android 14+, where the Jetpack client wraps a `HealthConnectException` in an `IllegalStateException`. */
private fun rateLimitedOnAndroid14(sdkInt: Int = 34) = errorDetails(
  IllegalStateException(healthConnectException()),
  sdkInt = sdkInt,
  errorCodeOf = { HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED },
)

class ExceptionsUtilsTest {
  @Test
  fun libraryExceptionsHaveStableCodes() {
    assertEquals("EXERCISE_ROUTE_ACCESS_DENIED", codeFor(ExerciseRouteAccessDenied()))
    assertEquals("INVALID_VELOCITY", codeFor(InvalidVelocity()))
    assertEquals("INVALID_LENGTH", codeFor(InvalidLength()))
    assertEquals("INVALID_VOLUME", codeFor(InvalidVolume()))
    assertEquals("INVALID_TIME_RANGE_FILTER", codeFor(InvalidTimeRangeFilter("x")))
    assertEquals("INVALID_POWER", codeFor(InvalidPower()))
  }

  @Test
  fun unitParsersThrowTheirOwnException() {
    assertThrows(InvalidVolume::class.java) { getVolumeFromJsMap(null) }
    assertThrows(InvalidPower::class.java) { getPowerFromJsMap(null) }
  }

  @Test
  fun invalidTimeRangeFiltersHaveACode() {
    val start = "2026-01-01T00:00:00Z"
    val invalidFilters = listOf(
      JavaOnlyMap.of("operator", "between", "startTime", start),
      JavaOnlyMap.of("operator", "after"),
      JavaOnlyMap.of("operator", "before", "startTime", start),
      JavaOnlyMap.of("startTime", start),
    )
    for (filter in invalidFilters) {
      assertEquals("INVALID_TIME_RANGE_FILTER", codeFor(assertThrows(Exception::class.java) { filter.getTimeRangeFilter() }))
      assertEquals("INVALID_TIME_RANGE_FILTER", codeFor(assertThrows(Exception::class.java) { filter.getTimeRangeFilterLocal() }))
    }

    val missing = JavaOnlyMap()
    assertEquals("INVALID_TIME_RANGE_FILTER", codeFor(assertThrows(Exception::class.java) { missing.getTimeRangeFilter("timeRangeFilter") }))
    assertEquals("INVALID_TIME_RANGE_FILTER", codeFor(assertThrows(Exception::class.java) { missing.getTimeRangeFilterLocal("timeRangeFilter") }))
  }

  @Test
  fun healthConnectQuotaErrorsAreRateLimitedNotServiceUnavailable() {
    // Android 14+: HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED, wrapped in an IllegalStateException.
    assertEquals("RATE_LIMIT_EXCEEDED", codeForHealthConnectError(HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED))
    // Android 13 and below: only the Health Connect app's message, in whatever exception type the
    // client version throws for an unknown code (android.os.RemoteException can't carry a message
    // in JVM tests, so UnsupportedOperationException stands in).
    val quotaMessage = "Request rejected. Rate limited request quota has been exceeded. " +
      "Please wait until quota has replenished before making further requests."
    assertTrue(isRateLimitMessage(quotaMessage))
    assertEquals("RATE_LIMIT_EXCEEDED", codeFor(UnsupportedOperationException(quotaMessage)))
    assertEquals("SDK_VERSION_ERROR", codeFor(UnsupportedOperationException("not supported")))
  }

  @Test
  fun aWrappedHealthConnectExceptionGivesItsOwnCode() {
    val details = rateLimitedOnAndroid14()
    assertEquals("RATE_LIMIT_EXCEEDED", details.code)
    assertEquals(HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED, details.nativeErrorCode)
    assertEquals("android.health.connect.HealthConnectException", details.nativeExceptionType)

    // Below Android 14 the class is not read for an error code; the wrapper's type decides.
    val belowAndroid14 = rateLimitedOnAndroid14(sdkInt = 33)
    assertEquals("SERVICE_UNAVAILABLE", belowAndroid14.code)
    assertNull(belowAndroid14.nativeErrorCode)
  }

  @Test
  fun rejectWithExceptionPassesUserInfoToJs() {
    val promise = RecordingPromise()
    promise.rejectWithException(IllegalStateException("Service not available"), JavaOnlyMap())
    assertEquals("SERVICE_UNAVAILABLE", promise.code)
    assertEquals("Service not available", promise.message)
    val userInfo = promise.userInfo!!
    assertTrue(userInfo.hasKey("nativeErrorCode"))
    assertTrue(userInfo.isNull("nativeErrorCode"))
    assertEquals("java.lang.IllegalStateException", userInfo.getString("nativeExceptionType"))
    assertEquals("Service not available", userInfo.getString("nativeMessage"))
  }

  @Test
  fun everyKotlinCodeIsInTheTsUnion() {
    // The codes are the string results of the `when` branches in ExceptionsUtils.kt.
    val kotlinSource = File("src/main/java/dev/matinzd/healthconnect/utils/ExceptionsUtils.kt").readText()
    val kotlinCodes = Regex("""-> (?:if \(.*\) )?"([A-Z_]+)"(?: else "([A-Z_]+)")?""")
      .findAll(kotlinSource)
      .flatMap { it.groupValues.drop(1) }
      .filter { it.isNotEmpty() }
      .toSortedSet()
    val tsUnion = File("../src/errors.ts").readText()
      .substringAfter("export type HealthConnectErrorCode =")
      .substringBefore(";")
    val tsCodes = Regex("'([A-Z_]+)'").findAll(tsUnion).map { it.groupValues[1] }.toSortedSet()
    assertTrue("found no codes in ExceptionsUtils.kt", kotlinCodes.size > 20)
    assertEquals("HealthConnectErrorCode in src/errors.ts must list every code ExceptionsUtils.kt returns", kotlinCodes, tsCodes)
  }

  @Test
  fun unmappedErrorsKeepTheirTypeBasedCode() {
    assertNull(codeForHealthConnectError(HealthConnectException.ERROR_UNKNOWN))
    val details = errorDetails(IllegalStateException("not from Health Connect"))
    assertEquals("SERVICE_UNAVAILABLE", details.code)
    assertNull(details.nativeErrorCode)
    assertEquals("java.lang.IllegalStateException", details.nativeExceptionType)
    assertEquals("not from Health Connect", details.nativeMessage)
  }
}
