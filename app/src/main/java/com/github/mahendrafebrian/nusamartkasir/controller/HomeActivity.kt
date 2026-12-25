package com.github.mahendrafebrian.nusamartkasir.controller

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.github.mahendrafebrian.nusamartkasir.R
import com.github.mahendrafebrian.nusamartkasir.model.CatalogRepository
import com.github.mahendrafebrian.nusamartkasir.model.Category
import com.github.mahendrafebrian.nusamartkasir.model.Product
import com.github.mahendrafebrian.nusamartkasir.model.ProductPage
import com.github.mahendrafebrian.nusamartkasir.model.SessionManager
import com.github.mahendrafebrian.nusamartkasir.view.ProductGridAdapter

class HomeActivity : AppCompatActivity() {

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 500L
        private const val PAGE_SIZE = 10
        private const val GRID_COLUMNS = 2
    }

    private lateinit var sessionManager: SessionManager
    private lateinit var catalogRepository: CatalogRepository
    private lateinit var productAdapter: ProductGridAdapter

    private lateinit var tvCashierInfo: TextView
    private lateinit var tvCartBadge: TextView
    private lateinit var etSearch: EditText
    private lateinit var chipGroupCategories: ChipGroup
    private lateinit var rvProducts: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var progressInitial: ProgressBar
    private lateinit var progressLoadMore: ProgressBar

    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    private var currentSearch: String = ""
    private var selectedCategoryId: Int? = null
    private var currentPage: Int = 1
    private var totalPages: Int = 1
    private var isLoading: Boolean = false

    // Tracks cart quantities per product ID (prevents exceeding available stock)
    private val cartQuantities = mutableMapOf<Int, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_home)

        sessionManager = SessionManager(this)
        catalogRepository = CatalogRepository(this)

        bindViews()
        setupCashierHeader()
        setupRecyclerView()
        setupSearchDebounce()

        loadCategories()
        fetchProducts(reset = true)
    }

    private fun bindViews() {
        tvCashierInfo = findViewById(R.id.tvCashierInfo)
        tvCartBadge = findViewById(R.id.tvCartBadge)
        etSearch = findViewById(R.id.etSearch)
        chipGroupCategories = findViewById(R.id.chipGroupCategories)
        rvProducts = findViewById(R.id.rvProducts)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        progressInitial = findViewById(R.id.progressInitial)
        progressLoadMore = findViewById(R.id.progressLoadMore)
    }

    private fun setupCashierHeader() {
        val user = sessionManager.getUser()
        tvCashierInfo.text = if (user != null) {
            "${user.fullName} • ${user.branch}"
        } else {
            "Cashier Session"
        }
    }

    private fun setupRecyclerView() {
        productAdapter = ProductGridAdapter { product ->
            addProductToCart(product)
        }

        val gridLayoutManager = GridLayoutManager(this, GRID_COLUMNS)
        rvProducts.layoutManager = gridLayoutManager
        rvProducts.adapter = productAdapter

        // Infinite scroll listener
        rvProducts.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0) return

                val visibleItemCount = gridLayoutManager.childCount
                val totalItemCount = gridLayoutManager.itemCount
                val firstVisibleItemPosition = gridLayoutManager.findFirstVisibleItemPosition()

                if (!isLoading && currentPage < totalPages) {
                    if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount - 2 &&
                        firstVisibleItemPosition >= 0
                    ) {
                        fetchProducts(reset = false)
                    }
                }
            }
        })
    }

    private fun setupSearchDebounce() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit

            override fun afterTextChanged(s: Editable?) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                val query = s?.toString()?.trim().orEmpty()

                val runnable = Runnable {
                    if (query != currentSearch) {
                        currentSearch = query
                        fetchProducts(reset = true)
                    }
                }
                searchRunnable = runnable
                searchHandler.postDelayed(runnable, SEARCH_DEBOUNCE_MS)
            }
        })
    }

    private fun loadCategories() {
        populateCategoryChips(emptyList())

        catalogRepository.getCategories(object : CatalogRepository.CategoriesCallback {
            override fun onSuccess(categories: List<Category>) {
                populateCategoryChips(categories)
            }

            override fun onError(message: String) {
                Toast.makeText(this@HomeActivity, message, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun populateCategoryChips(categories: List<Category>) {
        chipGroupCategories.setOnCheckedChangeListener(null)
        chipGroupCategories.removeAllViews()

        val allChip = createCategoryChip(id = View.generateViewId(), label = "All", categoryId = null)
        chipGroupCategories.addView(allChip)
        allChip.isChecked = (selectedCategoryId == null)

        for (category in categories) {
            val chip = createCategoryChip(
                id = View.generateViewId(),
                label = category.name,
                categoryId = category.id
            )
            chipGroupCategories.addView(chip)
            if (selectedCategoryId == category.id) {
                chip.isChecked = true
            }
        }

        chipGroupCategories.setOnCheckedChangeListener { group, checkedId ->
            val selectedChip = group.findViewById<Chip>(checkedId)
            val newCategoryId = selectedChip?.tag as? Int
            if (newCategoryId != selectedCategoryId) {
                selectedCategoryId = newCategoryId
                fetchProducts(reset = true)
            }
        }
    }

    private fun createCategoryChip(id: Int, label: String, categoryId: Int?): Chip {
        return Chip(this).apply {
            this.id = id
            text = label
            tag = categoryId
            isCheckable = true
            isClickable = true
        }
    }

    private fun fetchProducts(reset: Boolean) {
        if (isLoading) return
        isLoading = true

        if (reset) {
            currentPage = 1
            totalPages = 1
            tvEmptyState.visibility = View.GONE
            progressInitial.visibility = View.VISIBLE
        } else {
            currentPage += 1
            progressLoadMore.visibility = View.VISIBLE
        }

        catalogRepository.getProducts(
            search = currentSearch,
            categoryId = selectedCategoryId,
            page = currentPage,
            size = PAGE_SIZE,
            callback = object : CatalogRepository.ProductsCallback {
                override fun onSuccess(productPage: ProductPage) {
                    isLoading = false
                    progressInitial.visibility = View.GONE
                    progressLoadMore.visibility = View.GONE

                    totalPages = productPage.totalPages

                    if (reset) {
                        productAdapter.setProducts(productPage.data)
                    } else {
                        productAdapter.appendProducts(productPage.data)
                    }

                    updateEmptyState()
                }

                override fun onError(message: String) {
                    isLoading = false
                    progressInitial.visibility = View.GONE
                    progressLoadMore.visibility = View.GONE

                    if (!reset && currentPage > 1) {
                        currentPage -= 1
                    }
                    updateEmptyState()
                    Toast.makeText(this@HomeActivity, message, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun updateEmptyState() {
        if (productAdapter.isEmpty()) {
            rvProducts.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
        } else {
            tvEmptyState.visibility = View.GONE
            rvProducts.visibility = View.VISIBLE
        }
    }

    private fun addProductToCart(product: Product) {
        if (product.stock <= 0) return

        val currentQty = cartQuantities[product.id] ?: 0
        if (currentQty >= product.stock) {
            Toast.makeText(this, "Maximum available stock reached", Toast.LENGTH_SHORT).show()
            return
        }

        cartQuantities[product.id] = currentQty + 1
        val totalItemsInCart = cartQuantities.values.sum()
        tvCartBadge.text = getString(R.string.cart_t, totalItemsInCart)
        Toast.makeText(this, "Added ${product.name}", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        searchRunnable?.let { searchHandler.removeCallbacks(it) }
        super.onDestroy()
    }
}