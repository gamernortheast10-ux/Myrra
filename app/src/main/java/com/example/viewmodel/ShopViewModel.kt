package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VibeRepository
import com.example.model.CartItem
import com.example.model.PrivateContact
import com.example.model.ShopOrder
import com.example.model.ShopProduct
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ShopVM"

class ShopViewModel(
    private val repository: VibeRepository,
    private val currentUserId: String
) : ViewModel() {

    val productsState: StateFlow<UiState<List<ShopProduct>>> = repository.observeProducts(currentUserId)
        .map<List<ShopProduct>, UiState<List<ShopProduct>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing products", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load products"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<ShopOrder>>> = repository.observeUserOrders(currentUserId)
        .map<List<ShopOrder>, UiState<List<ShopOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing orders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val savedContact: StateFlow<PrivateContact?> = repository.observePrivateContact(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    private val _shopMessage = MutableStateFlow<String?>(null)
    val shopMessage: StateFlow<String?> = _shopMessage.asStateFlow()

    private val _isCheckingOut = MutableStateFlow(false)
    val isCheckingOut: StateFlow<Boolean> = _isCheckingOut.asStateFlow()

    fun clearShopMessage() {
        _shopMessage.value = null
    }

    fun placeOrder(
        cartItems: List<CartItem>,
        recipientName: String,
        phone: String,
        street: String,
        city: String,
        postalCode: String,
        paymentMethod: String,
        onSuccessClearCart: () -> Unit
    ) {
        if (cartItems.isEmpty()) {
            _shopMessage.value = "Your VibeBag is empty."
            return
        }
        viewModelScope.launch {
            _isCheckingOut.value = true
            val summary = cartItems.joinToString(", ") { "${it.product.title} x${it.quantity}" }
            val total = cartItems.sumOf { it.product.price * it.quantity }
            val productIds = cartItems.map { it.product.id }
            val res = repository.placeOrderWithContact(
                recipientName = recipientName,
                phone = phone,
                street = street,
                city = city,
                postalCode = postalCode,
                itemsSummary = summary,
                totalAmount = total,
                paymentMethod = paymentMethod,
                purchasedProductIds = productIds
            )
            _isCheckingOut.value = false
            if (res.isSuccess) {
                onSuccessClearCart()
                _shopMessage.value = "Payment authorized ($paymentMethod)! Order placed & delivery details saved."
            } else {
                _shopMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Checkout failed."
            }
        }
    }

    fun addVendorProduct(
        vendorName: String,
        title: String,
        category: String,
        price: Double,
        stockCount: Long,
        description: String
    ) {
        viewModelScope.launch {
            val res = repository.createVendorProduct(
                vendorName = vendorName,
                title = title,
                category = category,
                price = price,
                stockCount = stockCount,
                description = description
            )
            _shopMessage.value = if (res.isSuccess) {
                "Product \"$title\" listed in Multi-Vendor Shop!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to add product."
            }
        }
    }
}
