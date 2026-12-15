package com.cbruegg.mensaupb.util

import android.content.Context
import android.os.Build
import com.cbruegg.mensaupb.R
import com.cbruegg.mensaupb.api.JsonNutritionalValues
import com.cbruegg.mensaupb.api.hasMeaningfulNutritionValue
import com.cbruegg.mensaupb.api.parseNutritionalValuesStorageText

/**
 * Build the localized display text for the nutritional values stored in the
 * database. If the stored text is structured JSON, the individual values are
 * rendered with localized labels and localized number formatting; otherwise
 * (legacy rows that only contain the German "all" string) the raw text is
 * displayed unchanged.
 */
fun localizeNutritionalValuesText(context: Context, stored: String?): String? {
    if (stored.isNullOrBlank()) return null
    val parsed = parseNutritionalValuesStorageText(stored)
    return when {
        parsed != null && parsed.hasStructuredValues -> context.renderStructuredNutritionalValues(parsed)
        parsed != null -> parsed.all?.takeIf { it.hasMeaningfulNutritionValue() }
        else -> stored.trim()
    }
}

private fun Context.renderStructuredNutritionalValues(values: JsonNutritionalValues): String {
    val isGerman = currentLocale().language == "de"
    fun line(labelRes: Int, value: String?) =
        value
            ?.takeIf { it.hasMeaningfulNutritionValue() }
            ?.let { "${getString(labelRes)}: ${formatNutritionValue(it, isGerman)}" }

    return listOf(
        R.string.nutrition_energy to values.calorificValue,
        R.string.nutrition_fat to values.fat,
        R.string.nutrition_saturated_fat to values.saturatedFat,
        R.string.nutrition_carbohydrates to values.carbohydrates,
        R.string.nutrition_sugar to values.sugar,
        R.string.nutrition_protein to values.protein,
        R.string.nutrition_salt to values.salt
    ).mapNotNull { (labelRes, value) -> line(labelRes, value) }
        .joinToString("\n")
}

private fun Context.currentLocale() =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        resources.configuration.locales[0]
    } else {
        @Suppress("DEPRECATION")
        resources.configuration.locale
    }

/**
 * Normalize a value from the API for display: ensure a space between number
 * and unit ("2,9g" -> "2,9 g") and use the locale's decimal separator
 * ("2,9 g" -> "2.9 g" in English).
 */
private fun formatNutritionValue(raw: String, german: Boolean): String {
    val normalized = raw.trim().replace(Regex("(\\d)\\s*(kJ|kcal|g)\\b"), "$1 $2")
    return if (german) normalized else normalized.replace(Regex("(\\d),(\\d)"), "$1.$2")
}
