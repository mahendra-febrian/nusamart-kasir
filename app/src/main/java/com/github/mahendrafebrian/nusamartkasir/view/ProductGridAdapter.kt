package com.github.mahendrafebrian.nusamartkasir.view

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.github.mahendrafebrian.nusamartkasir.R
import com.github.mahendrafebrian.nusamartkasir.model.Product
import java.text.NumberFormat
import java.util.Locale

class ProductGridAdapter(
    private val onProductClick: (Product) -> Unit
) : RecyclerView.Adapter<ProductGridAdapter.ProductViewHolder>() {

    private val items = mutableListOf<Product>()
    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID")).apply {
        maximumFractionDigits = 0
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setProducts(newProducts: List<Product>) {
        items.clear()
        items.addAll(newProducts)
        notifyDataSetChanged()
    }

    fun appendProducts(moreProducts: List<Product>) {
        if (moreProducts.isEmpty()) return
        val startPos = items.size
        items.addAll(moreProducts)
        notifyItemRangeInserted(startPos, moreProducts.size)
    }

    fun isEmpty(): Boolean = items.isEmpty()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardContent: LinearLayout = itemView.findViewById(R.id.cardContent)
        private val ivImage: ImageView = itemView.findViewById(R.id.ivProductImage)
        private val tvName: TextView = itemView.findViewById(R.id.tvProductName)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvProductPrice)
        private val tvStock: TextView = itemView.findViewById(R.id.tvProductStock)

        fun bind(product: Product) {
            tvName.text = product.name
            tvPrice.text = currencyFormat.format(product.price)

            ImageLoader.load(
                imageView = ivImage,
                url = product.imageUrl,
                placeholderResId = R.drawable.ic_product_placeholder
            )

            val isOutOfStock = product.stock <= 0
            if (isOutOfStock) {
                cardContent.alpha = 0.45f
                tvStock.text = "parent.context.getString(R.string.out_of_stock)"
                tvStock.setTextColor(Color.parseColor("#B91C1C"))
                itemView.isEnabled = false
                itemView.isClickable = false
                itemView.setOnClickListener(null)
            } else {
                cardContent.alpha = 1.0f
                tvStock.text = "Stock: ${product.stock}"
                tvStock.setTextColor(Color.parseColor("#64748B"))
                itemView.isEnabled = true
                itemView.isClickable = true
                itemView.setOnClickListener {
                    onProductClick(product)
                }
            }
        }
    }
}