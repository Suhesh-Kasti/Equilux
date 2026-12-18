package com.equilux.core.data.food

import com.equilux.core.domain.wellness.FoodNutrition
import com.equilux.core.domain.wellness.OpenFoodFactsMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class FoodProduct(
    val barcode: String,
    val name: String,
    val brand: String,
    val servingGrams: Double,
    val nutrition: FoodNutrition,
    val imageUrl: String?,
)

class OpenFoodFactsClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val cache = ConcurrentHashMap<String, CachedProduct>()

    suspend fun lookup(barcode: String): Result<FoodProduct?> =
        withContext(Dispatchers.IO) {
            val cached = cache[barcode]
            if (cached != null && System.currentTimeMillis() - cached.cachedAt < CACHE_TTL_MS) {
                return@withContext Result.success(cached.product)
            }
            runCatching {
                val encoded = URLEncoder.encode(barcode, "UTF-8")
                val fields = "code,product_name,brands,serving_quantity,nutriments,image_front_small_url"
                val url = URL("$BASE_URL/$encoded.json?fields=$fields")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "Equilux/1.0 (Android)")
                }
                try {
                    if (connection.responseCode != 200) return@runCatching null
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val product = parseProduct(body, barcode)
                    if (product != null) cache[barcode] = CachedProduct(product, System.currentTimeMillis())
                    product
                } finally {
                    connection.disconnect()
                }
            }
        }

    internal fun parseProduct(
        body: String,
        fallbackBarcode: String,
    ): FoodProduct? {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
        val status = root?.get("status")?.jsonPrimitive?.contentOrNull
        val obj = root?.get("product")?.jsonObject
        val name = obj
            ?.get("product_name")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() }
        val statusOk = status == null || status == "1"
        val usable = root != null && obj != null && name != null && statusOk
        if (!usable) return null
        val nutriments = mutableMapOf<String, Double>()
        obj["nutriments"]?.jsonObject?.forEach { (key, value) ->
            value.jsonPrimitive.doubleOrNull?.let { nutriments[key] = it }
        }
        val serving = obj["serving_quantity"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0 } ?: 100.0
        return FoodProduct(
            barcode = obj["code"]?.jsonPrimitive?.contentOrNull ?: fallbackBarcode,
            name = name,
            brand = obj["brands"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            servingGrams = serving,
            nutrition = OpenFoodFactsMapper.map(nutriments),
            imageUrl = obj["image_front_small_url"]?.jsonPrimitive?.contentOrNull,
        )
    }

    private data class CachedProduct(
        val product: FoodProduct,
        val cachedAt: Long,
    )

    private companion object {
        const val BASE_URL = "https://world.openfoodfacts.org/api/v2/product"
        const val CACHE_TTL_MS = 30L * 24 * 60 * 60 * 1000
    }
}
