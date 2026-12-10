package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CartItem
import com.example.model.PrivateContact
import com.example.model.ShopOrder
import com.example.model.ShopProduct
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.LocalVibeLinkColors
import com.example.viewmodel.ShopViewModel

@Composable
fun ShopScreen(
    viewModel: ShopViewModel,
    userProfile: UserProfile?,
    cartItems: List<CartItem>,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    showCheckoutInitially: Boolean,
    onDismissInitialCheckout: () -> Unit,
    onAddToCart: (ShopProduct) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onClearCart: () -> Unit
) {
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val savedContact by viewModel.savedContact.collectAsStateWithLifecycle()
    val shopMessage by viewModel.shopMessage.collectAsStateWithLifecycle()
    val isCheckingOut by viewModel.isCheckingOut.collectAsStateWithLifecycle()

    val vibeColors = LocalVibeLinkColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Explore, 1 = Orders, 2 = Vendor Studio
    var showCheckoutSheet by remember { mutableStateOf(showCheckoutInitially) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(showCheckoutInitially) {
        if (showCheckoutInitially) showCheckoutSheet = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Velora Editorial Pill Segmented Tabs
            Surface(
                color = vibeColors.softCardSurface,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Explore", "Orders", "Vendor").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shape = CircleShape,
                            shadowElevation = if (active) 2.dp else 0.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (shopMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { viewModel.clearShopMessage() }
                ) {
                    Text(
                        text = shopMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    val products = (productsState as? UiState.Success)?.data.orEmpty()
                    val filtered = products.filter { prod ->
                        val matchesCat = selectedCategory == "All" || prod.category.equals(selectedCategory, ignoreCase = true)
                        val matchesQuery = searchQuery.isBlank() ||
                            prod.title.contains(searchQuery, ignoreCase = true) ||
                            prod.vendorName.contains(searchQuery, ignoreCase = true)
                        matchesCat && matchesQuery
                    }
                    val topDrops = remember(products) {
                        products.sortedByDescending { it.liveSalesCount }.take(3)
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Pill Search Bar
                        item {
                            Surface(
                                color = vibeColors.softCardSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, vibeColors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = "Search products",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search live drops & creator merch...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Numbered Top Live Drops Row (Screenshot 2 inspired)
                        if (topDrops.isNotEmpty()) {
                            item {
                                Text(
                                    text = "TOP LIVE DROPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    itemsIndexed(topDrops, key = { _, p -> "top_${p.id}" }) { index, prod ->
                                        TopDropCard(
                                            rank = index + 1,
                                            product = prod,
                                            onAdd = {
                                                if (isGuest) onRequireSignIn("add products to your VibeBag and checkout")
                                                else onAddToCart(prod)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("All", "Audio", "Gaming", "Fashion", "General")) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }

                        if (productsState is UiState.Loading) {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { prod ->
                                ProductCard(
                                    product = prod,
                                    onAdd = {
                                        if (isGuest) onRequireSignIn("add products to your VibeBag and checkout")
                                        else onAddToCart(prod)
                                    }
                                )
                            }
                        }
                    }

                    if (cartItems.isNotEmpty()) {
                        val total = cartItems.sumOf { it.product.price * it.quantity }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 10.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 94.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${cartItems.sumOf { it.quantity }} item(s) in VibeBag", style = MaterialTheme.typography.titleSmall)
                                    Text("$${"%.2f".format(total)}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                Button(
                                    onClick = { showCheckoutSheet = true },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("open_checkout_button")
                                ) {
                                    Text("Checkout")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (isGuest) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Sign in to view your VibeShop orders", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = { onRequireSignIn("view your orders and delivery details") }) {
                                    Text("Sign In / Create Account")
                                }
                            }
                        }
                    } else {
                        val orders = (ordersState as? UiState.Success)?.data.orEmpty()
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (orders.isEmpty()) {
                                item {
                                    Surface(
                                        color = vibeColors.softCardSurface,
                                        shape = MaterialTheme.shapes.large,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No orders placed yet. Add trending drops from Shop or Live Rooms!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(18.dp)
                                        )
                                    }
                                }
                            } else {
                                items(orders, key = { it.id }) { order ->
                                    OrderRowCard(order)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val products = (productsState as? UiState.Success)?.data.orEmpty()
                    VendorStudioContent(
                        defaultVendorName = "${userProfile?.displayName ?: "Creator"} Store",
                        products = products,
                        onAddProduct = { vName, title, cat, price, stock, desc ->
                            if (isGuest) onRequireSignIn("publish vendor products")
                            else viewModel.addVendorProduct(vName, title, cat, price, stock, desc)
                        }
                    )
                }
            }
        }
    }

    if (showCheckoutSheet) {
        CheckoutGatewayDialog(
            cartItems = cartItems,
            savedContact = savedContact,
            defaultName = userProfile?.displayName ?: "",
            isProcessing = isCheckingOut,
            onUpdateQty = onUpdateCartQty,
            onPlaceOrder = { name, phone, street, city, postal, method ->
                viewModel.placeOrder(
                    cartItems = cartItems,
                    recipientName = name,
                    phone = phone,
                    street = street,
                    city = city,
                    postalCode = postal,
                    paymentMethod = method,
                    onSuccessClearCart = {
                        onClearCart()
                        showCheckoutSheet = false
                        onDismissInitialCheckout()
                        selectedTab = 1
                    }
                )
            },
            onDismiss = {
                showCheckoutSheet = false
                onDismissInitialCheckout()
            }
        )
    }
}

@Composable
private fun TopDropCard(
    rank: Int,
    product: ShopProduct,
    onAdd: () -> Unit
) {
    Surface(
        onClick = onAdd,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .width(156.dp)
            .height(178.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_trending_product_1_1796893904256),
                contentDescription = product.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Text(
                text = "$rank",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Text("${product.liveSalesCount}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$${"%.2f".format(product.price)} · Tap to add",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun ProductCard(product: ShopProduct, onAdd: () -> Unit) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_trending_product_1_1796893904256),
                contentDescription = product.title,
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(product.vendorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text(product.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${"%.2f".format(product.price)} · ${product.liveSalesCount} sold",
                        style = MaterialTheme.typography.labelMedium,
                        color = vibeColors.coinGold
                    )
                    Button(
                        onClick = onAdd,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderRowCard(order: ShopOrder) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Order · ${order.status}", style = MaterialTheme.typography.titleSmall, color = vibeColors.verifiedGreen)
                Text("$${"%.2f".format(order.totalAmount)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
            Text("Deliver to: ${order.recipientName} (${order.phone})", style = MaterialTheme.typography.bodySmall)
            Text("${order.deliveryAddress} · ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun VendorStudioContent(
    defaultVendorName: String,
    products: List<ShopProduct>,
    onAddProduct: (String, String, String, Double, Long, String) -> Unit
) {
    var vendorName by remember { mutableStateOf(defaultVendorName) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Audio") }
    var priceText by remember { mutableStateOf("79") }
    var stockText by remember { mutableStateOf("25") }
    var description by remember { mutableStateOf("") }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val vibeColors = LocalVibeLinkColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, vibeColors.borderSubtle),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = primaryColor)
                        Spacer(Modifier.width(8.dp))
                        Text("Real-Time Live Commerce Analytics", style = MaterialTheme.typography.titleMedium)
                    }
                    val totalSales = products.sumOf { it.liveSalesCount }
                    val estGmv = products.sumOf { it.liveSalesCount * it.price }
                    Text(
                        text = "Total Live Units Sold: $totalSales · Est. GMV: $${estGmv.toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryColor
                    )
                    val chartProducts = products.take(4)
                    val maxSales = (chartProducts.maxOfOrNull { it.liveSalesCount } ?: 1L).coerceAtLeast(1L)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        if (chartProducts.isNotEmpty()) {
                            val slotWidth = size.width / chartProducts.size
                            val barWidth = slotWidth * 0.5f
                            chartProducts.forEachIndexed { idx, item ->
                                val ratio = item.liveSalesCount.toFloat() / maxSales.toFloat()
                                val barHeight = (size.height - 16f) * ratio.coerceAtLeast(0.08f)
                                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                                drawRoundRect(
                                    color = if (idx % 2 == 0) primaryColor else secondaryColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("List New Multi-Vendor Product", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = vendorName, onValueChange = { vendorName = it }, label = { Text("Vendor Store Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("Stock") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Audio", "Gaming", "Fashion", "General").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val price = priceText.toDoubleOrNull() ?: 19.0
                        val stock = stockText.toLongOrNull() ?: 10L
                        onAddProduct(vendorName, title, category, price, stock, description)
                        title = ""
                        description = ""
                    },
                    enabled = title.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Publish Product")
                }
            }
        }
    }
}

@Composable
private fun CheckoutGatewayDialog(
    cartItems: List<CartItem>,
    savedContact: PrivateContact?,
    defaultName: String,
    isProcessing: Boolean,
    onUpdateQty: (String, Int) -> Unit,
    onPlaceOrder: (String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(savedContact) { mutableStateOf(savedContact?.fullName?.ifBlank { defaultName } ?: defaultName) }
    var phone by remember(savedContact) { mutableStateOf(savedContact?.phone ?: "+919876543210") }
    var street by remember(savedContact) { mutableStateOf(savedContact?.street ?: "22 Editorial Avenue") }
    var city by remember(savedContact) { mutableStateOf(savedContact?.city ?: "Kolkata") }
    var postal by remember(savedContact) { mutableStateOf(savedContact?.postalCode ?: "700016") }
    var paymentMethod by remember { mutableStateOf("UPI Demo") }

    val total = cartItems.sumOf { it.product.price * it.quantity }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Secure Multi-Vendor Checkout", style = MaterialTheme.typography.titleLarge)
                }
                cartItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.product.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("$${item.product.price} x ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { onUpdateQty(item.product.id, -1) }, contentPadding = PaddingValues(4.dp)) { Text("-") }
                            OutlinedButton(onClick = { onUpdateQty(item.product.id, 1) }, contentPadding = PaddingValues(4.dp)) { Text("+") }
                        }
                    }
                }
                HorizontalDivider()
                Text("Delivery Details (Saved Privately)", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Recipient Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("PIN / ZIP") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Demo Payment Gateway", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI Demo", "Card Demo", "VibePay").forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }
                Text(
                    text = "Grand Total: $${"%.2f".format(total)}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Close") }
                    Button(
                        onClick = { onPlaceOrder(name, phone, street, city, postal, paymentMethod) },
                        enabled = !isProcessing && cartItems.isNotEmpty() && name.isNotBlank() && phone.length >= 5,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_order_button")
                    ) {
                        if (isProcessing) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Pay & Order")
                    }
                }
            }
        }
    }
}
