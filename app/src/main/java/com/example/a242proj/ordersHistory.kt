package com.example.a242proj

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class OrdersHistory : AppCompatActivity() {

    private lateinit var ordersRecyclerView: RecyclerView
    private lateinit var noOrdersTextView: TextView
    private lateinit var ordersAdapter: OrdersAdapter
    private lateinit var bottomNavigationView: BottomNavigationView
    private val ordersList = mutableListOf<Order>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_orders_history)

        ordersRecyclerView = findViewById(R.id.ordersRecyclerView)
        noOrdersTextView = findViewById(R.id.noOrdersTextView)
        bottomNavigationView = findViewById(R.id.bottomNavigationView)

        // Initialize RecyclerView
        ordersAdapter = OrdersAdapter(ordersList)
        ordersRecyclerView.layoutManager = LinearLayoutManager(this)
        ordersRecyclerView.adapter = ordersAdapter


        fetchOrders()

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
    }



    private fun fetchOrders() {
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser

        if (user == null) {
            Log.e("FirebaseError", "User is not logged in!")
            return
        }

        val userId = user.uid
        val databaseRef = FirebaseDatabase.getInstance().getReference("orders").child(userId)

        Log.d("FirebaseDebug", "Fetching orders from: ${databaseRef.path}")

        databaseRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                ordersList.clear()

                if (snapshot.exists()) {
                    for (orderSnapshot in snapshot.children) {
                        val orderId = orderSnapshot.key // Get Order ID
                        val orderData = orderSnapshot.getValue(Order::class.java)

                        if (orderData != null) {
                            orderData.orderId = orderId // Assign orderId manually
                            ordersList.add(orderData)
                            Log.d("FirebaseDebug", "Order added: $orderData")
                        } else {
                            Log.e("FirebaseError", "Failed to parse order: ${orderSnapshot.value}")
                        }
                    }

                    if (ordersList.isEmpty()) {
                        showNoOrdersMessage()
                    } else {
                        showOrders()
                    }
                } else {
                    Log.e("FirebaseError", "No orders found for user: $userId")
                    showNoOrdersMessage()
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("FirebaseError", "Database error: ${error.message}")
            }
        })
    }

    private fun showNoOrdersMessage() {
        noOrdersTextView.visibility = View.VISIBLE
        ordersRecyclerView.visibility = View.GONE
    }

    private fun showOrders() {
        noOrdersTextView.visibility = View.GONE
        ordersRecyclerView.visibility = View.VISIBLE
        ordersAdapter.notifyDataSetChanged()
    }
}
