package com.github.mahendrafebrian.nusamartkasir.model

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class CatalogRepository(context: Context) {

    private val apiClient = ApiClient(context)

    interface CategoriesCallback {
        fun onSuccess(categories: List<Category>)
        fun onError(message: String)
    }

    interface ProductsCallback {
        fun onSuccess(productPage: ProductPage)
        fun onError(message: String)
    }

    fun getCategories(callback: CategoriesCallback) {
        apiClient.request(
            method = "GET",
            endpoint = "/categories",
            requiresAuth = true,
            callback = object : ApiClient.ApiCallback {
                override fun onSuccess(responseBody: String) {
                    try {
                        val trimmed = responseBody.trim()
                        val jsonArray = if (trimmed.startsWith("[")) {
                            JSONArray(trimmed)
                        } else {
                            JSONObject(trimmed).optJSONArray("data") ?: JSONArray()
                        }

                        val categories = mutableListOf<Category>()
                        for (i in 0 until jsonArray.length()) {
                            val obj = jsonArray.getJSONObject(i)
                            categories.add(
                                Category(
                                    id = obj.getInt("id"),
                                    name = obj.getString("name")
                                )
                            )
                        }
                        callback.onSuccess(categories)
                    } catch (e: Exception) {
                        callback.onError("Failed to parse categories")
                    }
                }

                override fun onError(message: String, statusCode: Int) {
                    callback.onError(message)
                }
            }
        )
    }

    fun getProducts(
        search: String,
        categoryId: Int?,
        page: Int,
        size: Int = 10,
        callback: ProductsCallback
    ) {
        val encodedSearch = URLEncoder.encode(search.trim(), "UTF-8")
        val categoryParam = categoryId?.toString() ?: ""
        val endpoint = "/products?search=$encodedSearch&category_id=$categoryParam&page=$page&size=$size"

        apiClient.request(
            method = "GET",
            endpoint = endpoint,
            requiresAuth = true,
            callback = object : ApiClient.ApiCallback {
                override fun onSuccess(responseBody: String) {
                    try {
                        val root = JSONObject(responseBody)
                        val dataArray = root.optJSONArray("data") ?: JSONArray()
                        val products = mutableListOf<Product>()

                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.getJSONObject(i)
                            val rawImageUrl = if (item.isNull("image_url")) {
                                null
                            } else {
                                item.optString("image_url").takeIf { it.isNotBlank() }
                            }

                            products.add(
                                Product(
                                    id = item.optInt("id", 0),
                                    sku = item.optString("sku", ""),
                                    name = item.optString("name", ""),
                                    price = item.optDouble("price", item.optDouble("selling_price", 0.0)),
                                    stock = item.optInt("stock", 0),
                                    imageUrl = rawImageUrl,
                                    categoryId = item.optInt("category_id", 0)
                                )
                            )
                        }

                        val result = ProductPage(
                            data = products,
                            page = root.optInt("page", page),
                            size = root.optInt("size", size),
                            totalItems = root.optInt("total_items", products.size),
                            totalPages = root.optInt("total_pages", 1)
                        )
                        callback.onSuccess(result)
                    } catch (e: Exception) {
                        callback.onError("Failed to parse product catalog")
                    }
                }

                override fun onError(message: String, statusCode: Int) {
                    callback.onError(message)
                }
            }
        )
    }
}