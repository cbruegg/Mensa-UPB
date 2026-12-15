package com.cbruegg.mensaupb.api

import com.cbruegg.mensaupb.downloader.MoshiProvider
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonDishParsingTest {

    private val adapter = MoshiProvider.moshi.adapter<List<JsonDish>>(
        Types.newParameterizedType(List::class.java, JsonDish::class.java)
    )

    private fun dishJson(nutritionalValues: String) = """
        {
            "date": "2026-12-14",
            "name_de": "Salat", "name_en": "Salad",
            "description_de": "", "description_en": "",
            "category": "dish", "category_de": "Essen", "category_en": "Dish",
            "subcategory_de": "", "subcategory_en": "",
            "priceStudents": 1.0, "priceWorkers": 2.0, "priceGuests": 3.0,
            "allergens": ["1"], "order_info": 1,
            "badges": ["vegan"],
            "restaurant": "mensa-academica-paderborn",
            "pricetype": "fixed",
            "image": null, "thumbnail": null,
            "nutritional_values": $nutritionalValues
        }
    """

    @Test
    fun `parses nutritional values in either shape`() {
        val dishes = adapter.fromJson(
            "[" +
                dishJson("\"Brennwert: 100 kcal\"") + "," +
                dishJson("""{"all": "Brennwert: 200 kcal"}""") + "," +
                dishJson("""{"all": null}""") + "," +
                dishJson("null") +
                "]"
        )!!

        assertEquals("Brennwert: 100 kcal", dishes[0].nutritionalValues?.all)
        assertEquals("Brennwert: 200 kcal", dishes[1].nutritionalValues?.all)
        assertNull(dishes[2].nutritionalValues?.all)
        assertNull(dishes[3].nutritionalValues)
    }

    @Test
    fun `parses individual nutritional value fields`() {
        val dishes = adapter.fromJson(
            "[" + dishJson(
                """
                {
                    "all": "Brennwert=384 kJ (92 kcal), Fett=2,9g",
                    "calorific_value": "384 kJ (92 kcal)",
                    "fat": "2,9g",
                    "saturated_fat": "0,7g",
                    "carbohydrates": "12,5g",
                    "sugar": "2,9g",
                    "protein": "3,1g",
                    "salt": "0,6g"
                }
                """.trimIndent()
            ) + "]"
        )!!

        val values = dishes[0].nutritionalValues!!
        assertEquals("384 kJ (92 kcal)", values.calorificValue)
        assertEquals("2,9g", values.fat)
        assertEquals("0,7g", values.saturatedFat)
        assertEquals("12,5g", values.carbohydrates)
        assertEquals("2,9g", values.sugar)
        assertEquals("3,1g", values.protein)
        assertEquals("0,6g", values.salt)
        assert(values.hasStructuredValues)
    }

    @Test
    fun `storage text round-trips structured values and rejects empty ones`() {
        val values = JsonNutritionalValues(
            all = "Brennwert=384 kJ (92 kcal), Fett=2,9g",
            calorificValue = "384 kJ (92 kcal)",
            fat = "2,9g",
            salt = "0,6g"
        )
        val storageText = values.toNutritionalValuesStorageText()!!

        val restored = parseNutritionalValuesStorageText(storageText)!!
        assertEquals("384 kJ (92 kcal)", restored.calorificValue)
        assertEquals("2,9g", restored.fat)
        assertEquals("0,6g", restored.salt)
        assert(restored.hasStructuredValues)

        // No usable values -> nothing is stored
        assertNull(
            JsonNutritionalValues(all = "-", calorificValue = "", fat = " ")
                .toNutritionalValuesStorageText()
        )
        assertNull(JsonNutritionalValues(all = null).toNutritionalValuesStorageText())

        // Legacy raw text is not JSON -> falls back to raw display
        assertNull(parseNutritionalValuesStorageText("Brennwert=384 kJ (92 kcal), Fett=2,9g"))
    }
}
