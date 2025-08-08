package com.example.a242proj

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class OrderDetailsActivity : AppCompatActivity() {

    private lateinit var orderIdTextView: TextView
    private lateinit var orderAddressTextView: TextView
    private lateinit var totalTextView: TextView
    private lateinit var orderItemsContainer: LinearLayout
    private lateinit var orderImagesContainer: LinearLayout

    private var orderId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_order_details)

        // Initialize views
        orderIdTextView = findViewById(R.id.orderIdTextView)
        orderAddressTextView = findViewById(R.id.orderAddressTextView)
        totalTextView = findViewById(R.id.totalTextView)
        orderItemsContainer = findViewById(R.id.orderItemsContainer)
        orderImagesContainer = findViewById(R.id.orderImagesContainer)



        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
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

        // Get order ID from intent
        orderId = intent.getStringExtra("ORDER_ID")

        if (orderId != null) {
            fetchOrderDetails(orderId!!)
        } else {
            Log.e("OrderDetails", "Order ID is null")
        }


    }


    private fun fetchOrderDetails(orderId: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val orderRef = FirebaseDatabase.getInstance().getReference("orders").child(userId).child(orderId)

        orderRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val address = snapshot.child("address").getValue(String::class.java) ?: "Unknown"
                orderAddressTextView.text = "Address: $address"

                var totalAmount = 0.0
                val itemsString = StringBuilder()
                orderImagesContainer.removeAllViews() // Clear previous images

                for (itemSnapshot in snapshot.child("items").children) {
                    val name = itemSnapshot.child("name").getValue(String::class.java) ?: "Unknown"
                    val quantity = itemSnapshot.child("quantity").getValue(Int::class.java) ?: 0
                    val price = itemSnapshot.child("price").getValue(String::class.java)?.toDoubleOrNull() ?: 0.0
                    val imageUrl = itemSnapshot.child("imageUrl").getValue(String::class.java)

                    itemsString.append("$name (x$quantity) - AED $price\n")
                    totalAmount += price * quantity

                    // Create a vertical layout for each item (Image + Name)
                    val itemLayout = LinearLayout(this@OrderDetailsActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { setMargins(16, 0, 16, 0) }
                        orientation = LinearLayout.VERTICAL
                    }

                    // Create image
                    val itemImageView = ImageView(this@OrderDetailsActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(500, 500) // 🔹 Large image
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        load(imageUrl)
                    }
                    itemLayout.addView(itemImageView) // Add image to layout

                    // Create item name text
                    val itemTextView = TextView(this@OrderDetailsActivity).apply {
                        text = name
                        textSize = 22f // 🔹 Bigger text
                        setTextColor(resources.getColor(android.R.color.black, theme))
                        setPadding(0, 10, 0, 0) // Space above text
                    }
                    itemLayout.addView(itemTextView) // Add text to layout

                    orderImagesContainer.addView(itemLayout) // Add everything to the container
                }

                // Display order items
                val itemsTextView = TextView(this@OrderDetailsActivity).apply {
                    text = itemsString.toString()
                    textSize = 20f  // 🔹 Bigger text
                    setTextColor(resources.getColor(android.R.color.black, theme)) // Set text color
                    setPadding(8, 8, 8, 8) // Add spacing
                }
                orderItemsContainer.addView(itemsTextView)

                // Set total amount
                totalTextView.text = "Total: AED %.2f".format(totalAmount)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("OrderDetails", "Database error: ${error.message}")
            }
        })
    }
}
