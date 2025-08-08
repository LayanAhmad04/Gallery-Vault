package com.example.a242proj

data class Order(
    var orderId: String? = null,
    var address: String? = null,
    var email: String? = null,
    var items: Map<String, OrderItem>? = null,
    var orderTotal: String? = null,
    var paymentMethod: String? = null
)

data class OrderItem(
    var id: String? = null,
    var name: String? = null,
    var imageUrl: String? = null,
    var price: String? = null,
    var quantity: Int? = null
)

