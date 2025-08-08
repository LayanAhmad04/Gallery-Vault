package com.example.a242proj

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OrdersAdapter(private val ordersList: List<Order>) : RecyclerView.Adapter<OrdersAdapter.OrderViewHolder>() {

    class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val orderIdTextView: TextView = itemView.findViewById(R.id.orderIdTextView)
        val orderItemsTextView: TextView = itemView.findViewById(R.id.orderItemsTextView)
        val orderTotalTextView: TextView = itemView.findViewById(R.id.orderTotalTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.order_item, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = ordersList[position]

        holder.orderIdTextView.text = "Order ID: ${order.orderId ?: "N/A"}"

        val itemsText = order.items?.values?.joinToString(", ") { it.name ?: "Unknown Item" } ?: "No items"
        holder.orderItemsTextView.text = "Items: $itemsText"

        val totalPrice = order.orderTotal?.toDoubleOrNull() ?: 0.0
        holder.orderTotalTextView.text = "Total: AED %.2f".format(totalPrice)

        // Handle item click
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, OrderDetailsActivity::class.java)
            intent.putExtra("ORDER_ID", order.orderId) // Pass order ID
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = ordersList.size
}
