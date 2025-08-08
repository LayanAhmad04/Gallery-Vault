package com.example.a242proj

import CartItem
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.squareup.picasso.Picasso

class CartAdapter(
    private var cartItems: List<CartItem>,
    private val isCheckout: Boolean = false,  // New flag to differentiate Cart & Checkout
    private val onItemQuantityChanged: ((CartItem, Int) -> Unit)? = null,
    private val onItemRemoved: ((CartItem) -> Unit)? = null
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {


    class CartViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val productImage: ImageView = view.findViewById(R.id.cartItemImage)
        val productName: TextView = view.findViewById(R.id.cartItemName)
        val productPrice: TextView = view.findViewById(R.id.cartItemPrice)
        val quantityText: TextView = view.findViewById(R.id.cartItemQuantity)
        val quantityLabel: TextView = view.findViewById(R.id.quantityLabel)
        val btnIncrease: Button = view.findViewById(R.id.btnIncreaseQuantity)
        val btnDecrease: Button = view.findViewById(R.id.btnDecreaseQuantity)
        val btnRemove: ImageButton = view.findViewById(R.id.btnRemoveItem)  // Trash Bin Icon
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.cart_item_layout, parent, false) // Correct layout
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartItems[position]

        holder.productName.text = item.name
        holder.productPrice.text = "AED ${item.price}"
        holder.quantityText.text = item.quantity.toString()

        if (item.imageUrl.isNotEmpty()) {
            Picasso.get().load(item.imageUrl).into(holder.productImage)
        } else {
            holder.productImage.setImageResource(R.drawable.placeholder_image)
        }

        // Show "Quantity" label ONLY in checkout
        if (isCheckout) {
            holder.quantityLabel.visibility = View.VISIBLE
        } else {
            holder.quantityLabel.visibility = View.GONE
        }

        if (onItemQuantityChanged != null && onItemRemoved != null) {
            holder.btnIncrease.visibility = View.VISIBLE
            holder.btnDecrease.visibility = View.VISIBLE
            holder.btnRemove.visibility = View.VISIBLE

            holder.btnIncrease.setOnClickListener {
                onItemQuantityChanged?.invoke(item, item.quantity + 1)
            }

            holder.btnDecrease.setOnClickListener {
                if (item.quantity > 1) {
                    onItemQuantityChanged?.invoke(item, item.quantity - 1)
                }
            }

            holder.btnRemove.setOnClickListener {
                onItemRemoved?.invoke(item)
            }

    } else {
            // Hide buttons in read-only mode (Checkout)
            holder.btnIncrease.visibility = View.GONE
            holder.btnDecrease.visibility = View.GONE
            holder.btnRemove.visibility = View.GONE
        }
    }


    override fun getItemCount() = cartItems.size

    // Update the adapter list when data changes
    fun updateCart(newCartItems: List<CartItem>) {
        cartItems = newCartItems
        notifyDataSetChanged()
    }
}
