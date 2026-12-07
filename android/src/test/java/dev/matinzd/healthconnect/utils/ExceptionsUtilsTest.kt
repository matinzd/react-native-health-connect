package dev.matinzd.healthconnect.utils

import android.health.connect.HealthConnectException
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private fun codeFor(exception: Exception): String = errorDetails(exception).code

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
    // Android 13 and below: a RemoteException with the Health Connect app's message.
    assertTrue(
      isRateLimitMessage(
        "Request rejected. Rate limited request quota has been exceeded. " +
          "Please wait until quota has replenished before making further requests.",
      ),
    )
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
