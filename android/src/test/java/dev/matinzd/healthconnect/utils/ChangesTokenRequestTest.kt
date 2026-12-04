package dev.matinzd.healthconnect.utils

import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.ChangesTokenRequest
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test

class ChangesTokenRequestTest {
  private fun expected(vararg origins: String) = ChangesTokenRequest(
    recordTypes = setOf(StepsRecord::class),
    dataOriginFilters = origins.map { DataOrigin(it) }.toSet(),
  )

  @Test
  fun readsDocumentedDataOriginFilter() {
    // GetChangesRequest in src/types/changes.types.ts and the docs use `dataOriginFilter`.
    assertEquals(
      expected("com.example.app"),
      convertChangesTokenRequestOptionsFromJS(
        JavaOnlyMap.of(
          "recordTypes", JavaOnlyArray.of("Steps"),
          "dataOriginFilter", JavaOnlyArray.of("com.example.app"),
        )
      ),
    )
  }

  @Test
  fun stillReadsLegacyDataOriginFilters() {
    assertEquals(
      expected("com.example.app"),
      convertChangesTokenRequestOptionsFromJS(
        JavaOnlyMap.of(
          "recordTypes", JavaOnlyArray.of("Steps"),
          "dataOriginFilters", JavaOnlyArray.of("com.example.app"),
        )
      ),
    )
  }

  @Test
  fun noFilterMeansAllOrigins() {
    assertEquals(
      expected(),
      convertChangesTokenRequestOptionsFromJS(JavaOnlyMap.of("recordTypes", JavaOnlyArray.of("Steps"))),
    )
  }
}
