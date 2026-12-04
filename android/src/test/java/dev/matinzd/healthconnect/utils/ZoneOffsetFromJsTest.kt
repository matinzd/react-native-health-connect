package dev.matinzd.healthconnect.utils

import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.ZoneOffset

class ZoneOffsetFromJsTest {
  private fun record(offset: Any?) = JavaOnlyMap.of("zoneOffset", offset)

  @Test
  fun missingOrNullIsNull() {
    assertNull(JavaOnlyMap().getZoneOffset("zoneOffset"))
    assertNull(record(null).getZoneOffset("zoneOffset"))
  }

  @Test
  fun readsTheShapeThatTheReadSideReturns() {
    val offset = ZoneOffset.ofHours(9)
    val js = zoneOffsetToJsMap(offset)!!

    assertEquals(
      offset,
      record(JavaOnlyMap.of("id", js["id"], "totalSeconds", js["totalSeconds"])).getZoneOffset("zoneOffset"),
    )
    // JS numbers reach native code as doubles.
    assertEquals(
      ZoneOffset.ofHoursMinutes(-3, -30),
      record(JavaOnlyMap.of("id", "-03:30", "totalSeconds", -12600.0)).getZoneOffset("zoneOffset"),
    )
  }

  @Test
  fun totalSecondsWinsOverId() {
    assertEquals(
      ZoneOffset.ofHours(2),
      record(JavaOnlyMap.of("id", "+09:00", "totalSeconds", 7200.0)).getZoneOffset("zoneOffset"),
    )
  }

  @Test
  fun usesIdWhenTotalSecondsIsMissing() {
    assertEquals(ZoneOffset.ofHours(9), record(JavaOnlyMap.of("id", "+09:00")).getZoneOffset("zoneOffset"))
    assertEquals(ZoneOffset.UTC, record(JavaOnlyMap.of("id", "Z")).getZoneOffset("zoneOffset"))
  }

  @Test
  fun rejectsAnInvalidOffset() {
    assertThrows(IllegalArgumentException::class.java) {
      record(JavaOnlyMap.of("totalSeconds", 20 * 3600.0)).getZoneOffset("zoneOffset")
    }
    assertThrows(IllegalArgumentException::class.java) {
      record(JavaOnlyMap.of("id", "Europe/Stockholm")).getZoneOffset("zoneOffset")
    }
    assertThrows(IllegalArgumentException::class.java) {
      record(JavaOnlyMap()).getZoneOffset("zoneOffset")
    }
  }
}
