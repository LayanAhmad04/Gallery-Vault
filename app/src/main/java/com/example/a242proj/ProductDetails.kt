package com.example.a242proj

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.squareup.picasso.Picasso

class ProductDetails : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var productNameTextView: TextView
    private lateinit var artistOrBrandTextView: TextView
    private lateinit var productDescriptionTextView: TextView
    private lateinit var productPriceTextView: TextView
    private lateinit var productImageView: ImageView
    private lateinit var quantityTextView: TextView
    private lateinit var btnIncrease: Button
    private lateinit var btnDecrease: Button
    private lateinit var addToCartButton: Button

    private var quantity = 1
    private var productId: String = "" // Unique product identifier

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_product_details)

        database = FirebaseDatabase.getInstance().reference

        productNameTextView = findViewById(R.id.productNameTextView)
        artistOrBrandTextView = findViewById(R.id.artistNameTextView)
        productDescriptionTextView = findViewById(R.id.productDescriptionTextView)
        productPriceTextView = findViewById(R.id.productPriceTextView)
        productImageView = findViewById(R.id.productImageView)
        quantityTextView = findViewById(R.id.quantityTextView)
        btnIncrease = findViewById(R.id.btnIncrease)
        btnDecrease = findViewById(R.id.btnDecrease)
        addToCartButton = findViewById(R.id.addToCartButton)

        val backButton = findViewById<ImageView>(R.id.backButton)
        backButton.setOnClickListener {
            finish()
        }

        val productName = intent.getStringExtra("productName")?.trim()?.lowercase()
        if (productName != null) {
            fetchProductDetails(productName)
        }

        // Handle quantity change
        btnIncrease.setOnClickListener {
            if (quantity < 10) { // Maximum quantity limit
                quantity++
                quantityTextView.text = quantity.toString()
            }
        }

        btnDecrease.setOnClickListener {
            if (quantity > 1) { // Minimum quantity is 1
                quantity--
                quantityTextView.text = quantity.toString()
            }
        }

        // Add item to cart
        addToCartButton.setOnClickListener {
            addToCart()
        }

        val cartButton = findViewById<ImageView>(R.id.cartButton)
        cartButton.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }

    }

    private fun fetchProductDetails(productName: String) {
        database.child("products").get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                Toast.makeText(this, "No products found in database.", Toast.LENGTH_SHORT).show()
                return@addOnSuccessListener
            }

            var productFound = false

            snapshot.children.forEach { categorySnapshot ->
                categorySnapshot.children.forEach { productSnapshot ->
                    val name = productSnapshot.child("name").getValue(String::class.java)?.trim()?.lowercase()
                    val artist = productSnapshot.child("artist")?.getValue(String::class.java)
                    val brand = productSnapshot.child("brand")?.getValue(String::class.java)
                    val description = productSnapshot.child("description").getValue(String::class.java)
                    val price = productSnapshot.child("price").getValue(String::class.java)
                    val imageUrl = productSnapshot.child("imageUrl").getValue(String::class.java) //  Retrieve the image

                    if (name?.contains(productName) == true) {
                        productId = productSnapshot.key ?: ""
                        productFound = true

                        runOnUiThread {
                            productNameTextView.text = name
                            artistOrBrandTextView.text = artist ?: brand ?: "Unknown"
                            productDescriptionTextView.text = description ?: "No Description Available"
                            productPriceTextView.text = price ?: "Price Not Available"

                            if (!imageUrl.isNullOrEmpty()) {
                                Picasso.get().load(imageUrl).into(productImageView)
                                productImageView.tag = imageUrl //  Store image URL in tag
                            } else {
                                productImageView.setImageResource(R.drawable.placeholder_image)
                                productImageView.tag = "" //  Store empty value if no image
                            }
                        }
                    }
                }
            }

            if (!productFound) {
                Toast.makeText(this, "Product not found.", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Error fetching product details.", Toast.LENGTH_SHORT).show()
            println("Firebase error: ${it.message}")
        }
    }



    private fun addToCart() {
        val user = FirebaseAuth.getInstance().currentUser
        val userId = user?.uid
        val userEmail = user?.email

        if (userId == null || userEmail == null) {
            Toast.makeText(this, "Please log in to add items to your cart.", Toast.LENGTH_SHORT).show()
            return
        }

        val cartRef = database.child("cart").child(userId)

        //  Extract correct price value
        val productPriceText = productPriceTextView.text.toString().replace(Regex("[^0-9.]"), "").trim()
        val productPrice = productPriceText.toDoubleOrNull() ?: 0.0

        val productImageUrl = productImageView.tag?.toString() ?: ""

        //  Generate a unique key for each cart item (Fixing Issue)
        val cartItemKey = cartRef.child("items").push().key ?: return

        val cartItem = mapOf(
            "id" to cartItemKey, //  Ensure each item has a unique ID
            "name" to productNameTextView.text.toString(),
            "price" to productPrice.toString(),
            "quantity" to quantity,
            "imageUrl" to productImageUrl
        )

        cartRef.get().addOnSuccessListener { snapshot ->
            var totalPrice = 0.0

            //  If totalPrice exists, retrieve it correctly
            if (snapshot.exists()) {
                totalPrice = snapshot.child("totalPrice").getValue(String::class.java)?.toDoubleOrNull() ?: 0.0
            }

            // Add new product price to total
            val newTotalPrice = totalPrice + (productPrice * quantity)

            val updates = hashMapOf<String, Any>(
                "email" to userEmail,
                "totalPrice" to newTotalPrice.toString(), //  Ensure totalPrice is updated
                "items/$cartItemKey" to cartItem //  Using unique key instead of productId
            )

            cartRef.updateChildren(updates).addOnSuccessListener {
                Toast.makeText(this, "Item added to cart!", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener {
                Toast.makeText(this, "Failed to update cart.", Toast.LENGTH_SHORT).show()
            }
        }
    }



}
