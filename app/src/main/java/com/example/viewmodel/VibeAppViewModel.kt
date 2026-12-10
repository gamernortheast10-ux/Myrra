package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ThemePreferences
import com.example.data.VibeRepository
import com.example.model.CartItem
import com.example.model.ChatThread
import com.example.model.GiftBurstEvent
import com.example.model.GiftCatalogItem
import com.example.model.LevelSystem
import com.example.model.LevelUpCelebration
import com.example.model.ShopProduct
import com.example.model.TopUpPack
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "VibeAppVM"

class VibeAppViewModel(
    private val repository: VibeRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String
) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = themePreferences.isDarkMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = false
    )

    val preferredLanguage: StateFlow<String> = themePreferences.preferredLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = "English"
    )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val walletTransactionsState: StateFlow<List<WalletTransaction>> = repository.observeWalletTransactions(currentUserId)
        .catch { error ->
            if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) {
                throw error
            }
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeGiftBurst = MutableStateFlow<GiftBurstEvent?>(null)
    val activeGiftBurst: StateFlow<GiftBurstEvent?> = _activeGiftBurst.asStateFlow()

    private val _levelUpCelebration = MutableStateFlow<LevelUpCelebration?>(null)
    val levelUpCelebration: StateFlow<LevelUpCelebration?> = _levelUpCelebration.asStateFlow()

    private val _isWalletBusy = MutableStateFlow(false)
    val isWalletBusy: StateFlow<Boolean> = _isWalletBusy.asStateFlow()

    private var lastGiftKey: String = ""
    private var lastGiftTimestampMs: Long = 0L
    private var comboStreak: Int = 1

    init {
        viewModelScope.launch {
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null && currentUser.uid == currentUserId) {
                repository.ensureUserProfileAndStarterData(currentUser)
            }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            val next = !isDarkMode.value
            themePreferences.setDarkMode(next)
            repository.updateUserPreferences(currentUserId, darkModeEnabled = next)
        }
    }

    fun setPreferredLanguage(language: String) {
        viewModelScope.launch {
            themePreferences.setPreferredLanguage(language)
            repository.updateUserPreferences(currentUserId, preferredLanguage = language)
            _statusBanner.value = "Preferred language set to $language"
        }
    }

    fun completeAdultVerification() {
        viewModelScope.launch {
            val res = repository.updateUserPreferences(currentUserId, verifiedAdult = true)
            _statusBanner.value = if (res.isSuccess) {
                "18+ Profile Verified! Companion & Squad features unlocked."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Verification update failed."
            }
        }
    }

    fun topUpCoins(pack: TopUpPack, paymentMethod: String) {
        viewModelScope.launch {
            _isWalletBusy.value = true
            val res = repository.topUpWallet(currentUserId, pack, paymentMethod)
            _isWalletBusy.value = false
            res.onSuccess { outcome ->
                _statusBanner.value = "Added ${pack.totalCoins} Coins & +${outcome.xpGained} XP!"
                if (outcome.newLevel > outcome.oldLevel) {
                    _levelUpCelebration.value = LevelUpCelebration(
                        newLevel = outcome.newLevel,
                        tierTitle = LevelSystem.tierTitleForLevel(outcome.newLevel),
                        xpGained = outcome.xpGained
                    )
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Top-up failed."
            }
        }
    }

    fun sendGift(
        gift: GiftCatalogItem,
        recipientName: String,
        pkBattleId: String? = null,
        pkSide: String? = null,
        streamId: String? = null,
        thread: ChatThread? = null,
        onInsufficientCoins: () -> Unit = {}
    ) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val senderName = currentProfile?.displayName?.ifBlank { "Supporter" } ?: "Supporter"
        val currentCoins = currentProfile?.coinsBalance ?: 0L
        if (currentCoins < gift.coinCost) {
            _statusBanner.value = "Need ${gift.coinCost} Coins for ${gift.name}. Top up your Wallet!"
            onInsufficientCoins()
            return
        }

        viewModelScope.launch {
            _isWalletBusy.value = true
            val res = repository.sendGift(
                uid = currentUserId,
                senderName = senderName,
                gift = gift,
                recipientName = recipientName,
                pkBattleId = pkBattleId,
                pkSide = pkSide,
                streamId = streamId,
                thread = thread
            )
            _isWalletBusy.value = false
            res.onSuccess { outcome ->
                val now = System.currentTimeMillis()
                val comboKey = "${gift.id}_${recipientName}_${pkSide.orEmpty()}"
                if (comboKey == lastGiftKey && now - lastGiftTimestampMs < 4500L) {
                    comboStreak++
                } else {
                    comboStreak = 1
                }
                lastGiftKey = comboKey
                lastGiftTimestampMs = now

                val eventId = "${now}_${gift.id}"
                _activeGiftBurst.value = GiftBurstEvent(
                    id = eventId,
                    gift = gift,
                    senderName = senderName,
                    senderLevel = outcome.newLevel,
                    recipientName = recipientName,
                    comboCount = comboStreak,
                    side = pkSide ?: "SOLO"
                )
                if (outcome.newLevel > outcome.oldLevel) {
                    _levelUpCelebration.value = LevelUpCelebration(
                        newLevel = outcome.newLevel,
                        tierTitle = LevelSystem.tierTitleForLevel(outcome.newLevel),
                        xpGained = outcome.xpGained
                    )
                }
                delay(2800L)
                if (_activeGiftBurst.value?.id == eventId) {
                    _activeGiftBurst.value = null
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not send gift."
            }
        }
    }

    fun dismissGiftBurst() {
        _activeGiftBurst.value = null
    }

    fun dismissLevelUp() {
        _levelUpCelebration.value = null
    }

    fun addToCart(product: ShopProduct) {
        _cartItems.update { current ->
            val existing = current.find { it.product.id == product.id }
            if (existing != null) {
                current.map {
                    if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it
                }
            } else {
                current + CartItem(product = product, quantity = 1)
            }
        }
        _statusBanner.value = "Added ${product.title} to VibeBag"
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        _cartItems.update { current ->
            current.mapNotNull { item ->
                if (item.product.id == productId) {
                    val nextQty = item.quantity + delta
                    if (nextQty <= 0) null else item.copy(quantity = nextQty)
                } else item
            }
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }
}
