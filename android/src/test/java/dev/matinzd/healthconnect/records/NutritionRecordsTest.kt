package dev.matinzd.healthconnect.records

import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import com.facebook.react.bridge.JavaOnlyMap
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionRecordsTest {
  // Copied from the e40b320 adapter: every mass nutrient key on the read side.
  private val massNutrients = listOf(
    "biotin", "caffeine", "calcium", "chloride", "cholesterol", "chromium", "copper", "dietaryFiber",
    "folate", "folicAcid", "iodine", "iron", "magnesium", "manganese", "molybdenum", "monounsaturatedFat",
    "niacin", "pantothenicAcid", "phosphorus", "polyunsaturatedFat", "potassium", "protein", "riboflavin",
    "saturatedFat", "selenium", "sodium", "sugar", "thiamin", "totalCarbohydrate", "totalFat", "transFat",
    "unsaturatedFat", "vitaminA", "vitaminB12", "vitaminB6", "vitaminC", "vitaminD", "vitaminE", "vitaminK",
    "zinc",
  )
  // The SDK mass metrics the adapter requests, by result key. The SDK also has TRANS_FAT_TOTAL and
  // UNSATURATED_FAT_TOTAL; the adapter does not request them (a known gap, tracked by the parity check).
  private val massAggregates: Map<String, AggregateMetric<Mass>> = mapOf(
    "BIOTIN_TOTAL" to NutritionRecord.BIOTIN_TOTAL,
    "CAFFEINE_TOTAL" to NutritionRecord.CAFFEINE_TOTAL,
    "CALCIUM_TOTAL" to NutritionRecord.CALCIUM_TOTAL,
    "CHLORIDE_TOTAL" to NutritionRecord.CHLORIDE_TOTAL,
    "CHOLESTEROL_TOTAL" to NutritionRecord.CHOLESTEROL_TOTAL,
    "CHROMIUM_TOTAL" to NutritionRecord.CHROMIUM_TOTAL,
    "COPPER_TOTAL" to NutritionRecord.COPPER_TOTAL,
    "DIETARY_FIBER_TOTAL" to NutritionRecord.DIETARY_FIBER_TOTAL,
    "FOLATE_TOTAL" to NutritionRecord.FOLATE_TOTAL,
    "FOLIC_ACID_TOTAL" to NutritionRecord.FOLIC_ACID_TOTAL,
    "IODINE_TOTAL" to NutritionRecord.IODINE_TOTAL,
    "IRON_TOTAL" to NutritionRecord.IRON_TOTAL,
    "MAGNESIUM_TOTAL" to NutritionRecord.MAGNESIUM_TOTAL,
    "MANGANESE_TOTAL" to NutritionRecord.MANGANESE_TOTAL,
    "MOLYBDENUM_TOTAL" to NutritionRecord.MOLYBDENUM_TOTAL,
    "MONOUNSATURATED_FAT_TOTAL" to NutritionRecord.MONOUNSATURATED_FAT_TOTAL,
    "NIACIN_TOTAL" to NutritionRecord.NIACIN_TOTAL,
    "PANTOTHENIC_ACID_TOTAL" to NutritionRecord.PANTOTHENIC_ACID_TOTAL,
    "PHOSPHORUS_TOTAL" to NutritionRecord.PHOSPHORUS_TOTAL,
    "POLYUNSATURATED_FAT_TOTAL" to NutritionRecord.POLYUNSATURATED_FAT_TOTAL,
    "POTASSIUM_TOTAL" to NutritionRecord.POTASSIUM_TOTAL,
    "PROTEIN_TOTAL" to NutritionRecord.PROTEIN_TOTAL,
    "RIBOFLAVIN_TOTAL" to NutritionRecord.RIBOFLAVIN_TOTAL,
    "SATURATED_FAT_TOTAL" to NutritionRecord.SATURATED_FAT_TOTAL,
    "SELENIUM_TOTAL" to NutritionRecord.SELENIUM_TOTAL,
    "SODIUM_TOTAL" to NutritionRecord.SODIUM_TOTAL,
    "SUGAR_TOTAL" to NutritionRecord.SUGAR_TOTAL,
    "THIAMIN_TOTAL" to NutritionRecord.THIAMIN_TOTAL,
    "TOTAL_CARBOHYDRATE_TOTAL" to NutritionRecord.TOTAL_CARBOHYDRATE_TOTAL,
    "TOTAL_FAT_TOTAL" to NutritionRecord.TOTAL_FAT_TOTAL,
    "ZINC_TOTAL" to NutritionRecord.ZINC_TOTAL,
    "VITAMIN_A_TOTAL" to NutritionRecord.VITAMIN_A_TOTAL,
    "VITAMIN_B12_TOTAL" to NutritionRecord.VITAMIN_B12_TOTAL,
    "VITAMIN_B6_TOTAL" to NutritionRecord.VITAMIN_B6_TOTAL,
    "VITAMIN_C_TOTAL" to NutritionRecord.VITAMIN_C_TOTAL,
    "VITAMIN_D_TOTAL" to NutritionRecord.VITAMIN_D_TOTAL,
    "VITAMIN_E_TOTAL" to NutritionRecord.VITAMIN_E_TOTAL,
    "VITAMIN_K_TOTAL" to NutritionRecord.VITAMIN_K_TOTAL,
  )
  private val energyAggregates: Map<String, AggregateMetric<Energy>> = mapOf(
    "ENERGY_TOTAL" to NutritionRecord.ENERGY_TOTAL,
    "ENERGY_FROM_FAT_TOTAL" to NutritionRecord.ENERGY_FROM_FAT_TOTAL,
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
      "protein" to mapOf(
        "inGrams" to 30.0, "inKilograms" to 0.03, "inMilligrams" to 30000.0,
        "inMicrograms" to 3.0E7, "inOunces" to 1.058218975136087, "inPounds" to 0.06613867865546327,
      ),
      "energy" to mapOf(
        "inCalories" to 500000.0, "inJoules" to 2092000.0003296991,
        "inKilocalories" to 500.0, "inKilojoules" to 2092.000000329699,
      ),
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

    assertAggregateRequests(adapter, (massAggregates.values + energyAggregates.values).toSet())
    assertEquals(
      massAggregates.mapValues { zeroMassMap } + energyAggregates.mapValues { zeroEnergyMap } +
        mapOf("dataOrigins" to testDataOrigins),
      adapter.parseAggregationResult(emptyAggregationResult),
    )

    // Give each metric a different value, so a key that reads the wrong metric gets the wrong value.
    val metrics = massAggregates + energyAggregates
    val values = metrics.keys.withIndex().associate { (index, key) -> key to (index + 1).toDouble() }
    val result = adapter.parseAggregationResult(
      AggregationResult(
        emptyMap(),
        metrics.entries.associate { (key, metric) -> metric.metricKey to values.getValue(key) },
        setOf(DataOrigin("com.example.app")),
      )
    )

    assertEquals(metrics.keys + "dataOrigins", result.keys)
    massAggregates.keys.forEach { assertEquals(it, values[it], (result[it] as Map<*, *>)["inGrams"]) }
    energyAggregates.keys.forEach { assertEquals(it, values[it], (result[it] as Map<*, *>)["inKilocalories"]) }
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
        "volume" to mapOf("inLiters" to 0.5, "inFluidOuncesUs" to 16.90701110080535, "inMilliliters" to 500.0),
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
