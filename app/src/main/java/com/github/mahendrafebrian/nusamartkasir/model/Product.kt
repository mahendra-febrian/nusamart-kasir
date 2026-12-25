package com.github.mahendrafebrian.nusamartkasir.model

data class Product(
    val id: Int,
    val sku: String,
    val name: String,
    val price: Double,
    val stock: Int,
    val imageUrl: String?,
    val categoryId: Int
)