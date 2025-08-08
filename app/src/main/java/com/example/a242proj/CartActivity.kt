package com.example.a242proj

import CartItem
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class CartActivity : AppCompatActivity() {

    private lateinit var database: DatabaseReference
    private lateinit var recyclerView: RecyclerView
    private lateinit var cartAdapter: CartAdapter
    private lateinit var totalPriceTextView: TextView
    private lateinit var emptyCartImage: ImageView
    private lateinit var emptyCartText: TextView
    private lateinit var shopButton: Button
    private lateinit var cartTitle: TextView
    private lateinit var checkoutSection: View
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var checkoutButton: Button // Added checkout button reference
    private val cartItems = mutableListOf<CartItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_cart)

        database = FirebaseDatabase.getInstance().reference
        recyclerView = findViewById(R.id.cartRecyclerView) // RecyclerView ID
        totalPriceTextView = findViewById(R.id.text_total_price)
        emptyCartImage = findViewById(R.id.image_emptyCart)
        emptyCartText = findViewById(R.id.text_Cart)
        shopButton = findViewById(R.id.btnShop)
        cartTitle = findViewById(R.id.title_cart_items2)
        checkoutSection = findViewById(R.id.checkoutSection)
        bottomNavigationView = findViewById(R.id.bottom_navigation)
        checkoutButton = findViewById(R.id.btnCheckout) // Find checkout button

         // **Set up RecyclerView**
        recyclerView.layoutManager = LinearLayoutManager(this)

        // **Initialize cartAdapter with item actions**
        cartAdapter = CartAdapter(cartItems, isCheckout = false, ::updateItemQuantity, ::removeCartItem)

        // **Set adapter**
        recyclerView.adapter = cartAdapter

        // **Fetch and display cart items**
        fetchCartItems()


        // Checkout button click listener - Navigate to PaymentActivity
        checkoutButton.setOnClickListener {
            val intent = Intent(this, PaymentActivity::class.java)
            startActivity(intent)
        }

        shopButton.setOnClickListener {
            val intent = Intent(this, Homepage::class.java)
            startActivity(intent)
            finish()
        }

        // Bottom Navigation View Functionality
        bottomNavigationView.selectedItemId = R.id.nav_cart
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_cart -> true // Stay on Cart Page
                R.id.nav_home -> {
                    startActivity(Intent(this, Homepage::class.java))
                    finish()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java)) // Navigate to Profile Page
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun fetchCartItems() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val cartRef = database.child("cart").child(userId)

        cartRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                cartItems.clear()
                var totalPrice = 0.0
                var itemCount = 0 // Track number of items

                if (!snapshot.child("items").exists() || snapshot.child("items").children.count() == 0) {
                    showEmptyCartUI()
                    return
                }

                snapshot.child("items").children.forEach { productSnapshot ->
                    val id = productSnapshot.child("id").getValue(String::class.java) ?: ""
                    val name = productSnapshot.child("name").getValue(String::class.java) ?: ""
                    val price = productSnapshot.child("price").getValue(String::class.java) ?: "0.00"
                    val quantity = productSnapshot.child("quantity").getValue(Int::class.java) ?: 1
                    val imageUrl = productSnapshot.child("imageUrl").getValue(String::class.java) ?: ""

                    val itemTotalPrice = price.toDouble() * quantity
                    totalPrice += itemTotalPrice
                    itemCount++ // Increment item count

                    val cartItem = CartItem(id, name, price, imageUrl, quantity)
                    cartItems.add(cartItem)
                }

                totalPriceTextView.text = "AED $totalPrice"

                //  Update Cart Title with Item Count
                cartTitle.text = "Cart($itemCount)"
                cartTitle.visibility = View.VISIBLE

                //  Refresh UI
                cartAdapter.updateCart(cartItems)
                showCartUI(itemCount) // Pass the item count to control visibility
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@CartActivity, "Failed to load cart", Toast.LENGTH_SHORT).show()
            }
        })
    }


    private fun updateItemQuantity(item: CartItem, newQuantity: Int) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val cartRef = database.child("cart").child(userId).child("items").child(item.id)

        val updatedItem = mapOf(
            "id" to item.id,
            "name" to item.name,
            "price" to item.price,
            "imageUrl" to item.imageUrl,
            "quantity" to newQuantity
        )

        cartRef.updateChildren(updatedItem)
    }

    private fun removeCartItem(item: CartItem) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val cartRef = database.child("cart").child(userId)
        val itemRef = cartRef.child("items").child(item.id)

        //  Retrieve current total price before removing the item
        cartRef.child("totalPrice").get().addOnSuccessListener { totalPriceSnapshot ->
            val currentTotal = totalPriceSnapshot.getValue(String::class.java)?.toDoubleOrNull() ?: 0.0
            val itemTotalPrice = (item.price.toDoubleOrNull() ?: 0.0) * item.quantity

            //  Calculate new total price after removing the item
            val newTotalPrice = (currentTotal - itemTotalPrice).coerceAtLeast(0.0) // Ensure it doesn't go negative

            //  Remove item and update total price
            itemRef.removeValue().addOnSuccessListener {
                cartRef.child("totalPrice").setValue(newTotalPrice.toString()) // Update Firebase
                Toast.makeText(this, "Item removed!", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener {
                Toast.makeText(this, "Failed to remove item.", Toast.LENGTH_SHORT).show()
            }
        }
    }


    private fun showEmptyCartUI() {
        emptyCartImage.visibility = View.VISIBLE
        emptyCartText.visibility = View.VISIBLE
        shopButton.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
        cartTitle.visibility = View.GONE
        checkoutSection.visibility = View.GONE

        //  Hide NestedScrollView when cart is empty
        findViewById<NestedScrollView>(R.id.nestedScrollView).visibility = View.GONE
    }


    private fun showCartUI(itemCount: Int) {
        emptyCartImage.visibility = View.GONE
        emptyCartText.visibility = View.GONE
        shopButton.visibility = View.GONE
        cartTitle.visibility = View.VISIBLE
        checkoutSection.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE

        //  Show NestedScrollView only if items are present
        findViewById<NestedScrollView>(R.id.nestedScrollView).visibility =
            if (itemCount > 0) View.VISIBLE else View.GONE
    }

}
