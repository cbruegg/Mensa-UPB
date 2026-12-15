package com.cbruegg.mensaupb.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import java.util.Date

data class Restaurant(
    val id: String,
    val name: String,
    val location: String,
    val isActive: Boolean
)

enum class Badge(private val id: String) {
    VEGAN("vegan"),
    VEGETARIAN("vegetarian"),
    NONFAT("nonfat"),
    LACTOSE_FREE("lactose-free");

    companion object {
        fun findById(id: String): Badge? = values().firstOrNull { it.id == id }
    }
}

enum class PriceType {
    @Json(name = "weighted")
    WEIGHTED,

    @Json(name = "fixed")
    FIXED
}

data class JsonDish(
    @Json(name = "date") val date: Date,
    @Json(name = "name_de") val nameDE: String,
    @Json(name = "name_en") val nameEN: String,
    @Json(name = "description_de") val descriptionDE: String?,
    @Json(name = "description_en") val descriptionEN: String?,
    @Json(name = "category") val category: String,
    @Json(name = "category_de") val categoryDE: String,
    @Json(name = "category_en") val categoryEN: String,
    @Json(name = "subcategory_de") val subcategoryDE: String,
    @Json(name = "subcategory_en") val subcategoryEN: String,
    @Json(name = "priceStudents") val studentPrice: Double,
    @Json(name = "priceWorkers") val workerPrice: Double,
    @Json(name = "priceGuests") val guestPrice: Double,
    @Json(name = "allergens") val allergens: List<String>,
    @Json(name = "order_info") val orderInfo: Int,
    @Json(name = "badges") val badgesStrings: List<String>?,
    @Json(name = "restaurant") val restaurantId: String,
    @Json(name = "pricetype") val priceType: PriceType,
    @Json(name = "image") val imageUrl: String?,
    @Json(name = "thumbnail") val thumbnailImageUrl: String?,
    @Json(name = "nutritional_values") val nutritionalValues: JsonNutritionalValues?
) {
    @delegate:Transient
    val badges by lazy { badgesStrings?.mapNotNull { Badge.findById(it) } ?: emptyList() }
}

/**
 * The Studierendenwerk API has returned nutritional values both as a raw string
 * and as an object of the form {"all": "...", "fat": "2,9g", ...};
 * [NutritionalValuesAdapter] accepts either.
 */
data class JsonNutritionalValues(
    val all: String?,
    val calorificValue: String? = null,
    val fat: String? = null,
    val saturatedFat: String? = null,
    val carbohydrates: String? = null,
    val sugar: String? = null,
    val protein: String? = null,
    val salt: String? = null
) {
    /**
     * Whether the individual fields carry usable values; if they do,
     * the values can be displayed with localized labels instead of the
     * German-only "all" string.
     */
    val hasStructuredValues: Boolean
        get() = listOf(calorificValue, fat, saturatedFat, carbohydrates, sugar, protein, salt)
            .any { it.hasMeaningfulNutritionValue() }
}

/**
 * Whether the value carries displayable data. Observed in live data: the API
 * sends "-" as a placeholder for missing values (e.g. a dish whose individual
 * fields were all empty strings and whose "all" was "-") and empty strings
 * during a past outage; both mean "nothing to display".
 */
internal fun String?.hasMeaningfulNutritionValue() = !isNullOrBlank() && trim() != "-"

/**
 * Serialize the nutritional values for storage in the database as JSON,
 * or null if there is nothing to display.
 */
fun JsonNutritionalValues.toNutritionalValuesStorageText(): String? {
    if (!hasStructuredValues && !all.hasMeaningfulNutritionValue()) return null
    return NutritionalValuesAdapter().toJson(this)
}

/**
 * Parse a nutritional values storage string. Returns null if the string is not
 * JSON, i.e. if it is a legacy raw "all" text from an older cache row.
 */
fun parseNutritionalValuesStorageText(stored: String): JsonNutritionalValues? =
    stored.trim()
        .takeIf { it.startsWith("{") }
        ?.let { runCatching { NutritionalValuesAdapter().fromJson(it) }.getOrNull() }

class NutritionalValuesAdapter : JsonAdapter<JsonNutritionalValues>() {

    override fun fromJson(reader: JsonReader): JsonNutritionalValues? =
        when (val value = reader.readJsonValue()) {
            is String -> JsonNutritionalValues(all = value)
            is Map<*, *> -> JsonNutritionalValues(
                all = value["all"] as? String,
                calorificValue = value["calorific_value"] as? String,
                fat = value["fat"] as? String,
                saturatedFat = value["saturated_fat"] as? String,
                carbohydrates = value["carbohydrates"] as? String,
                sugar = value["sugar"] as? String,
                protein = value["protein"] as? String,
                salt = value["salt"] as? String
            )
            else -> null
        }

    override fun toJson(writer: JsonWriter, value: JsonNutritionalValues?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        value.all?.let { writer.name("all").value(it) }
        value.calorificValue?.let { writer.name("calorific_value").value(it) }
        value.fat?.let { writer.name("fat").value(it) }
        value.saturatedFat?.let { writer.name("saturated_fat").value(it) }
        value.carbohydrates?.let { writer.name("carbohydrates").value(it) }
        value.sugar?.let { writer.name("sugar").value(it) }
        value.protein?.let { writer.name("protein").value(it) }
        value.salt?.let { writer.name("salt").value(it) }
        writer.endObject()
    }
}
