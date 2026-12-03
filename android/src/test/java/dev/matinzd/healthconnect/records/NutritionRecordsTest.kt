package dev.matinzd.healthconnect.records

import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import com.facebook.react.bridge.JavaOnlyMap
import dev.matinzd.healthconnect.utils.energyToJsMap
import dev.matinzd.healthconnect.utils.massToJsMap
import dev.matinzd.healthconnect.utils.volumeToJsMap
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionRecordsTest {
  // Copied from the e40b320 adapter: every mass nutrient key, read side and aggregate side.
  private val massNutrients = listOf(
    "biotin", "caffeine", "calcium", "chloride", "cholesterol", "chromium", "copper", "dietaryFiber",
    "folate", "folicAcid", "iodine", "iron", "magnesium", "manganese", "molybdenum", "monounsaturatedFat",
    "niacin", "pantothenicAcid", "phosphorus", "polyunsaturatedFat", "potassium", "protein", "riboflavin",
    "saturatedFat", "selenium", "sodium", "sugar", "thiamin", "totalCarbohydrate", "totalFat", "transFat",
    "unsaturatedFat", "vitaminA", "vitaminB12", "vitaminB6", "vitaminC", "vitaminD", "vitaminE", "vitaminK",
    "zinc",
  )
  private val massAggregates = listOf(
    "BIOTIN_TOTAL", "CAFFEINE_TOTAL", "CALCIUM_TOTAL", "CHLORIDE_TOTAL", "CHOLESTEROL_TOTAL", "CHROMIUM_TOTAL",
    "COPPER_TOTAL", "DIETARY_FIBER_TOTAL", "FOLATE_TOTAL", "FOLIC_ACID_TOTAL", "IODINE_TOTAL", "IRON_TOTAL",
    "MAGNESIUM_TOTAL", "MANGANESE_TOTAL", "MOLYBDENUM_TOTAL", "MONOUNSATURATED_FAT_TOTAL", "NIACIN_TOTAL",
    "PANTOTHENIC_ACID_TOTAL", "PHOSPHORUS_TOTAL", "POLYUNSATURATED_FAT_TOTAL", "POTASSIUM_TOTAL", "PROTEIN_TOTAL",
    "RIBOFLAVIN_TOTAL", "SATURATED_FAT_TOTAL", "SELENIUM_TOTAL", "SODIUM_TOTAL", "SUGAR_TOTAL", "THIAMIN_TOTAL",
    "TOTAL_CARBOHYDRATE_TOTAL", "TOTAL_FAT_TOTAL", "ZINC_TOTAL", "VITAMIN_A_TOTAL", "VITAMIN_B12_TOTAL",
    "VITAMIN_B6_TOTAL", "VITAMIN_C_TOTAL", "VITAMIN_D_TOTAL", "VITAMIN_E_TOTAL", "VITAMIN_K_TOTAL",
  )

  @Test
  fun nutritionWrite() {
    val parsed = ReactNutritionRecord().writeOne(
      "startTime", testTime.toString(),
      "endTime", testEndTime.toString(),
      "protein", JavaOnlyMap.of("value", 30.0, "unit", "grams"),
      "vitaminC", JavaOnlyMap.of("value", 60.0, "unit", "milligrams"),
      "energy", JavaOnlyMap.of("value", 500.0, "unit", "kilocalories"),
      "name", "Lunch",
      "mealType", MealType.MEAL_TYPE_LUNCH,
    )

    assertEquals(
      NutritionRecord(
        startTime = testTime,
        startZoneOffset = null,
        endTime = testEndTime,
        endZoneOffset = null,
        metadata = defaultWriteMetadata,
        protein = Mass.grams(30.0),
        vitaminC = Mass.milligrams(60.0),
        energy = Energy.kilocalories(500.0),
        name = "Lunch",
        mealType = MealType.MEAL_TYPE_LUNCH,
      ),
      parsed,
    )
  }

  @Test
  fun nutritionReadShape() {
    val record = NutritionRecord(
      startTime = testTime,
      startZoneOffset = testZoneOffset,
      endTime = testEndTime,
      endZoneOffset = null,
      metadata = testMetadata,
      protein = Mass.grams(30.0),
      energy = Energy.kilocalories(500.0),
      mealType = MealType.MEAL_TYPE_LUNCH,
    )

    // Missing nutrients are zero-filled unit maps, not null. A missing name stays as a null value.
    val expected = mapOf(
      "startTime" to testTime.toString(),
      "endTime" to testEndTime.toString(),
      "startZoneOffset" to testZoneOffsetMap,
      "endZoneOffset" to null,
    ) + massNutrients.associateWith { zeroMassMap } + mapOf(
      "protein" to massToJsMap(Mass.grams(30.0)),
      "energy" to energyToJsMap(Energy.kilocalories(500.0)),
      "energyFromFat" to zeroEnergyMap,
      "name" to null,
      "mealType" to MealType.MEAL_TYPE_LUNCH,
      "metadata" to expectedMetadataMap,
    )

    assertEquals(expected, ReactNutritionRecord().parseRecord(record))
  }

  @Test
  fun nutritionAggregation() {
    val adapter = ReactNutritionRecord()

    assertEquals(
      massAggregates.associateWith { zeroMassMap } + mapOf(
        "ENERGY_TOTAL" to zeroEnergyMap,
        "ENERGY_FROM_FAT_TOTAL" to zeroEnergyMap,
        "dataOrigins" to testDataOrigins,
      ),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
    // The metric set is long; check that requests build from it and that its size did not change.
    assertAggregateRequests(adapter, adapter.aggregateMetrics)
    assertEquals(40, adapter.aggregateMetrics.size)
  }

  @Test
  fun hydration() {
    val adapter = ReactHydrationRecord()

    assertEquals(
      HydrationRecord(testTime, null, testEndTime, null, Volume.milliliters(500.0), defaultWriteMetadata),
      adapter.writeOne(
        "startTime", testTime.toString(),
        "endTime", testEndTime.toString(),
        "volume", JavaOnlyMap.of("value", 500.0, "unit", "milliliters"),
      ),
    )
    assertEquals(
      mapOf(
        "startTime" to testTime.toString(),
        "endTime" to testEndTime.toString(),
        "startZoneOffset" to testZoneOffsetMap,
        "endZoneOffset" to null,
        "volume" to volumeToJsMap(Volume.liters(0.5)),
        "metadata" to expectedMetadataMap,
      ),
      adapter.parseRecord(HydrationRecord(testTime, testZoneOffset, testEndTime, null, Volume.liters(0.5), testMetadata)),
    )
    assertAggregateRequests(adapter, setOf(HydrationRecord.VOLUME_TOTAL))
    assertEquals(
      mapOf("VOLUME_TOTAL" to zeroVolumeMap, "dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )
  }
}
