import java.io.Serializable

data class CartItem(
    val id: String = "",
    val name: String = "",
    val price: String = "",  // Changed from String
    val imageUrl: String = "",
    val quantity: Int = 1
) : Serializable

