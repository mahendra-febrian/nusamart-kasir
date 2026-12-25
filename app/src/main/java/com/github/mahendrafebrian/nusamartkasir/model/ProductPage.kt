package com.github.mahendrafebrian.nusamartkasir.model

data class ProductPage(
    val data: List<Product>,
    val page: Int,
    val size: Int,
    val totalItems: Int,
    val totalPages: Int
)