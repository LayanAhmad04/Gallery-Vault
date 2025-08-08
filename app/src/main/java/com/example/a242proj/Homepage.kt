package com.example.a242proj

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.android.material.bottomnavigation.BottomNavigationView

class Homepage : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_homepage)

        val imageNames = mapOf(
            "painting1" to "Serene Meadow",
            "painting2" to "Lowland",
            "abstract1" to "Reflections",
            "abstract2" to "Endless Journey",
            "vintage1" to "Harbor at Dusk",
            "vintage2" to "Floral Elegance",
            "vase1" to "Whispering Bloom",
            "vase2" to "Ethereal Mosaic",
            "ceramic1" to "Artisan Mug",
            "ceramic2" to "Stone Bowl",
            "sculpture1" to "Midnight",
            "sculpture2" to "Flow"
        )

        val categories = listOf(
            "Paintings" to listOf("painting1", "painting2"),
            "Abstract Paintings" to listOf("abstract1", "abstract2"),
            "Vintage Paintings" to listOf("vintage1", "vintage2"),
            "Vases" to listOf("vase1", "vase2"),
            "Handmade Ceramics" to listOf("ceramic1", "ceramic2"),
            "Statues & Sculptures" to listOf("sculpture1", "sculpture2")
        )

        val layout = findViewById<GridLayout>(R.id.gridLayout)
        layout.removeAllViews()
        layout.columnCount = 2

        for ((categoryName, imageKeys) in categories) {
            // Add category title
            val categoryTitle = TextView(this).apply {
                text = categoryName
                textSize = 24f
                setTypeface(null, Typeface.BOLD)
                setPadding(20, 40, 20, 20)
            }
            layout.addView(categoryTitle, GridLayout.LayoutParams().apply {
                columnSpec = GridLayout.spec(0, 2)
                width = ViewGroup.LayoutParams.MATCH_PARENT
            })

            for (imageKey in imageKeys) {
                val resId = resources.getIdentifier(imageKey, "drawable", packageName)

                if (resId == 0) {
                    Log.e("Homepage", "Image not found for key: $imageKey") // Log missing images
                    continue // Skip this item if image not found
                }

                val cardView = CardView(this).apply {
                    radius = 25f
                    cardElevation = 8f
                    layoutParams = GridLayout.LayoutParams().apply {
                        width = 0
                        height = ViewGroup.LayoutParams.WRAP_CONTENT
                        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                        rowSpec = GridLayout.spec(GridLayout.UNDEFINED)
                        setMargins(20, 20, 20, 20)
                    }
                }

                val container = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                val imageView = ImageView(this).apply {
                    setImageResource(resId)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        400
                    )
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }

                val textView = TextView(this).apply {
                    text = imageNames[imageKey] ?: "Unknown Artwork"
                    textSize = 16f
                    setTypeface(null, Typeface.BOLD)
                    setPadding(10, 10, 10, 10)
                    textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                }

                // Correctly handle click events per item
                imageView.setOnClickListener {
                    val productName = imageNames[imageKey] ?: "Unknown Artwork"
                    val productCategory = categories.find { it.second.contains(imageKey) }?.first ?: "Unknown Category"
                    val intent = Intent(this@Homepage, ProductDetails::class.java).apply {
                        putExtra("productName", productName)
                        putExtra("productCategory", productCategory) // Pass the category
                    }
                    startActivity(intent)
                }

                container.addView(imageView)
                container.addView(textView)

                cardView.addView(container)
                layout.addView(cardView)
            }
        }

        // Bottom Navigation
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_cart -> {
                    startActivity(Intent(this, CartActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }
}
