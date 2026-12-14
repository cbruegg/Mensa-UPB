package com.cbruegg.mensaupb.downloader

import com.cbruegg.mensaupb.api.JsonNutritionalValues
import com.cbruegg.mensaupb.api.NutritionalValuesAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.adapters.Rfc3339DateJsonAdapter
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.*


object MoshiProvider {
    val moshi: Moshi = Moshi.Builder()
        .add(Date::class.java, Rfc3339DateJsonAdapter())
        .add(JsonNutritionalValues::class.java, NutritionalValuesAdapter())
        .add(KotlinJsonAdapterFactory())
        .build()
}