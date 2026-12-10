package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.VibeAiService
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.ThemePreferences
import com.example.data.GUEST_UID
import com.example.data.VibeRepository
import com.example.model.ChatThread
import com.example.model.LevelSystem
import com.example.model.UiState
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.GiftAnimationOverlay
import com.example.ui.components.GiftTrayDialog
import com.example.ui.components.GuestSignInPromptDialog
import com.example.ui.components.LevelUpCelebrationOverlay
import com.example.ui.components.ProfileAndVerifyDialog
import com.example.ui.components.VibeFloatingBottomBar
import com.example.ui.components.VibeTopBar
import com.example.ui.components.WalletAndTopUpDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.VibeLinkTheme
import com.example.viewmodel.ChatVoiceViewModel
import com.example.viewmodel.FeedViewModel
import com.example.viewmodel.MatchViewModel
import com.example.viewmodel.ReelsViewModel
import com.example.viewmodel.ShopViewModel
import com.example.viewmodel.VibeAppViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.serialization.Serializable

@Serializable data object FeedRoute
@Serializable data object ReelsRoute
@Serializable data object MatchRoute
@Serializable data object ShopRoute
@Serializable data object ChatRoute

private data class NavTabItem<T : Any>(
    val route: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private data class PendingGiftTarget(
    val recipientName: String,
    val contextLabel: String,
    val pkBattleId: String? = null,
    val pkSide: String? = null,
    val streamId: String? = null,
    val thread: ChatThread? = null
)

private val VIBE_TABS = listOf(
    NavTabItem(FeedRoute, "Feed", Icons.Filled.DynamicFeed, "nav_tab_feed"),
    NavTabItem(ReelsRoute, "Reels", Icons.Filled.PlayCircle, "nav_tab_reels"),
    NavTabItem(MatchRoute, "Match", Icons.Filled.Favorite, "nav_tab_match"),
    NavTabItem(ShopRoute, "Shop", Icons.Filled.ShoppingBag, "nav_tab_shop"),
    NavTabItem(ChatRoute, "Chat", Icons.AutoMirrored.Filled.Chat, "nav_tab_chat")
)

@Composable
fun VibeLinkApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val themePreferences = remember(appContext) { ThemePreferences(appContext) }
    val persistedDarkMode by themePreferences.isDarkMode.collectAsStateWithLifecycle(initialValue = false)

    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isGuestMode = false
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null && !isGuestMode) {
        VibeLinkTheme(darkTheme = persistedDarkMode) {
            AuthScreen(
                onAuthSuccess = { isGuestMode = false },
                onSkipAsGuest = { isGuestMode = true }
            )
        }
        return
    }

    val isGuest = signedInUser == null
    val uid = signedInUser?.uid ?: GUEST_UID

    key(uid) {
        val repository = remember(appContext, uid) { VibeRepository(appContext) }
        val aiService = remember { VibeAiService() }

        val appViewModel: VibeAppViewModel = viewModel(
            key = "app_$uid",
            factory = viewModelFactory {
                initializer { VibeAppViewModel(repository, themePreferences, uid) }
            }
        )
        val feedViewModel: FeedViewModel = viewModel(
            key = "feed_$uid",
            factory = viewModelFactory {
                initializer { FeedViewModel(repository, aiService, uid) }
            }
        )
        val reelsViewModel: ReelsViewModel = viewModel(
            key = "reels_$uid",
            factory = viewModelFactory {
                initializer { ReelsViewModel(repository, themePreferences, uid) }
            }
        )
        val matchViewModel: MatchViewModel = viewModel(
            key = "match_$uid",
            factory = viewModelFactory {
                initializer { MatchViewModel(repository, aiService, uid) }
            }
        )
        val shopViewModel: ShopViewModel = viewModel(
            key = "shop_$uid",
            factory = viewModelFactory {
                initializer { ShopViewModel(repository, uid) }
            }
        )
        val chatVoiceViewModel: ChatVoiceViewModel = viewModel(
            key = "chat_$uid",
            factory = viewModelFactory {
                initializer { ChatVoiceViewModel(repository, aiService, uid) }
            }
        )

        val isDarkMode by appViewModel.isDarkMode.collectAsStateWithLifecycle()
        val preferredLanguage by appViewModel.preferredLanguage.collectAsStateWithLifecycle()
        val profileState by appViewModel.profileState.collectAsStateWithLifecycle()
        val walletTransactions by appViewModel.walletTransactionsState.collectAsStateWithLifecycle()
        val activeGiftBurst by appViewModel.activeGiftBurst.collectAsStateWithLifecycle()
        val levelUpCelebration by appViewModel.levelUpCelebration.collectAsStateWithLifecycle()
        val isWalletBusy by appViewModel.isWalletBusy.collectAsStateWithLifecycle()
        val cartItems by appViewModel.cartItems.collectAsStateWithLifecycle()
        val statusBanner by appViewModel.statusBanner.collectAsStateWithLifecycle()
        val productsState by shopViewModel.productsState.collectAsStateWithLifecycle()

        val userProfile = (profileState as? UiState.Success)?.data
        val productsList = (productsState as? UiState.Success)?.data.orEmpty()
        val levelProgress = remember(userProfile?.xp) {
            LevelSystem.progressForXp(userProfile?.xp ?: 120L)
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

        var showProfileDialog by remember { mutableStateOf(false) }
        var showWalletDialog by remember { mutableStateOf(false) }
        var giftTarget by remember { mutableStateOf<PendingGiftTarget?>(null) }
        var openShopCheckout by remember { mutableStateOf(false) }
        var openReelStudioInitially by remember { mutableStateOf(false) }
        var hideFloatingDockForChat by remember { mutableStateOf(false) }
        var guestSignInReason by remember { mutableStateOf<String?>(null) }

        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        val navigateToTab: (Any) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val requireSignInForAction: (String) -> Unit = { actionReason ->
            guestSignInReason = actionReason
        }

        val openGiftDrawer: (PendingGiftTarget) -> Unit = { target ->
            if (isGuest) {
                requireSignInForAction("send animated gifts & earn XP")
            } else {
                giftTarget = target
            }
        }

        val isHomeTab = currentDestination?.hasRoute(FeedRoute::class) == true || currentDestination == null
        val currentTitle = when {
            currentDestination?.hasRoute(ReelsRoute::class) == true -> "Reels"
            currentDestination?.hasRoute(MatchRoute::class) == true -> "Match"
            currentDestination?.hasRoute(ShopRoute::class) == true -> "VibeShop"
            currentDestination?.hasRoute(ChatRoute::class) == true -> "Translate & Voice"
            else -> "VibeLink"
        }

        VibeLinkTheme(darkTheme = isDarkMode) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 840.dp

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        VibeTopBar(
                            title = currentTitle,
                            isHome = isHomeTab,
                            isDarkMode = isDarkMode,
                            isGuest = isGuest,
                            isVerifiedAdult = userProfile?.verifiedAdult == true,
                            coinsBalance = userProfile?.coinsBalance ?: 0L,
                            userLevel = levelProgress.level,
                            cartCount = cartItems.sumOf { it.quantity },
                            onToggleTheme = { appViewModel.toggleDarkMode() },
                            onOpenWallet = {
                                if (isGuest) {
                                    requireSignInForAction("open your VibeWallet & top up coins")
                                } else {
                                    showWalletDialog = true
                                }
                            },
                            onOpenCart = {
                                if (isGuest) {
                                    requireSignInForAction("view your VibeBag and checkout")
                                } else {
                                    openShopCheckout = true
                                    navigateToTab(ShopRoute)
                                }
                            },
                            onOpenProfile = {
                                if (isGuest) {
                                    isGuestMode = false
                                } else {
                                    showProfileDialog = true
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .navigationBarsPadding()
                            ) {
                                VIBE_TABS.forEach { tab ->
                                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            if (tab.route != ReelsRoute) openReelStudioInitially = false
                                            navigateToTab(tab.route)
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = FeedRoute,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable<FeedRoute> {
                                    FeedScreen(
                                        viewModel = feedViewModel,
                                        userProfile = userProfile,
                                        preferredLanguage = preferredLanguage,
                                        products = productsList,
                                        isGuest = isGuest,
                                        onRequireSignIn = requireSignInForAction,
                                        onOpenGiftForTarget = { recipientName, contextLabel, pkBattleId, pkSide, streamId ->
                                            openGiftDrawer(
                                                PendingGiftTarget(
                                                    recipientName = recipientName,
                                                    contextLabel = contextLabel,
                                                    pkBattleId = pkBattleId,
                                                    pkSide = pkSide,
                                                    streamId = streamId
                                                )
                                            )
                                        },
                                        onAddToCart = { product -> appViewModel.addToCart(product) },
                                        onJumpToOfflineStudio = {
                                            openReelStudioInitially = true
                                            navigateToTab(ReelsRoute)
                                        }
                                    )
                                }
                                composable<ReelsRoute> {
                                    ReelsScreen(
                                        viewModel = reelsViewModel,
                                        userProfile = userProfile,
                                        isGuest = isGuest,
                                        onRequireSignIn = requireSignInForAction,
                                        onOpenGiftForCreator = { creatorName ->
                                            openGiftDrawer(
                                                PendingGiftTarget(
                                                    recipientName = creatorName,
                                                    contextLabel = "REEL CREATOR"
                                                )
                                            )
                                        },
                                        openStudioInitially = openReelStudioInitially
                                    )
                                }
                                composable<MatchRoute> {
                                    MatchScreen(
                                        viewModel = matchViewModel,
                                        userProfile = userProfile,
                                        isGuest = isGuest,
                                        onRequireSignIn = requireSignInForAction,
                                        onRequireVerification = { showProfileDialog = true },
                                        onOpenGiftForBuddy = { buddyName ->
                                            openGiftDrawer(
                                                PendingGiftTarget(
                                                    recipientName = buddyName,
                                                    contextLabel = "BUDDY SUPPORT"
                                                )
                                            )
                                        },
                                        onConnectChatWithBuddy = { buddy ->
                                            val partnerLang = buddy.languages
                                                .split(",")
                                                .map { it.trim() }
                                                .firstOrNull { !it.equals(preferredLanguage, ignoreCase = true) }
                                                ?: "Bengali"
                                            chatVoiceViewModel.createThread(
                                                title = "${buddy.displayName} (${buddy.category})",
                                                targetLanguage = partnerLang
                                            )
                                            navigateToTab(ChatRoute)
                                        }
                                    )
                                }
                                composable<ShopRoute> {
                                    ShopScreen(
                                        viewModel = shopViewModel,
                                        userProfile = userProfile,
                                        cartItems = cartItems,
                                        isGuest = isGuest,
                                        onRequireSignIn = requireSignInForAction,
                                        showCheckoutInitially = openShopCheckout,
                                        onDismissInitialCheckout = { openShopCheckout = false },
                                        onAddToCart = { product -> appViewModel.addToCart(product) },
                                        onUpdateCartQty = { id, delta -> appViewModel.updateCartQuantity(id, delta) },
                                        onClearCart = { appViewModel.clearCart() }
                                    )
                                }
                                composable<ChatRoute> {
                                    ChatScreen(
                                        viewModel = chatVoiceViewModel,
                                        userProfile = userProfile,
                                        preferredLanguage = preferredLanguage,
                                        isGuest = isGuest,
                                        onRequireSignIn = requireSignInForAction,
                                        onOpenGiftForThread = { thread ->
                                            openGiftDrawer(
                                                PendingGiftTarget(
                                                    recipientName = thread.title,
                                                    contextLabel = "CHAT GIFT",
                                                    thread = thread
                                                )
                                            )
                                        },
                                        onActiveConversationChanged = { active ->
                                            hideFloatingDockForChat = active
                                        }
                                    )
                                }
                            }

                            if (!useNavigationRail && !hideFloatingDockForChat) {
                                VibeFloatingBottomBar(
                                    items = VIBE_TABS.map { tab ->
                                        FloatingNavItem(
                                            label = tab.label,
                                            icon = tab.icon,
                                            testTag = tab.testTag,
                                            selected = currentDestination?.hasRoute(tab.route::class) == true,
                                            onClick = {
                                                if (tab.route != ReelsRoute) openReelStudioInitially = false
                                                navigateToTab(tab.route)
                                            }
                                        )
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }

                            if (statusBanner != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(12.dp)
                                        .clickable { appViewModel.dismissBanner() }
                                ) {
                                    Text(
                                        text = statusBanner.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated Gift Overlay above screen content
                GiftAnimationOverlay(
                    event = activeGiftBurst,
                    onDismiss = { appViewModel.dismissGiftBurst() }
                )

                val currentGiftTarget = giftTarget
                if (currentGiftTarget != null && !isGuest) {
                    GiftTrayDialog(
                        recipientName = currentGiftTarget.recipientName,
                        contextLabel = currentGiftTarget.contextLabel,
                        coinsBalance = userProfile?.coinsBalance ?: 0L,
                        userLevel = levelProgress.level,
                        onSelectGift = { selectedGift ->
                            appViewModel.sendGift(
                                gift = selectedGift,
                                recipientName = currentGiftTarget.recipientName,
                                pkBattleId = currentGiftTarget.pkBattleId,
                                pkSide = currentGiftTarget.pkSide,
                                streamId = currentGiftTarget.streamId,
                                thread = currentGiftTarget.thread,
                                onInsufficientCoins = { showWalletDialog = true }
                            )
                        },
                        onOpenTopUp = { showWalletDialog = true },
                        onDismiss = { giftTarget = null }
                    )
                }

                if (showWalletDialog && !isGuest) {
                    WalletAndTopUpDialog(
                        profile = userProfile,
                        transactions = walletTransactions,
                        isBusy = isWalletBusy,
                        onTopUp = { pack, method -> appViewModel.topUpCoins(pack, method) },
                        onDismiss = { showWalletDialog = false }
                    )
                }

                LevelUpCelebrationOverlay(
                    celebration = levelUpCelebration,
                    onDismiss = { appViewModel.dismissLevelUp() }
                )

                if (showProfileDialog && !isGuest) {
                    ProfileAndVerifyDialog(
                        profile = userProfile,
                        preferredLanguage = preferredLanguage,
                        isDarkMode = isDarkMode,
                        onSelectLanguage = { appViewModel.setPreferredLanguage(it) },
                        onToggleTheme = { appViewModel.toggleDarkMode() },
                        onOpenWallet = { showWalletDialog = true },
                        onVerifyAdult = { appViewModel.completeAdultVerification() },
                        onSignOut = {
                            showProfileDialog = false
                            signOutUser(credentialManager, scope)
                        },
                        onDismiss = { showProfileDialog = false }
                    )
                }

                if (guestSignInReason != null) {
                    GuestSignInPromptDialog(
                        actionDescription = guestSignInReason.orEmpty(),
                        onGoToSignIn = {
                            guestSignInReason = null
                            isGuestMode = false
                        },
                        onDismiss = { guestSignInReason = null }
                    )
                }
            }
        }
    }
}
