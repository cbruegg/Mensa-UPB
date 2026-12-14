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
}
