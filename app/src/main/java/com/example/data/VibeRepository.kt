package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.E2eeCryptoManager
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.BuddyBooking
import com.example.model.BuddyListing
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.GiftCatalogItem
import com.example.model.LevelSystem
import com.example.model.LiveComment
import com.example.model.LiveStreamRoom
import com.example.model.MomentPost
import com.example.model.PkBattle
import com.example.model.PrivateContact
import com.example.model.ReelItem
import com.example.model.ShopOrder
import com.example.model.ShopProduct
import com.example.model.TopUpPack
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val TAG = "VibeRepository"

const val GUEST_UID = "GUEST"

data class WalletActionOutcome(
    val oldLevel: Int,
    val newLevel: Int,
    val xpGained: Long,
    val newCoinsBalance: Long
)

class VibeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing private data or writing to VibeLink.")
    }

    private fun <T> Flow<T>.guardFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid == GUEST_UID) {
            emit(null)
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePrivateContact(uid: String): Flow<PrivateContact?> = flow {
        if (uid == GUEST_UID) {
            emit(null)
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/private_contacts/default"
        emitAll(
            db.collection("users").document(uid)
                .collection("private_contacts").document("default")
                .snapshots()
                .map { snap ->
                    snap.toObject(PrivateContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePublicMoments(uid: String): Flow<List<MomentPost>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "moments"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(MomentPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_MOMENTS else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_MOMENTS)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLiveStreams(uid: String): Flow<List<LiveStreamRoom>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "live_streams"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(LiveStreamRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewerCount }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_LIVES else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_LIVES)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeLiveComments(uid: String, streamId: String): Flow<List<LiveComment>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "live_streams/$streamId/comments"
        emitAll(
            db.collection("live_streams").document(streamId).collection("comments")
                .whereEqualTo("streamStatus", "LIVE")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(LiveComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_COMMENTS else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_COMMENTS)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePublicReels(uid: String): Flow<List<ReelItem>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "reels"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(ReelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_REELS else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_REELS)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeBuddyListings(uid: String): Flow<List<BuddyListing>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "buddy_listings"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(BuddyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_BUDDIES else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_BUDDIES)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUserBookings(uid: String): Flow<List<BuddyBooking>> = flow {
        if (uid == GUEST_UID) {
            emit(emptyList())
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "buddy_bookings"
        emitAll(
            db.collection(path)
                .whereEqualTo("bookerUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BuddyBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeProducts(uid: String): Flow<List<ShopProduct>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "PUBLISHED")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(ShopProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.liveSalesCount }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_PRODUCTS else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_PRODUCTS)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeUserOrders(uid: String): Flow<List<ShopOrder>> = flow {
        if (uid == GUEST_UID) {
            emit(emptyList())
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerUserId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeChatThreads(uid: String): Flow<List<ChatThread>> = flow {
        if (uid == GUEST_UID) {
            emit(emptyList())
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "chat_threads"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeChatMessages(uid: String, threadId: String): Flow<List<ChatMessage>> = flow {
        if (uid == GUEST_UID) {
            emit(emptyList())
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "chat_threads/$threadId/messages"
        emitAll(
            db.collection("chat_threads").document(threadId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        if (uid == GUEST_UID) {
            emit(emptyList())
            return@flow
        }
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid/wallet_transactions"
        emitAll(
            db.collection("users").document(uid).collection("wallet_transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePkBattles(uid: String): Flow<List<PkBattle>> = flow {
        if (uid != GUEST_UID) requireUserId()
        val path = "pk_battles"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(PkBattle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.leftScore + it.rightScore }
                    if (uid == GUEST_UID && list.isEmpty()) GUEST_SHOWCASE_PK_BATTLES else list
                }
                .catch { error ->
                    if (uid == GUEST_UID) {
                        if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                        emit(GUEST_SHOWCASE_PK_BATTLES)
                    } else throw error
                }
                .guardFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    companion object {
        private val GUEST_SHOWCASE_MOMENTS = listOf(
            MomentPost(
                id = "guest_moment_1",
                userId = "showcase",
                authorName = "Aarav Sen",
                authorVerified = true,
                caption = "Midnight neon studio jam & live wireless audio drop! Tap the Live Shop above to preview.",
                seedTag = "#TechSeeds",
                mediaKey = "stage_banner",
                visibility = "PUBLIC",
                likesCount = 128L,
                commentsCount = 24L
            ),
            MomentPost(
                id = "guest_moment_2",
                userId = "showcase",
                authorName = "Riya & Squad",
                authorVerified = true,
                caption = "Streaming ranked matches tonight + real-time English-to-Bengali translation!",
                seedTag = "#GamingSeeds",
                mediaKey = "avatar_2",
                visibility = "PUBLIC",
                likesCount = 94L,
                commentsCount = 19L
            )
        )

        private val GUEST_SHOWCASE_PRODUCTS = listOf(
            ShopProduct(
                id = "prod_vibe_anc",
                vendorUserId = "showcase",
                vendorName = "PulseAudio Labs",
                title = "VibeANC Studio Headphones + Neon Pod",
                category = "Audio",
                price = 149.0,
                stockCount = 38L,
                liveSalesCount = 42L,
                description = "45dB adaptive ANC headphones bundled with an RGB ambient desktop pod.",
                status = "PUBLISHED"
            ),
            ShopProduct(
                id = "prod_cyber_buds",
                vendorUserId = "showcase",
                vendorName = "KromaGear",
                title = "CyberPulse Low-Latency Gaming Earbuds",
                category = "Gaming",
                price = 59.0,
                stockCount = 64L,
                liveSalesCount = 29L,
                description = "35ms ultra-low latency wireless buds tuned for competitive mobile squads.",
                status = "PUBLISHED"
            )
        )

        private val GUEST_SHOWCASE_LIVES = listOf(
            LiveStreamRoom(
                id = "live_room_main",
                hostUserId = "showcase",
                hostName = "Aarav Live Studio",
                title = "QQ Flash Drop: VibeANC Studio Bundle",
                category = "Live Shop",
                status = "LIVE",
                viewerCount = 1420L,
                gmvTotal = 6258.0,
                pinnedProductId = "prod_vibe_anc",
                pinnedProductTitle = "VibeANC Studio Headphones + Neon Pod",
                pinnedProductPrice = 149.0
            )
        )

        private val GUEST_SHOWCASE_COMMENTS = listOf(
            LiveComment(
                id = "welcome_comment",
                authorId = "showcase",
                authorName = "Ananya (Kolkata)",
                streamStatus = "LIVE",
                originalText = "How is the bass on the VibeANC Studio bundle?",
                translatedText = "VibeANC স্টুডিও বান্ডেলের বেস কেমন?",
                sourceLang = "English",
                targetLang = "Bengali"
            )
        )

        private val GUEST_SHOWCASE_REELS = listOf(
            ReelItem(
                id = "reel_neon_run",
                userId = "showcase",
                creatorName = "NovaVisuals",
                title = "Neon City Night Run — 60fps Showcase",
                category = "Trending Seed",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                filterName = "Neon Cyber",
                captionOverlay = "Watch in Guest Mode · Sign in to like or edit",
                trimStartMs = 0L,
                trimEndMs = 15000L,
                cloudBackedUp = true,
                visibility = "PUBLIC",
                likesCount = 312L
            ),
            ReelItem(
                id = "reel_gaming_clutch",
                userId = "showcase",
                creatorName = "RiyaPlays",
                title = "Squad Clutch Highlights & Mic Translation",
                category = "Gaming",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                filterName = "Hyper Magenta",
                captionOverlay = "Live EN <-> BN voice team comms!",
                trimStartMs = 0L,
                trimEndMs = 15000L,
                cloudBackedUp = true,
                visibility = "PUBLIC",
                likesCount = 219L
            )
        )

        private val GUEST_SHOWCASE_BUDDIES = listOf(
            BuddyListing(
                id = "buddy_meera",
                ownerUserId = "showcase",
                displayName = "Meera Sen",
                category = "MATCH",
                personaRole = "Verified Match · Unmarried",
                gender = "Female",
                maritalStatus = "Unmarried",
                city = "Kolkata",
                languages = "Bengali, English",
                hourlyRate = 0.0,
                verifiedAdult = true,
                bio = "Product designer who loves coffee shops, indie music, and bilingual conversations.",
                status = "ACTIVE"
            ),
            BuddyListing(
                id = "buddy_tara",
                ownerUserId = "showcase",
                displayName = "Tara Kapoor",
                category = "COMPANION",
                personaRole = "Caring Mom / Mentor Persona",
                gender = "Female",
                maritalStatus = "Married",
                city = "Bengaluru",
                languages = "Hindi, English, Bengali",
                hourlyRate = 15.0,
                verifiedAdult = true,
                bio = "Warm, encouraging mentor & caring family-style check-in companion for busy days.",
                status = "ACTIVE"
            ),
            BuddyListing(
                id = "buddy_kabir",
                ownerUserId = "showcase",
                displayName = "Kabir Roy",
                category = "COMPANION",
                personaRole = "Supportive Brother / Boyfriend Persona",
                gender = "Male",
                maritalStatus = "Unmarried",
                city = "Mumbai",
                languages = "English, Hindi",
                hourlyRate = 18.0,
                verifiedAdult = true,
                bio = "Friendly study & social hangout buddy, movie nights, and motivation talks.",
                status = "ACTIVE"
            ),
            BuddyListing(
                id = "buddy_zoya",
                ownerUserId = "showcase",
                displayName = "ZoyaClutch",
                category = "GAMING",
                personaRole = "Valorant / BGMI / Free Fire Duo",
                gender = "Female",
                maritalStatus = "Unmarried",
                city = "Delhi",
                languages = "English, Bengali",
                hourlyRate = 12.0,
                verifiedAdult = true,
                bio = "Immortal ranked IGL ready to carry duo/squad lobbies with real-time voice translation.",
                status = "ACTIVE"
            )
        )
        private val GUEST_SHOWCASE_PK_BATTLES = listOf(
            PkBattle(
                id = "pk_battle_music_war",
                creatorUserId = "showcase",
                title = "Acoustic Pop vs Lo-Fi Beats",
                category = "Music PK",
                status = "LIVE",
                leftHostName = "Aarav Sen",
                leftAvatarKey = "avatar_1",
                leftLevel = 14L,
                leftScore = 4280L,
                leftStreak = 3L,
                rightHostName = "Riya Roy",
                rightAvatarKey = "avatar_2",
                rightLevel = 16L,
                rightScore = 3950L,
                rightStreak = 2L,
                durationSeconds = 180L,
                lastGiftLabel = "👑 Royal Crown",
                lastSenderName = "Ananya",
                lastSenderLevel = 9L
            ),
            PkBattle(
                id = "pk_battle_gaming_war",
                creatorUserId = "showcase",
                title = "BGMI Squad Duo Showdown",
                category = "Gaming PK",
                status = "LIVE",
                leftHostName = "ZoyaClutch",
                leftAvatarKey = "avatar_2",
                leftLevel = 19L,
                leftScore = 6120L,
                leftStreak = 5L,
                rightHostName = "KabirOP",
                rightAvatarKey = "avatar_1",
                rightLevel = 15L,
                rightScore = 5890L,
                rightStreak = 1L,
                durationSeconds = 180L,
                lastGiftLabel = "🏎️ Turbo Coupe",
                lastSenderName = "Dev",
                lastSenderLevel = 12L
            )
        )
    }

    suspend fun ensureUserProfileAndStarterData(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val userDoc = db.collection("users").document(uid).get().await()
            if (!userDoc.exists()) {
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Vibe Creator"
                val handle = "@${displayName.lowercase().replace(Regex("[^a-z0-9]"), "").take(14).ifBlank { "vibelink" }}"
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName,
                    handle = handle,
                    preferredLanguage = "English",
                    darkModeEnabled = false,
                    verifiedAdult = false,
                    publicKeyFingerprint = E2eeCryptoManager.fingerprintForSeed(uid),
                    bio = "Exploring moments, live PK battles, and cross-language vibes on VibeLink.",
                    avatarResKey = "avatar_1",
                    coinsBalance = 250L,
                    diamondsBalance = 40L,
                    xp = 120L,
                    level = 2L
                )
                db.collection("users").document(uid).set(profile.toCreateMap()).await()
                seedInitialEcosystemForUser(uid, displayName)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun seedInitialEcosystemForUser(uid: String, displayName: String) {
        val existingMoments = db.collection("moments").whereEqualTo("visibility", "PUBLIC").limit(1).get().await()
        if (existingMoments.isEmpty) {
            val m1 = mapOf(
                "userId" to uid,
                "authorName" to "Aarav Sen",
                "authorVerified" to true,
                "caption" to "Midnight neon studio jam & live wireless audio drop! Tap the Live Shop above to grab early-bird deals.",
                "seedTag" to "#TechSeeds",
                "mediaKey" to "stage_banner",
                "visibility" to "PUBLIC",
                "likesCount" to 128L,
                "commentsCount" to 24L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val m2 = mapOf(
                "userId" to uid,
                "authorName" to "Riya & Squad",
                "authorVerified" to true,
                "caption" to "Streaming ranked matches tonight + trying out real-time English-to-Bengali chat translation with fans!",
                "seedTag" to "#GamingSeeds",
                "mediaKey" to "avatar_2",
                "visibility" to "PUBLIC",
                "likesCount" to 94L,
                "commentsCount" to 19L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("moments").document("seed_moment_1").set(m1).await()
            db.collection("moments").document("seed_moment_2").set(m2).await()
        }

        val existingProducts = db.collection("products").whereEqualTo("status", "PUBLISHED").limit(1).get().await()
        if (existingProducts.isEmpty) {
            val p1 = mapOf(
                "vendorUserId" to uid,
                "vendorName" to "PulseAudio Labs",
                "title" to "VibeANC Studio Headphones + Neon Pod",
                "category" to "Audio",
                "price" to 149.0,
                "stockCount" to 38L,
                "liveSalesCount" to 42L,
                "description" to "45dB adaptive ANC headphones bundled with an RGB ambient desktop pod.",
                "status" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val p2 = mapOf(
                "vendorUserId" to uid,
                "vendorName" to "KromaGear",
                "title" to "CyberPulse Low-Latency Gaming Earbuds",
                "category" to "Gaming",
                "price" to 59.0,
                "stockCount" to 64L,
                "liveSalesCount" to 29L,
                "description" to "35ms ultra-low latency wireless buds tuned for competitive mobile squads.",
                "status" to "PUBLISHED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("products").document("prod_vibe_anc").set(p1).await()
            db.collection("products").document("prod_cyber_buds").set(p2).await()
        }

        val existingLive = db.collection("live_streams").whereEqualTo("status", "LIVE").limit(1).get().await()
        if (existingLive.isEmpty) {
            val live1 = mapOf(
                "hostUserId" to uid,
                "hostName" to "Aarav Live Studio",
                "title" to "QQ Flash Drop: VibeANC Studio Bundle",
                "category" to "Live Shop",
                "status" to "LIVE",
                "viewerCount" to 1420L,
                "gmvTotal" to 6258.0,
                "pinnedProductId" to "prod_vibe_anc",
                "pinnedProductTitle" to "VibeANC Studio Headphones + Neon Pod",
                "pinnedProductPrice" to 149.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("live_streams").document("live_room_main").set(live1).await()
            db.collection("live_streams").document("live_room_main")
                .collection("comments").document("welcome_comment").set(
                    mapOf(
                        "authorId" to uid,
                        "authorName" to "Ananya (Kolkata)",
                        "streamStatus" to "LIVE",
                        "originalText" to "How is the bass on the VibeANC Studio bundle?",
                        "translatedText" to "VibeANC স্টুডিও বান্ডেলের বেস কেমন?",
                        "sourceLang" to "English",
                        "targetLang" to "Bengali",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

        val existingReels = db.collection("reels").whereEqualTo("visibility", "PUBLIC").limit(1).get().await()
        if (existingReels.isEmpty) {
            val r1 = mapOf(
                "userId" to uid,
                "creatorName" to "NovaVisuals",
                "title" to "Neon City Night Run — 60fps Showcase",
                "category" to "Trending Seed",
                "videoUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                "filterName" to "Neon Cyber",
                "captionOverlay" to "Shot & edited offline in VibeLink Studio",
                "trimStartMs" to 0L,
                "trimEndMs" to 15000L,
                "cloudBackedUp" to true,
                "visibility" to "PUBLIC",
                "likesCount" to 312L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val r2 = mapOf(
                "userId" to uid,
                "creatorName" to "RiyaPlays",
                "title" to "Squad Clutch Highlights & Mic Translation",
                "category" to "Gaming",
                "videoUrl" to "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                "filterName" to "Hyper Magenta",
                "captionOverlay" to "Live EN <-> BN voice team comms!",
                "trimStartMs" to 0L,
                "trimEndMs" to 15000L,
                "cloudBackedUp" to true,
                "visibility" to "PUBLIC",
                "likesCount" to 219L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("reels").document("reel_neon_run").set(r1).await()
            db.collection("reels").document("reel_gaming_clutch").set(r2).await()
        }

        val existingBuddies = db.collection("buddy_listings").whereEqualTo("status", "ACTIVE").limit(1).get().await()
        if (existingBuddies.isEmpty) {
            val b1 = mapOf(
                "ownerUserId" to uid,
                "displayName" to "Meera Sen",
                "category" to "MATCH",
                "personaRole" to "Verified Match · Unmarried",
                "gender" to "Female",
                "maritalStatus" to "Unmarried",
                "city" to "Kolkata",
                "languages" to "Bengali, English",
                "hourlyRate" to 0.0,
                "verifiedAdult" to true,
                "bio" to "Product designer who loves coffee shops, indie music, and bilingual conversations.",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val b2 = mapOf(
                "ownerUserId" to uid,
                "displayName" to "Tara Kapoor",
                "category" to "COMPANION",
                "personaRole" to "Caring Mom / Mentor Persona",
                "gender" to "Female",
                "maritalStatus" to "Married",
                "city" to "Bengaluru",
                "languages" to "Hindi, English, Bengali",
                "hourlyRate" to 15.0,
                "verifiedAdult" to true,
                "bio" to "Warm, encouraging mentor & caring family-style check-in companion for busy days.",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val b3 = mapOf(
                "ownerUserId" to uid,
                "displayName" to "Kabir Roy",
                "category" to "COMPANION",
                "personaRole" to "Supportive Brother / Boyfriend Persona",
                "gender" to "Male",
                "maritalStatus" to "Unmarried",
                "city" to "Mumbai",
                "languages" to "English, Hindi",
                "hourlyRate" to 18.0,
                "verifiedAdult" to true,
                "bio" to "Friendly study & social hangout buddy, movie nights, and motivation talks.",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val b4 = mapOf(
                "ownerUserId" to uid,
                "displayName" to "ZoyaClutch",
                "category" to "GAMING",
                "personaRole" to "Valorant / BGMI / Free Fire Duo",
                "gender" to "Female",
                "maritalStatus" to "Unmarried",
                "city" to "Delhi",
                "languages" to "English, Bengali",
                "hourlyRate" to 12.0,
                "verifiedAdult" to true,
                "bio" to "Immortal ranked IGL ready to carry duo/squad lobbies with real-time voice translation.",
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("buddy_listings").document("buddy_meera").set(b1).await()
            db.collection("buddy_listings").document("buddy_tara").set(b2).await()
            db.collection("buddy_listings").document("buddy_kabir").set(b3).await()
            db.collection("buddy_listings").document("buddy_zoya").set(b4).await()
        }

        val threadId = "welcome_$uid"
        val existingThread = db.collection("chat_threads").document(threadId).get().await()
        if (!existingThread.exists()) {
            val fingerprint = E2eeCryptoManager.fingerprintForSeed(threadId)
            db.collection("chat_threads").document(threadId).set(
                mapOf(
                    "title" to "Ananya (Auto-Translate EN ↔ BN)",
                    "participantUids" to listOf(uid),
                    "targetLanguage" to "Bengali",
                    "lastMessagePreview" to "হ্যালো $displayName! আপনার ইংরেজি মেসেজ বাংলায় অনুবাদ হবে।",
                    "e2eeFingerprint" to fingerprint,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val sampleOriginal = "Hi $displayName! Type in English and I will receive it automatically in Bengali."
            val sampleTranslated = "হ্যালো $displayName! ইংরেজিতে লিখুন, আমি স্বয়ংক্রিয়ভাবে বাংলায় পাবো।"
            val envelope = E2eeCryptoManager.encryptMessage(sampleOriginal, threadId)
            db.collection("chat_threads").document(threadId)
                .collection("messages").document("msg_welcome").set(
                    mapOf(
                        "senderId" to uid,
                        "senderName" to "Ananya",
                        "participantUids" to listOf(uid),
                        "originalText" to sampleOriginal,
                        "translatedText" to sampleTranslated,
                        "sourceLang" to "English",
                        "targetLang" to "Bengali",
                        "encryptedPayload" to envelope.cipherBase64,
                        "ivBase64" to envelope.ivBase64,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

        val existingPk = db.collection("pk_battles").whereEqualTo("status", "LIVE").limit(1).get().await()
        if (existingPk.isEmpty) {
            val pk1 = mapOf(
                "creatorUserId" to uid,
                "title" to "Acoustic Pop vs Lo-Fi Beats",
                "category" to "Music PK",
                "status" to "LIVE",
                "leftHostName" to "Aarav Sen",
                "leftAvatarKey" to "avatar_1",
                "leftLevel" to 14L,
                "leftScore" to 4280L,
                "leftStreak" to 3L,
                "rightHostName" to "Riya Roy",
                "rightAvatarKey" to "avatar_2",
                "rightLevel" to 16L,
                "rightScore" to 3950L,
                "rightStreak" to 2L,
                "durationSeconds" to 180L,
                "lastGiftLabel" to "👑 Royal Crown",
                "lastSenderName" to "Ananya",
                "lastSenderLevel" to 9L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val pk2 = mapOf(
                "creatorUserId" to uid,
                "title" to "BGMI Squad Duo Showdown",
                "category" to "Gaming PK",
                "status" to "LIVE",
                "leftHostName" to "ZoyaClutch",
                "leftAvatarKey" to "avatar_2",
                "leftLevel" to 19L,
                "leftScore" to 6120L,
                "leftStreak" to 5L,
                "rightHostName" to "KabirOP",
                "rightAvatarKey" to "avatar_1",
                "rightLevel" to 15L,
                "rightScore" to 5890L,
                "rightStreak" to 1L,
                "durationSeconds" to 180L,
                "lastGiftLabel" to "🏎️ Turbo Coupe",
                "lastSenderName" to "Dev",
                "lastSenderLevel" to 12L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("pk_battles").document("pk_battle_music_war").set(pk1).await()
            db.collection("pk_battles").document("pk_battle_gaming_war").set(pk2).await()
        }
    }

    suspend fun updateUserPreferences(
        uid: String,
        preferredLanguage: String? = null,
        darkModeEnabled: Boolean? = null,
        verifiedAdult: Boolean? = null
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = it }
            darkModeEnabled?.let { updates["darkModeEnabled"] = it }
            verifiedAdult?.let { updates["verifiedAdult"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMoment(
        authorName: String,
        authorVerified: Boolean,
        caption: String,
        seedTag: String,
        mediaKey: String = "stage_banner"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docRef = db.collection("moments").document()
        return try {
            val activeUid = requireUserId()
            require(caption.trim().isNotEmpty()) { "Caption cannot be empty." }
            val payload = mapOf(
                "userId" to activeUid,
                "authorName" to authorName.take(80).ifBlank { "Creator" },
                "authorVerified" to authorVerified,
                "caption" to caption.trim().take(500),
                "seedTag" to seedTag.trim().take(40).ifBlank { "#DailyMoment" },
                "mediaKey" to mediaKey.take(200),
                "visibility" to "PUBLIC",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun likeMoment(momentId: String, currentLikes: Long): Result<Unit> {
        val path = "moments/$momentId"
        return try {
            requireUserId()
            db.collection("moments").document(momentId).update(
                mapOf(
                    "likesCount" to (currentLikes + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startLiveStream(
        hostName: String,
        title: String,
        category: String,
        pinnedProduct: ShopProduct?
    ): Result<String> {
        val docRef = db.collection("live_streams").document()
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Stream title must be at least 2 characters." }
            val payload = buildMap<String, Any> {
                put("hostUserId", uid)
                put("hostName", hostName.take(80).ifBlank { "Live Host" })
                put("title", title.trim().take(120))
                put("category", category.take(40).ifBlank { "Live Shop" })
                put("status", "LIVE")
                put("viewerCount", 1L)
                put("gmvTotal", 0.0)
                if (pinnedProduct != null) {
                    put("pinnedProductId", pinnedProduct.id)
                    put("pinnedProductTitle", pinnedProduct.title)
                    put("pinnedProductPrice", pinnedProduct.price)
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveComment(
        streamId: String,
        authorName: String,
        originalText: String,
        translatedText: String,
        sourceLang: String,
        targetLang: String
    ): Result<Unit> {
        val docRef = db.collection("live_streams").document(streamId).collection("comments").document()
        return try {
            val uid = requireUserId()
            require(originalText.isNotBlank()) { "Comment cannot be empty." }
            docRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.take(80).ifBlank { "Viewer" },
                    "streamStatus" to "LIVE",
                    "originalText" to originalText.take(300),
                    "translatedText" to translatedText.take(500),
                    "sourceLang" to sourceLang.take(32),
                    "targetLang" to targetLang.take(32),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordLiveStreamSale(streamId: String, amount: Double): Result<Unit> {
        val path = "live_streams/$streamId"
        return try {
            requireUserId()
            db.collection("live_streams").document(streamId).update(
                mapOf(
                    "gmvTotal" to FieldValue.increment(amount),
                    "viewerCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishEditedReel(
        creatorName: String,
        title: String,
        videoUrl: String,
        filterName: String,
        captionOverlay: String,
        trimStartMs: Long,
        trimEndMs: Long
    ): Result<Unit> {
        val docRef = db.collection("reels").document()
        return try {
            val uid = requireUserId()
            require(title.isNotBlank()) { "Reel title cannot be empty." }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "creatorName" to creatorName.take(80).ifBlank { "Creator" },
                    "title" to title.trim().take(140),
                    "category" to "Offline Studio",
                    "videoUrl" to videoUrl.take(500),
                    "filterName" to filterName.take(40),
                    "captionOverlay" to captionOverlay.take(200),
                    "trimStartMs" to trimStartMs.coerceAtLeast(0L),
                    "trimEndMs" to trimEndMs.coerceAtLeast(1000L),
                    "cloudBackedUp" to true,
                    "visibility" to "PUBLIC",
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun likeReel(reelId: String, currentLikes: Long): Result<Unit> {
        val path = "reels/$reelId"
        return try {
            requireUserId()
            db.collection("reels").document(reelId).update(
                mapOf(
                    "likesCount" to (currentLikes + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBuddyListing(
        displayName: String,
        category: String,
        personaRole: String,
        city: String,
        languages: String,
        hourlyRate: Double,
        bio: String
    ): Result<Unit> {
        val docRef = db.collection("buddy_listings").document()
        return try {
            val uid = requireUserId()
            docRef.set(
                mapOf(
                    "ownerUserId" to uid,
                    "displayName" to displayName.trim().take(80),
                    "category" to category,
                    "personaRole" to personaRole.trim().take(80),
                    "gender" to "Verified 18+",
                    "maritalStatus" to "Verified",
                    "city" to city.trim().take(80),
                    "languages" to languages.trim().take(100),
                    "hourlyRate" to hourlyRate.coerceIn(0.0, 5000.0),
                    "verifiedAdult" to true,
                    "bio" to bio.trim().take(300),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun bookBuddySession(
        listing: BuddyListing,
        hours: Int,
        paymentMethod: String
    ): Result<Unit> {
        val docRef = db.collection("buddy_bookings").document()
        return try {
            val uid = requireUserId()
            val clampedHours = hours.coerceIn(1, 24)
            docRef.set(
                mapOf(
                    "bookerUserId" to uid,
                    "buddyOwnerId" to listing.ownerUserId,
                    "buddyListingId" to listing.id,
                    "buddyName" to listing.displayName,
                    "personaRole" to listing.personaRole,
                    "hours" to clampedHours.toLong(),
                    "totalAmount" to (listing.hourlyRate * clampedHours),
                    "paymentMethod" to paymentMethod.take(40),
                    "status" to "CONFIRMED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createVendorProduct(
        vendorName: String,
        title: String,
        category: String,
        price: Double,
        stockCount: Long,
        description: String
    ): Result<Unit> {
        val docRef = db.collection("products").document()
        return try {
            val uid = requireUserId()
            require(price > 0.0) { "Price must be greater than zero." }
            docRef.set(
                mapOf(
                    "vendorUserId" to uid,
                    "vendorName" to vendorName.trim().take(80).ifBlank { "Vibe Vendor" },
                    "title" to title.trim().take(120),
                    "category" to category.trim().take(40).ifBlank { "General" },
                    "price" to price,
                    "stockCount" to stockCount.coerceAtLeast(1L),
                    "liveSalesCount" to 0L,
                    "description" to description.trim().take(400),
                    "status" to "PUBLISHED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun placeOrderWithContact(
        recipientName: String,
        phone: String,
        street: String,
        city: String,
        postalCode: String,
        itemsSummary: String,
        totalAmount: Double,
        paymentMethod: String,
        purchasedProductIds: List<String>
    ): Result<Unit> {
        val orderRef = db.collection("orders").document()
        return try {
            val uid = requireUserId()
            require(recipientName.isNotBlank() && phone.length >= 5 && street.length >= 2) {
                "Complete delivery name, phone, and address are required."
            }
            val contactRef = db.collection("users").document(uid)
                .collection("private_contacts").document("default")
            val existingContact = contactRef.get().await()
            if (existingContact.exists()) {
                contactRef.update(
                    mapOf(
                        "fullName" to recipientName.trim().take(80),
                        "phone" to phone.trim().take(24),
                        "street" to street.trim().take(160),
                        "city" to city.trim().take(80),
                        "postalCode" to postalCode.trim().take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                contactRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to recipientName.trim().take(80),
                        "phone" to phone.trim().take(24),
                        "street" to street.trim().take(160),
                        "city" to city.trim().take(80),
                        "postalCode" to postalCode.trim().take(20),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val fullAddress = "${street.trim()}, ${city.trim()} ${postalCode.trim()}".take(240)
            orderRef.set(
                mapOf(
                    "buyerUserId" to uid,
                    "recipientName" to recipientName.trim().take(80),
                    "phone" to phone.trim().take(24),
                    "deliveryAddress" to fullAddress,
                    "itemsSummary" to itemsSummary.take(300),
                    "totalAmount" to totalAmount,
                    "paymentMethod" to paymentMethod.take(40),
                    "status" to "PAID",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            purchasedProductIds.distinct().forEach { productId ->
                try {
                    db.collection("products").document(productId).update(
                        mapOf(
                            "liveSalesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun createChatThread(title: String, targetLanguage: String): Result<String> {
        val docRef = db.collection("chat_threads").document()
        return try {
            val uid = requireUserId()
            val fingerprint = E2eeCryptoManager.fingerprintForSeed(docRef.id)
            docRef.set(
                mapOf(
                    "title" to title.trim().take(80).ifBlank { "Translated Chat" },
                    "participantUids" to listOf(uid),
                    "targetLanguage" to targetLanguage.take(32),
                    "lastMessagePreview" to "E2EE tunnel active ($targetLanguage)",
                    "e2eeFingerprint" to fingerprint,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateThreadTargetLanguage(threadId: String, targetLanguage: String): Result<Unit> {
        val path = "chat_threads/$threadId"
        return try {
            requireUserId()
            db.collection("chat_threads").document(threadId).update(
                mapOf(
                    "targetLanguage" to targetLanguage.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendEncryptedTranslatedMessage(
        thread: ChatThread,
        senderName: String,
        originalText: String,
        translatedText: String,
        sourceLang: String,
        targetLang: String
    ): Result<Unit> {
        val msgRef = db.collection("chat_threads").document(thread.id)
            .collection("messages").document()
        return try {
            val uid = requireUserId()
            val envelope = E2eeCryptoManager.encryptMessage(originalText, thread.id)
            val participants = thread.participantUids.ifEmpty { listOf(uid) }
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.take(80).ifBlank { "Me" },
                    "participantUids" to participants,
                    "originalText" to originalText.take(1000),
                    "translatedText" to translatedText.take(1500),
                    "sourceLang" to sourceLang.take(32),
                    "targetLang" to targetLang.take(32),
                    "encryptedPayload" to envelope.cipherBase64,
                    "ivBase64" to envelope.ivBase64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("chat_threads").document(thread.id).update(
                mapOf(
                    "lastMessagePreview" to translatedText.take(180),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun topUpWallet(
        uid: String,
        pack: TopUpPack,
        paymentMethod: String
    ): Result<WalletActionOutcome> {
        val userRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val snap = userRef.get().await()
            val profile = snap.toObject(UserProfile::class.java) ?: UserProfile(userId = uid)
            val oldLevel = LevelSystem.levelFromXp(profile.xp)
            val newCoins = profile.coinsBalance + pack.totalCoins
            val newXp = profile.xp + pack.xpBonus
            val newLevel = LevelSystem.levelFromXp(newXp)

            val txRef = userRef.collection("wallet_transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "TOP_UP",
                    "title" to "${pack.totalCoins} Coins Top-Up (+${pack.xpBonus} XP)",
                    "coinsDelta" to pack.totalCoins,
                    "xpGained" to pack.xpBonus,
                    "paymentMethod" to paymentMethod.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(WalletActionOutcome(oldLevel, newLevel, pack.xpBonus, newCoins))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun sendGift(
        uid: String,
        senderName: String,
        gift: GiftCatalogItem,
        recipientName: String,
        pkBattleId: String? = null,
        pkSide: String? = null,
        streamId: String? = null,
        thread: ChatThread? = null
    ): Result<WalletActionOutcome> {
        val userRef = db.collection("users").document(uid)
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val snap = userRef.get().await()
            val profile = snap.toObject(UserProfile::class.java) ?: UserProfile(userId = uid)
            if (profile.coinsBalance < gift.coinCost) {
                return Result.failure(IllegalStateException("Insufficient coins (${profile.coinsBalance} < ${gift.coinCost}). Top up your Wallet!"))
            }

            val oldLevel = LevelSystem.levelFromXp(profile.xp)
            val newCoins = profile.coinsBalance - gift.coinCost
            val newXp = profile.xp + gift.xpReward
            val newLevel = LevelSystem.levelFromXp(newXp)
            val txType = if (pkBattleId != null) "PK_SUPPORT" else "GIFT_SENT"

            val txRef = userRef.collection("wallet_transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "coinsBalance" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel.toLong(),
                    "totalGiftsSent" to (profile.totalGiftsSent + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to txType,
                    "title" to "${gift.emoji} ${gift.name} → $recipientName",
                    "coinsDelta" to -gift.coinCost,
                    "xpGained" to gift.xpReward,
                    "paymentMethod" to "VibeWallet",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (pkBattleId != null && (pkSide == "LEFT" || pkSide == "RIGHT")) {
                val pkRef = db.collection("pk_battles").document(pkBattleId)
                val scoreField = if (pkSide == "LEFT") "leftScore" else "rightScore"
                batch.update(
                    pkRef,
                    mapOf(
                        scoreField to FieldValue.increment(gift.pkPoints),
                        "lastGiftLabel" to "${gift.emoji} ${gift.name}".take(120),
                        "lastSenderName" to senderName.take(80).ifBlank { "Supporter" },
                        "lastSenderLevel" to newLevel.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (streamId != null) {
                val commentRef = db.collection("live_streams").document(streamId).collection("comments").document()
                val text = "Sent ${gift.emoji} ${gift.name} (+${gift.xpReward} XP)!"
                batch.set(
                    commentRef,
                    mapOf(
                        "authorId" to activeUid,
                        "authorName" to "$senderName · Lv.$newLevel".take(80),
                        "streamStatus" to "LIVE",
                        "originalText" to text,
                        "translatedText" to text,
                        "sourceLang" to "English",
                        "targetLang" to "English",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()

            if (thread != null) {
                sendEncryptedTranslatedMessage(
                    thread = thread,
                    senderName = senderName,
                    originalText = "Sent ${gift.emoji} ${gift.name} (+${gift.xpReward} XP)!",
                    translatedText = "Sent ${gift.emoji} ${gift.name} to $recipientName!",
                    sourceLang = "English",
                    targetLang = thread.targetLanguage
                )
            }

            Result.success(WalletActionOutcome(oldLevel, newLevel, gift.xpReward, newCoins))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun startPkBattle(
        hostName: String,
        opponentName: String,
        title: String,
        category: String,
        hostLevel: Long
    ): Result<String> {
        val docRef = db.collection("pk_battles").document()
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "PK War title must be at least 2 characters." }
            docRef.set(
                mapOf(
                    "creatorUserId" to uid,
                    "title" to title.trim().take(120),
                    "category" to category.take(40).ifBlank { "PK Battle" },
                    "status" to "LIVE",
                    "leftHostName" to hostName.trim().take(80).ifBlank { "Challenger 1" },
                    "leftAvatarKey" to "avatar_1",
                    "leftLevel" to hostLevel.coerceAtLeast(1L),
                    "leftScore" to 0L,
                    "leftStreak" to 1L,
                    "rightHostName" to opponentName.trim().take(80).ifBlank { "Challenger 2" },
                    "rightAvatarKey" to "avatar_2",
                    "rightLevel" to (hostLevel + 2L),
                    "rightScore" to 0L,
                    "rightStreak" to 1L,
                    "durationSeconds" to 180L,
                    "lastGiftLabel" to "⚔️ PK War Started",
                    "lastSenderName" to hostName.take(80),
                    "lastSenderLevel" to hostLevel.coerceAtLeast(1L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
