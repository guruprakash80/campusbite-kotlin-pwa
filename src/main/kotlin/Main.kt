import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.asList
import org.w3c.dom.events.Event
import kotlin.js.Date

data class Food(
    val id: Int,
    val name: String,
    val category: String,
    val price: Int,
    val emoji: String,
    val description: String
)

data class CartItem(val food: Food, var quantity: Int)

private val menu = listOf(
    Food(1, "Veg rice bowl", "Meals", 75, "🍚", "Rice with fresh vegetables and house masala."),
    Food(2, "Paneer wrap", "Meals", 90, "🌯", "Paneer, greens and mint sauce in a soft wrap."),
    Food(3, "Masala dosa", "Meals", 65, "🥞", "Crisp dosa served with chutney and sambar."),
    Food(4, "Samosa", "Snacks", 20, "🥟", "Golden pastry with a spiced potato filling."),
    Food(5, "Veg sandwich", "Snacks", 45, "🥪", "Toasted bread with vegetables and chutney."),
    Food(6, "French fries", "Snacks", 55, "🍟", "Hot and crispy fries with light seasoning."),
    Food(7, "Cold coffee", "Drinks", 50, "🥤", "Chilled, smooth and creamy coffee."),
    Food(8, "Fresh lime soda", "Drinks", 35, "🍋", "Refreshing lime drink served chilled."),
    Food(9, "Mango juice", "Drinks", 40, "🥭", "Sweet mango drink served chilled.")
)

private val cart = mutableListOf<CartItem>()
private val orders = mutableListOf<String>()
private var selectedCategory = "All"

private fun element(id: String) = document.getElementById(id) as HTMLElement
private fun input(id: String) = document.getElementById(id) as HTMLInputElement
private fun rupees(value: Int) = "₹$value"

private fun showToast(message: String) {
    val toast = element("toast")
    toast.textContent = message
    toast.classList.add("show")
    window.setTimeout({ toast.classList.remove("show") }, 2200)
}

private fun renderMenu() {
    val query = input("searchInput").value.trim().lowercase()
    val filtered = menu.filter { food ->
        (selectedCategory == "All" || food.category == selectedCategory) &&
            (food.name.lowercase().contains(query) ||
             food.description.lowercase().contains(query))
    }

    element("menuGrid").innerHTML = if (filtered.isEmpty()) {
        "<p class='empty-state'>No menu items match your search.</p>"
    } else {
        filtered.joinToString("") { food ->
            """
            <article class="food-card">
              <div class="food-visual">
                <span class="food-emoji">${food.emoji}</span>
                <span class="food-category">${food.category.uppercase()}</span>
              </div>
              <div class="food-info">
                <div class="food-meta"><h3>${food.name}</h3><b>${rupees(food.price)}</b></div>
                <p>${food.description}</p>
                <button class="add-btn" data-add="${food.id}">＋ Add to cart</button>
              </div>
            </article>
            """.trimIndent()
        }
    }
}

private fun renderCart() {
    val count = cart.sumOf { it.quantity }
    val total = cart.sumOf { it.food.price * it.quantity }
    element("cartCount").textContent = count.toString()
    element("subtotal").textContent = rupees(total)

    element("cartItems").innerHTML = if (cart.isEmpty()) {
        "<p class='empty-state'>Your cart is empty. Add something delicious.</p>"
    } else {
        cart.joinToString("") { item ->
            """
            <div class="cart-line">
              <div><strong>${item.food.name}</strong>
              <small>${rupees(item.food.price)} each</small></div>
              <div class="quantity">
                <button data-minus="${item.food.id}">−</button>
                <b>${item.quantity}</b>
                <button data-plus="${item.food.id}">＋</button>
              </div>
            </div>
            """.trimIndent()
        }
    }
}

private fun addToCart(foodId: Int) {
    val food = menu.firstOrNull { it.id == foodId } ?: return
    val existing = cart.firstOrNull { it.food.id == foodId }
    if (existing == null) cart.add(CartItem(food, 1)) else existing.quantity++
    persistCart()
    renderCart()
    showToast("${food.name} added to cart")
}

private fun changeQuantity(foodId: Int, delta: Int) {
    val item = cart.firstOrNull { it.food.id == foodId } ?: return
    item.quantity += delta
    if (item.quantity <= 0) cart.remove(item)
    persistCart()
    renderCart()
}

private fun persistCart() {
    val serialised = cart.joinToString("|") { "${it.food.id}:${it.quantity}" }
    window.localStorage.setItem("campusbite_cart", serialised)
}

private fun restoreCart() {
    val saved = window.localStorage.getItem("campusbite_cart") ?: return
    saved.split("|").filter { it.contains(":") }.forEach { pair ->
        val parts = pair.split(":")
        val id = parts[0].toIntOrNull() ?: return@forEach
        val quantity = parts[1].toIntOrNull() ?: return@forEach
        val food = menu.firstOrNull { it.id == id } ?: return@forEach
        if (quantity > 0) cart.add(CartItem(food, quantity))
    }
}

private fun persistOrders() {
    window.localStorage.setItem("campusbite_orders", orders.joinToString("||"))
}

private fun restoreOrders() {
    val saved = window.localStorage.getItem("campusbite_orders") ?: return
    if (saved.isNotBlank()) orders.addAll(saved.split("||").filter { it.isNotBlank() })
}

private fun renderOrders() {
    element("orderList").innerHTML = if (orders.isEmpty()) {
        "<p class='empty-state'>Your placed orders will appear here.</p>"
    } else {
        orders.asReversed().joinToString("") { order ->
            "<div class='order-row'>$order <span class='status'>Received</span></div>"
        }
    }
}

private fun placeOrder() {
    if (cart.isEmpty()) {
        showToast("Your cart is empty")
        return
    }
    val total = cart.sumOf { it.food.price * it.quantity }
    val count = cart.sumOf { it.quantity }
    val orderId = Date.now().toLong().toString().takeLast(6)
    val summary = "Order #$orderId · $count item(s) · ${rupees(total)}"
    orders.add(summary)
    persistOrders()
    renderOrders()
    cart.clear()
    persistCart()
    renderCart()
    closeCart()
    showToast("Order placed successfully")
}

private fun openCart() {
    element("cartDrawer").classList.add("open")
    element("overlay").classList.add("show")
}

private fun closeCart() {
    element("cartDrawer").classList.remove("open")
    element("overlay").classList.remove("show")
}

private fun bindEvents() {
    input("searchInput").addEventListener("input", { _: Event -> renderMenu() })

    element("filters").addEventListener("click", { event: Event ->
        val target = event.target as? HTMLElement ?: return@addEventListener
        val category = target.getAttribute("data-category") ?: return@addEventListener
        selectedCategory = category
        document.querySelectorAll(".filter").asList().forEach {
            (it as HTMLElement).classList.remove("active")
        }
        target.classList.add("active")
        renderMenu()
    })

    element("menuGrid").addEventListener("click", { event: Event ->
        val target = event.target as? HTMLElement ?: return@addEventListener
        val id = target.getAttribute("data-add")?.toIntOrNull() ?: return@addEventListener
        addToCart(id)
    })

    element("cartItems").addEventListener("click", { event: Event ->
        val target = event.target as? HTMLElement ?: return@addEventListener
        val plus = target.getAttribute("data-plus")?.toIntOrNull()
        val minus = target.getAttribute("data-minus")?.toIntOrNull()
        if (plus != null) changeQuantity(plus, 1)
        if (minus != null) changeQuantity(minus, -1)
    })

    element("cartOpen").addEventListener("click", { openCart() })
    element("cartClose").addEventListener("click", { closeCart() })
    element("overlay").addEventListener("click", { closeCart() })
    element("checkoutBtn").addEventListener("click", { placeOrder() })

    element("clearOrders").addEventListener("click", {
        orders.clear()
        persistOrders()
        renderOrders()
        showToast("Order history cleared")
    })

    window.addEventListener("online", { element("connection").textContent = "Online" })
    window.addEventListener("offline", { element("connection").textContent = "Offline" })
}

fun main() {
    restoreCart()
    restoreOrders()
    bindEvents()
    renderMenu()
    renderCart()
    renderOrders()

    if (js("('serviceWorker' in navigator)") as Boolean) {
        window.addEventListener("load", {
            window.navigator.serviceWorker.register("./sw.js")
        })
    }
}
