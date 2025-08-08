package com.example.a242proj

import CartItem
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.util.Calendar
import com.google.android.material.snackbar.Snackbar

class PaymentActivity : AppCompatActivity() {

    private val CHANNEL_ID = "order_confirmation_channel"
    private val NOTIFICATION_ID = 1

    private lateinit var database: DatabaseReference
    private lateinit var editAddress: EditText
    private lateinit var saveAddressButton: Button
    private lateinit var placeOrderButton: Button
    private lateinit var radioCash: RadioButton
    private lateinit var radioCard: RadioButton
    private lateinit var cardDetailsLayout: LinearLayout
    private lateinit var cardHolderNameField: EditText
    private lateinit var expiryDateField: EditText
    private lateinit var cardNumberField: EditText
    private lateinit var cvvField: EditText
    private lateinit var switchRememberCard: Switch
    private lateinit var orderRecyclerView: RecyclerView
    private lateinit var orderAdapter: CartAdapter
    private lateinit var totalPriceTextView: TextView
    private lateinit var shippingFeeTextView: TextView
    private lateinit var orderTotalTextView: TextView
    private lateinit var titleOrderItems: TextView // Declare this variable

    private val cartItems = mutableListOf<CartItem>()
    private var shippingFee = 20.0 // Example shipping fee
    private var totalOrderPrice = 0.0
    private var selectedPaymentMethod = "Cash on Delivery"


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        setContentView(R.layout.activity_payment)

        // Initialize Firebase database reference
        database = FirebaseDatabase.getInstance().reference

        // Initialize UI Elements
        val backButton = findViewById<ImageView>(R.id.backButton2)
        editAddress = findViewById(R.id.edit_delivery_address)
        saveAddressButton = findViewById(R.id.btnSaveAddress) // New button
        placeOrderButton = findViewById(R.id.btnPlaceOrder)
        radioCash = findViewById(R.id.radio_cash)
        radioCard = findViewById(R.id.radio_card)
        cardDetailsLayout = findViewById(R.id.cardDetailsLayout)
        cardHolderNameField = findViewById(R.id.edit_card_holder_name)
        expiryDateField = findViewById(R.id.edit_card_expiry)
        cardNumberField = findViewById(R.id.edit_card_number)
        cvvField = findViewById(R.id.edit_card_cvv)
        switchRememberCard = findViewById(R.id.switch_remember_card)

        orderRecyclerView = findViewById(R.id.orderRecyclerView)
        totalPriceTextView = findViewById(R.id.retail_price_value)
        shippingFeeTextView = findViewById(R.id.shipping_fee_value)
        orderTotalTextView = findViewById(R.id.order_total_value)

        // Set up RecyclerView (Read-Only Mode)
        orderRecyclerView.layoutManager = LinearLayoutManager(this)
        orderAdapter = CartAdapter(cartItems, isCheckout = true) // Show "Quantity" label
        orderRecyclerView.adapter = orderAdapter

        // Find the TextView for order items count
        titleOrderItems = findViewById(R.id.title_order_items)

        // Fetch and display cart items
        fetchCartItems()



        // Load saved address on page load
        loadSavedAddress()

        // Back Button Listener
        backButton.setOnClickListener {
            finish()
        }

        radioCard.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                cardDetailsLayout.visibility = View.VISIBLE
                selectedPaymentMethod = "Credit/Debit Card" //  Update the payment method
            }
        }

        radioCash.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                cardDetailsLayout.visibility = View.GONE
                selectedPaymentMethod = "Cash on Delivery" //  Ensure it updates properly
            }
        }


        // Expiry Date Picker
        expiryDateField.setOnClickListener {
            showExpiryDatePicker(expiryDateField)
        }

        // Format Card Number Input
        cardNumberField.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                cardNumberField.removeTextChangedListener(this)
                val formatted = s.toString().replace(" ", "").chunked(4).joinToString(" ")
                cardNumberField.setText(formatted)
                cardNumberField.setSelection(formatted.length)
                cardNumberField.addTextChangedListener(this)
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // CVV Length Limit
        cvvField.filters = arrayOf(InputFilter.LengthFilter(3))

        // Save Address Button Listener
        saveAddressButton.setOnClickListener {
            saveAddress()
        }

        // Ensure Notification Channel Exists
        createNotificationChannel()

        // Place Order Button Listener
        placeOrderButton.setOnClickListener {
            val user = FirebaseAuth.getInstance().currentUser
            val userId = user?.uid
            val userEmail = user?.email

            if (userId == null || userEmail == null) {
                Toast.makeText(this, "Please log in to place an order.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val deliveryAddress = editAddress.text.toString().trim()
            if (deliveryAddress.isEmpty()) {
                Toast.makeText(this, "Please enter a delivery address.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedPaymentMethod == "Credit/Debit Card") {
                val cardHolderName = cardHolderNameField.text.toString().trim()
                val cardNumber = cardNumberField.text.toString().replace(" ", "").trim()

                if (cardHolderName.isEmpty()) {
                    Toast.makeText(this, "Please enter the cardholder's name.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (cardNumber.length != 16 || !cardNumber.all { it.isDigit() }) {
                    Toast.makeText(this, "Please enter a valid 16-digit card number.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            val orderRef = database.child("orders").child(userId).push()
            val orderId = orderRef.key ?: return@setOnClickListener

            val orderDetails = hashMapOf(
                "orderId" to orderId,
                "email" to userEmail,
                "address" to deliveryAddress,
                "totalPrice" to totalOrderPrice.toString(),
                "shippingFee" to shippingFee.toString(),
                "orderTotal" to (totalOrderPrice + shippingFee).toString(),
                "paymentMethod" to selectedPaymentMethod,
                "items" to cartItems.map { it.id to it }.toMap()
            )

            orderRef.setValue(orderDetails).addOnSuccessListener {
                var cardSavedMessage = ""

                if (selectedPaymentMethod == "Credit/Debit Card" && switchRememberCard.isChecked) {
                    saveCardDetails()
                    cardSavedMessage = " Card details saved!"
                }

                clearCart(userId)
                Toast.makeText(this, "Order placed successfully!", Toast.LENGTH_SHORT).show()

                // Show notification
                showNotification()

                // Show Snackbar if card details were saved
                if (cardSavedMessage.isNotEmpty()) {
                    Snackbar.make(placeOrderButton, cardSavedMessage, Snackbar.LENGTH_LONG).show()
                }

                startActivity(Intent(this, Homepage::class.java))
                finish()
            }.addOnFailureListener {
                Toast.makeText(this, "Failed to place order.", Toast.LENGTH_SHORT).show()
            }
        }

    }

    private fun clearCart(userId: String) {
        database.child("cart").child(userId).removeValue()
    }


    private fun fetchCartItems() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val cartRef = database.child("cart").child(userId)

        cartRef.get().addOnSuccessListener { snapshot ->
            cartItems.clear()
            totalOrderPrice = 0.0
            var itemCount = 0 // Keep track of the number of items

            if (!snapshot.child("items").exists()) return@addOnSuccessListener

            snapshot.child("items").children.forEach { productSnapshot ->
                val id = productSnapshot.child("id").getValue(String::class.java) ?: ""
                val name = productSnapshot.child("name").getValue(String::class.java) ?: ""
                val price = productSnapshot.child("price").getValue(String::class.java)?.toDoubleOrNull() ?: 0.0
                val quantity = productSnapshot.child("quantity").getValue(Int::class.java) ?: 1
                val imageUrl = productSnapshot.child("imageUrl").getValue(String::class.java) ?: ""

                val itemTotal = price * quantity
                totalOrderPrice += itemTotal
                itemCount += quantity // Update count by quantity, not just number of unique items

                val cartItem = CartItem(id, name, price.toString(), imageUrl, quantity)
                cartItems.add(cartItem)
            }

            // Update the order items count dynamically
            titleOrderItems.text = "Order items($itemCount)"

            // Update UI with pricing details
            totalPriceTextView.text = "AED $totalOrderPrice"
            shippingFeeTextView.text = "AED $shippingFee"
            orderTotalTextView.text = "AED ${totalOrderPrice + shippingFee}"

            orderAdapter.updateCart(cartItems)
        }
    }


    private fun saveCardDetails() {
        val user = FirebaseAuth.getInstance().currentUser
        val userId = user?.uid ?: return
        val userEmail = user.email ?: return
        val cardHolderName = cardHolderNameField.text.toString().trim()
        val cardNumber = cardNumberField.text.toString().replace(" ", "").trim()
        val expiryDate = expiryDateField.text.toString().trim()

        if (cardHolderName.isNotEmpty() && cardNumber.length == 16 && expiryDate.isNotEmpty()) {
            val cardDetails = mapOf(
                "cardHolderName" to cardHolderName,
                "cardNumber" to "**** **** **** " + cardNumber.takeLast(4), // Hide full number for security
                "expiryDate" to expiryDate
            )

            val userDetails = mapOf(
                "email" to userEmail,  //  Ensure email is saved
                "savedCard" to cardDetails
            )

            database.child("users").child(userId).updateChildren(userDetails)
                .addOnSuccessListener {
                    Toast.makeText(this, "Card details saved!", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Failed to save card details.", Toast.LENGTH_SHORT).show()
                }
        }
    }




    /**
     * Load saved address from Firebase when the user opens the payment page.
     */
    private fun loadSavedAddress() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        database.child("users").child(userId).child("savedAddress").get()
            .addOnSuccessListener { snapshot ->
                val savedAddress = snapshot.getValue(String::class.java)
                if (!savedAddress.isNullOrEmpty()) {
                    editAddress.setText(savedAddress)
                }
            }
    }

    /**
     * Save the user's entered address to Firebase.
     */
    private fun saveAddress() {
        val user = FirebaseAuth.getInstance().currentUser
        val userId = user?.uid ?: return
        val userEmail = user.email ?: return
        val address = editAddress.text.toString().trim()

        if (address.isEmpty()) {
            Toast.makeText(this, "Please enter an address.", Toast.LENGTH_SHORT).show()
            return
        }

        val userDetails = mapOf(
            "email" to userEmail,  //  Ensure email is saved
            "savedAddress" to address
        )

        database.child("users").child(userId).updateChildren(userDetails)
            .addOnSuccessListener {
                Toast.makeText(this, "Address saved successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to save address.", Toast.LENGTH_SHORT).show()
            }
    }


    /**
     * Handle the order placement process.
     */
    private fun processOrder() {
        Toast.makeText(this, "Order Placed Successfully!", Toast.LENGTH_SHORT).show()
        showNotification()
        startActivity(Intent(this, Homepage::class.java))
        finish()
    }

    /**
     * Show the expiration date picker dialog.
     */
    private fun showExpiryDatePicker(expiryDateField: EditText) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_month_year_picker, null)
        val monthPicker = dialogView.findViewById<NumberPicker>(R.id.monthPicker)
        val yearPicker = dialogView.findViewById<NumberPicker>(R.id.yearPicker)
        val applyButton = dialogView.findViewById<Button>(R.id.btnApply)

        val months = arrayOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")
        monthPicker.minValue = 0
        monthPicker.maxValue = months.size - 1
        monthPicker.displayedValues = months

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        yearPicker.minValue = 2025
        yearPicker.maxValue = currentYear + 15

        val builder = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)

        val dialog = builder.create()
        dialog.show()

        applyButton.setOnClickListener {
            val selectedMonth = months[monthPicker.value]
            val selectedYear = yearPicker.value.toString().takeLast(2)

            expiryDateField.setText("$selectedMonth/$selectedYear")
            dialog.dismiss()
        }
    }

    /**
     * Create a notification channel for order confirmation.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Order Confirmation"
            val descriptionText = "Notification for Order Placement"
            val importance = NotificationManager.IMPORTANCE_HIGH  //  Ensure HIGH priority
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }

            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)

            //  Debugging Log
            println("Notification Channel Created: $CHANNEL_ID")
        }
    }


    /**
     * Show a notification when the order is placed.
     */
    private fun showNotification() {
        val intent = Intent(this, OrdersHistory::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Order Confirmed")
            .setContentText("Your order has been placed successfully!")
            .setPriority(NotificationCompat.PRIORITY_HIGH) //  Set HIGH priority
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            notify(NOTIFICATION_ID, builder.build())

            //  Debugging Log
            println("Notification Triggered: Order Confirmed")
        }
    }

}

