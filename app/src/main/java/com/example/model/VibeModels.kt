package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

val SUPPORTED_LANGUAGES = listOf(
    "English",
    "Bengali",
    "Hindi",
    "Spanish",
    "Japanese",
    "Mandarin",
    "Arabic",
    "French"
)

data class LevelProgress(
    val level: Int,
    val currentXp: Long,
    val levelStartXp: Long,
    val nextLevelXp: Long,
    val progressFraction: Float,
    val tierTitle: String
)

object LevelSystem {
    fun xpThresholdForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val n = (level - 1).toLong()
        return n * 100L + n * n * 40L
    }

    fun levelFromXp(xp: Long): Int {
        val safeXp = xp.coerceAtLeast(0L)
        var lvl = 1
        while (lvl < 99 && safeXp >= xpThresholdForLevel(lvl + 1)) {
            lvl++
        }
        return lvl
    }

    fun tierTitleForLevel(level: Int): String = when {
        level >= 25 -> "Celestial Icon"
        level >= 15 -> "Royal VIP"
        level >= 10 -> "Diamond Host"
        level >= 5 -> "Trendsetter"
        level >= 2 -> "Rising Star"
        else -> "Newcomer"
    }

    fun progressForXp(xp: Long): LevelProgress {
        val safeXp = xp.coerceAtLeast(0L)
        val lvl = levelFromXp(safeXp)
        val start = xpThresholdForLevel(lvl)
        val next = xpThresholdForLevel(lvl + 1)
        val span = (next - start).coerceAtLeast(1L)
        val fraction = ((safeXp - start).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return LevelProgress(
            level = lvl,
            currentXp = safeXp,
            levelStartXp = start,
            nextLevelXp = next,
            progressFraction = fraction,
            tierTitle = tierTitleForLevel(lvl)
        )
    }
}

data class GiftCatalogItem(
    val id: String,
    val name: String,
    val emoji: String,
    val coinCost: Long,
    val xpReward: Long,
    val pkPoints: Long,
    val accentHex: Long,
    val subtitle: String
)

object GiftCatalog {
    val ITEMS = listOf(
        GiftCatalogItem(
            id = "rose",
            name = "Velvet Rose",
            emoji = "🌹",
            coinCost = 10L,
            xpReward = 20L,
            pkPoints = 15L,
            accentHex = 0xFFE11D48,
            subtitle = "Classic warm cheer"
        ),
        GiftCatalogItem(
            id = "latte",
            name = "Iced Latte",
            emoji = "🧋",
            coinCost = 25L,
            xpReward = 55L,
            pkPoints = 40L,
            accentHex = 0xFFD97706,
            subtitle = "Sweet stream energy"
        ),
        GiftCatalogItem(
            id = "prism_heart",
            name = "Prism Heart",
            emoji = "💜",
            coinCost = 50L,
            xpReward = 120L,
            pkPoints = 90L,
            accentHex = 0xFF4B45B2,
            subtitle = "Floating aura burst"
        ),
        GiftCatalogItem(
            id = "royal_crown",
            name = "Royal Crown",
            emoji = "👑",
            coinCost = 199L,
            xpReward = 500L,
            pkPoints = 380L,
            accentHex = 0xFFF59E0B,
            subtitle = "VIP spotlight banner"
        ),
        GiftCatalogItem(
            id = "turbo_coupe",
            name = "Turbo Coupe",
            emoji = "🏎️",
            coinCost = 499L,
            xpReward = 1350L,
            pkPoints = 1000L,
            accentHex = 0xFF2563EB,
            subtitle = "Grand entrance drive"
        ),
        GiftCatalogItem(
            id = "celestial_dragon",
            name = "Sky Dragon",
            emoji = "🐉",
            coinCost = 999L,
            xpReward = 3000L,
            pkPoints = 2400L,
            accentHex = 0xFF7C3AED,
            subtitle = "Arena legend takeover"
        )
    )
}

data class TopUpPack(
    val id: String,
    val coins: Long,
    val bonusCoins: Long,
    val xpBonus: Long,
    val priceDisplay: String,
    val badge: String? = null
) {
    val totalCoins: Long get() = coins + bonusCoins
}

object TopUpCatalog {
    val PACKS = listOf(
        TopUpPack(
            id = "starter_120",
            coins = 100L,
            bonusCoins = 20L,
            xpBonus = 80L,
            priceDisplay = "$0.99",
            badge = "Starter"
        ),
        TopUpPack(
            id = "popular_650",
            coins = 550L,
            bonusCoins = 100L,
            xpBonus = 450L,
            priceDisplay = "$4.99",
            badge = "Most Popular"
        ),
        TopUpPack(
            id = "vip_1750",
            coins = 1400L,
            bonusCoins = 350L,
            xpBonus = 1200L,
            priceDisplay = "$9.99",
            badge = "VIP +25%"
        ),
        TopUpPack(
            id = "legend_6200",
            coins = 5000L,
            bonusCoins = 1200L,
            xpBonus = 4500L,
            priceDisplay = "$29.99",
            badge = "Best Value"
        )
    )
}

data class GiftBurstEvent(
    val id: String,
    val gift: GiftCatalogItem,
    val senderName: String,
    val senderLevel: Int,
    val recipientName: String,
    val comboCount: Int = 1,
    val side: String = "SOLO"
)

data class LevelUpCelebration(
    val newLevel: Int,
    val tierTitle: String,
    val xpGained: Long
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val preferredLanguage: String = "English",
    val darkModeEnabled: Boolean = false,
    val verifiedAdult: Boolean = false,
    val publicKeyFingerprint: String = "",
    val bio: String = "",
    val avatarResKey: String = "avatar_1",
    val coinsBalance: Long = 250L,
    val diamondsBalance: Long = 40L,
    val xp: Long = 120L,
    val level: Long = 2L,
    val totalGiftsSent: Long = 0L,
    val totalGiftsReceived: Long = 0L,
    val pkWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName,
        "handle" to handle,
        "preferredLanguage" to preferredLanguage,
        "darkModeEnabled" to darkModeEnabled,
        "verifiedAdult" to verifiedAdult,
        "publicKeyFingerprint" to publicKeyFingerprint,
        "bio" to bio,
        "avatarResKey" to avatarResKey,
        "coinsBalance" to coinsBalance,
        "diamondsBalance" to diamondsBalance,
        "xp" to xp,
        "level" to level,
        "totalGiftsSent" to totalGiftsSent,
        "totalGiftsReceived" to totalGiftsReceived,
        "pkWins" to pkWins,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "TOP_UP",
    val title: String = "",
    val coinsDelta: Long = 0L,
    val xpGained: Long = 0L,
    val paymentMethod: String = "VibePay Demo",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PkBattle(
    @DocumentId val id: String = "",
    val creatorUserId: String = "",
    val title: String = "",
    val category: String = "Music & Talk",
    val status: String = "LIVE",
    val leftHostName: String = "",
    val leftAvatarKey: String = "avatar_1",
    val leftLevel: Long = 8L,
    val leftScore: Long = 0L,
    val leftStreak: Long = 2L,
    val rightHostName: String = "",
    val rightAvatarKey: String = "avatar_2",
    val rightLevel: Long = 9L,
    val rightScore: Long = 0L,
    val rightStreak: Long = 3L,
    val durationSeconds: Long = 180L,
    val lastGiftLabel: String = "",
    val lastSenderName: String = "",
    val lastSenderLevel: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val street: String = "",
    val city: String = "",
    val postalCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MomentPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val seedTag: String = "#DailyMoment",
    val mediaKey: String = "stage_banner",
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStreamRoom(
    @DocumentId val id: String = "",
    val hostUserId: String = "",
    val hostName: String = "",
    val title: String = "",
    val category: String = "Live Shop",
    val status: String = "LIVE",
    val viewerCount: Long = 0L,
    val gmvTotal: Double = 0.0,
    val pinnedProductId: String = "",
    val pinnedProductTitle: String = "",
    val pinnedProductPrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val streamStatus: String = "LIVE",
    val originalText: String = "",
    val translatedText: String = "",
    val sourceLang: String = "English",
    val targetLang: String = "Bengali",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val category: String = "Trending Seed",
    val videoUrl: String = "",
    val filterName: String = "Warm Editorial",
    val captionOverlay: String = "",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 15000L,
    val cloudBackedUp: Boolean = true,
    val visibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BuddyListing(
    @DocumentId val id: String = "",
    val ownerUserId: String = "",
    val displayName: String = "",
    val category: String = "COMPANION",
    val personaRole: String = "",
    val gender: String = "",
    val maritalStatus: String = "",
    val city: String = "",
    val languages: String = "English, Bengali",
    val hourlyRate: Double = 0.0,
    val verifiedAdult: Boolean = true,
    val bio: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BuddyBooking(
    @DocumentId val id: String = "",
    val bookerUserId: String = "",
    val buddyOwnerId: String = "",
    val buddyListingId: String = "",
    val buddyName: String = "",
    val personaRole: String = "",
    val hours: Long = 1L,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "VibePay Demo",
    val status: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopProduct(
    @DocumentId val id: String = "",
    val vendorUserId: String = "",
    val vendorName: String = "",
    val title: String = "",
    val category: String = "Electronics",
    val price: Double = 0.0,
    val stockCount: Long = 0L,
    val liveSalesCount: Long = 0L,
    val description: String = "",
    val status: String = "PUBLISHED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopOrder(
    @DocumentId val id: String = "",
    val buyerUserId: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val paymentMethod: String = "UPI Demo",
    val status: String = "PAID",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val title: String = "",
    val participantUids: List<String> = emptyList(),
    val targetLanguage: String = "Bengali",
    val lastMessagePreview: String = "",
    val e2eeFingerprint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val originalText: String = "",
    val translatedText: String = "",
    val sourceLang: String = "English",
    val targetLang: String = "Bengali",
    val encryptedPayload: String = "",
    val ivBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartItem(
    val product: ShopProduct,
    val quantity: Int = 1
)

data class GroundedPlace(
    val title: String,
    val uri: String?,
    val placeId: String?
)

data class GroundedHangoutResult(
    val summaryText: String,
    val places: List<GroundedPlace>
)

data class VoiceTurn(
    val id: String,
    val speaker: String,
    val text: String,
    val isLiveStreaming: Boolean = false
)
