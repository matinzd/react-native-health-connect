package dev.matinzd.healthconnect.utils

import com.facebook.react.bridge.JavaOnlyMap
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.WritableMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Records the code that [rejectWithException] passes to JS. */
private class RecordingPromise : Promise {
  var code: String? = null

  override fun reject(code: String?, message: String?, throwable: Throwable?) {
    this.code = code
  }

  override fun resolve(value: Any?) = error("unexpected resolve")
  override fun reject(code: String?, message: String?) = error("unexpected")
  override fun reject(code: String?, throwable: Throwable?) = error("unexpected")
  override fun reject(throwable: Throwable) = error("unexpected")
  override fun reject(throwable: Throwable, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, throwable: Throwable?, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, message: String?, userInfo: WritableMap) = error("unexpected")
  override fun reject(code: String?, message: String?, throwable: Throwable?, userInfo: WritableMap?) =
    error("unexpected")
  @Deprecated("Prefer passing a module-specific error code to JS.")
  override fun reject(message: String) = error("unexpected")
}

private fun codeFor(exception: Exception): String? =
  RecordingPromise().apply { rejectWithException(exception) }.code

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
}
