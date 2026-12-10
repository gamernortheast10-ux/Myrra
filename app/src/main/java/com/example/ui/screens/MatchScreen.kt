package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.model.BuddyBooking
import com.example.model.BuddyListing
import com.example.model.GroundedHangoutResult
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserLevelBadge
import com.example.ui.theme.LocalVibeLinkColors
import com.example.viewmodel.MatchViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun MatchScreen(
    viewModel: MatchViewModel,
    userProfile: UserProfile?,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    onRequireVerification: () -> Unit,
    onOpenGiftForBuddy: (String) -> Unit,
    onConnectChatWithBuddy: (BuddyListing) -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Discover Deck & Buddies, 1 = Nearby Map & AI

    Column(modifier = Modifier.fillMaxSize()) {
        // Editorial Soft Pill Switcher
        Surface(
            color = vibeColors.softCardSurface,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                listOf("Match & 18+ Buddies", "Nearby Map & AI").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shape = CircleShape,
                        shadowElevation = if (active) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            MatchAndBuddiesContent(
                viewModel = viewModel,
                userProfile = userProfile,
                isGuest = isGuest,
                onRequireSignIn = onRequireSignIn,
                onRequireVerification = onRequireVerification,
                onOpenGiftForBuddy = onOpenGiftForBuddy,
                onConnectChat = onConnectChatWithBuddy
            )
        } else {
            NearbyMapAndGroundingContent(
                viewModel = viewModel,
                isGuest = isGuest,
                onRequireSignIn = onRequireSignIn
            )
        }
    }
}

@Composable
private fun MatchAndBuddiesContent(
    viewModel: MatchViewModel,
    userProfile: UserProfile?,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    onRequireVerification: () -> Unit,
    onOpenGiftForBuddy: (String) -> Unit,
    onConnectChat: (BuddyListing) -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    val listingsState by viewModel.listingsState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val bookingMessage by viewModel.bookingMessage.collectAsStateWithLifecycle()

    var bookingTarget by remember { mutableStateOf<BuddyListing?>(null) }
    var showCreateListing by remember { mutableStateOf(false) }
    var deckIndex by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (bookingMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.clearBookingMessage() }
                ) {
                    Text(
                        text = bookingMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DISCOVER & BOOK 18+", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Match, Companions & Gaming", style = MaterialTheme.typography.titleLarge)
                }
                Button(
                    onClick = {
                        when {
                            isGuest -> onRequireSignIn("publish an 18+ buddy listing")
                            userProfile?.verifiedAdult == true -> showCreateListing = true
                            else -> onRequireVerification()
                        }
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("offer_buddy_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Offer")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf(
                    "ALL" to "All",
                    "MATCH" to "Matchmaking",
                    "COMPANION" to "18+ Companions",
                    "GAMING" to "Gaming Buddies"
                )
                items(cats) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = {
                            viewModel.selectCategory(key)
                            deckIndex = 0
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (val state = listingsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val filtered = if (selectedCategory == "ALL") state.data
                else state.data.filter { it.category.equals(selectedCategory, ignoreCase = true) }

                if (filtered.isNotEmpty()) {
                    val safeDeckIdx = deckIndex.coerceIn(0, filtered.lastIndex)
                    val activeBuddy = filtered[safeDeckIdx]

                    // Velora Screenshot 2 Signature Fanned Card Deck!
                    item {
                        FannedBuddyDeck(
                            listings = filtered,
                            currentIndex = safeDeckIdx,
                            onSelectIndex = { deckIndex = it },
                            onGift = {
                                if (isGuest) onRequireSignIn("send gifts to buddies")
                                else onOpenGiftForBuddy(activeBuddy.displayName)
                            },
                            onChat = {
                                if (isGuest) onRequireSignIn("start a translated chat")
                                else onConnectChat(activeBuddy)
                            },
                            onBook = {
                                when {
                                    isGuest -> onRequireSignIn("book verified 18+ companions & gaming buddies")
                                    userProfile?.verifiedAdult == true -> bookingTarget = activeBuddy
                                    else -> onRequireVerification()
                                }
                            }
                        )
                    }

                    // Numbered Top Featured Row (Screenshot 2 Bottom: "1", "2", "3" Rank Tiles!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TOP FEATURED PROFILES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(filtered.take(4), key = { _, b -> "rank_${b.id}" }) { idx, buddy ->
                                    RankedPortraitCard(
                                        rank = idx + 1,
                                        buddy = buddy,
                                        onClick = { deckIndex = idx }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("ALL PROFILES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    items(filtered, key = { it.id }) { listing ->
                        BuddyCard(
                            listing = listing,
                            onBook = {
                                when {
                                    isGuest -> onRequireSignIn("book verified 18+ companions & gaming buddies")
                                    userProfile?.verifiedAdult == true -> bookingTarget = listing
                                    else -> onRequireVerification()
                                }
                            },
                            onGift = {
                                if (isGuest) onRequireSignIn("send gifts to buddies")
                                else onOpenGiftForBuddy(listing.displayName)
                            },
                            onChat = {
                                if (isGuest) onRequireSignIn("start a translated chat")
                                else onConnectChat(listing)
                            }
                        )
                    }
                }
            }
        }

        val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
        if (bookings.isNotEmpty()) {
            item {
                Text("YOUR CONFIRMED 18+ BOOKINGS", style = MaterialTheme.typography.labelMedium, color = vibeColors.verifiedGreen)
            }
            items(bookings, key = { it.id }) { booking ->
                BookingSummaryRow(booking)
            }
        }
    }

    if (bookingTarget != null) {
        BookBuddyDialog(
            listing = bookingTarget!!,
            onConfirm = { hours, paymentMethod ->
                viewModel.bookBuddy(bookingTarget!!, hours, paymentMethod)
                bookingTarget = null
            },
            onDismiss = { bookingTarget = null }
        )
    }

    if (showCreateListing) {
        CreateBuddyListingDialog(
            defaultName = userProfile?.displayName ?: "Verified Buddy",
            onCreate = { name, cat, role, city, langs, rate, bio ->
                viewModel.publishBuddyListing(name, cat, role, city, langs, rate, bio)
                showCreateListing = false
            },
            onDismiss = { showCreateListing = false }
        )
    }
}

@Composable
private fun FannedBuddyDeck(
    listings: List<BuddyListing>,
    currentIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onGift: () -> Unit,
    onChat: () -> Unit,
    onBook: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    val active = listings[currentIndex]

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fanned Stack Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp),
            contentAlignment = Alignment.Center
        ) {
            listings.forEachIndexed { idx, buddy ->
                val rel = idx - currentIndex
                if (kotlin.math.abs(rel) <= 2) {
                    val rotation by animateFloatAsState(
                        targetValue = rel * 10f,
                        animationSpec = spring(),
                        label = "deck_rot_$idx"
                    )
                    val offsetX by animateFloatAsState(
                        targetValue = rel * 46f,
                        animationSpec = spring(),
                        label = "deck_off_$idx"
                    )
                    val cardScale by animateFloatAsState(
                        targetValue = 1f - kotlin.math.abs(rel) * 0.11f,
                        animationSpec = spring(),
                        label = "deck_scale_$idx"
                    )
                    val resId = when {
                        buddy.category == "GAMING" -> R.drawable.img_creator_avatar_2_1796893904054
                        idx % 2 == 1 -> R.drawable.img_live_stage_banner_1796893903793
                        else -> R.drawable.img_creator_avatar_1_1796893905497
                    }

                    Box(
                        modifier = Modifier
                            .zIndex((10 - kotlin.math.abs(rel)).toFloat())
                            .graphicsLayer {
                                translationX = offsetX * density
                                rotationZ = rotation
                                scaleX = cardScale
                                scaleY = cardScale
                            }
                            .size(176.dp)
                            .shadow(if (rel == 0) 16.dp else 6.dp, RoundedCornerShape(28.dp))
                            .clip(RoundedCornerShape(28.dp))
                            .border(
                                width = if (rel == 0) 3.dp else 1.5.dp,
                                color = Color.White,
                                shape = RoundedCornerShape(28.dp)
                            )
                            .clickable { onSelectIndex(idx) }
                    ) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = buddy.displayName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                    )
                                )
                        )
                        if (rel == 0) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (buddy.hourlyRate <= 0.0) "Verified Match" else "$${buddy.hourlyRate.toInt()}/hr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Centered Typography (Velora Screenshot 2)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = active.personaRole,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(active.displayName, style = MaterialTheme.typography.headlineSmall)
                if (active.verifiedAdult) {
                    Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = vibeColors.verifiedGreen, modifier = Modifier.size(18.dp))
                }
                UserLevelBadge(level = 10 + currentIndex * 2)
            }
            Text(
                text = "${active.city} · ${active.languages} · ${active.maritalStatus}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Compact Frosted Capsule Controls (Prev / Actions / Next)
        Surface(
            color = vibeColors.softCardSurface,
            shape = CircleShape,
            border = BorderStroke(1.dp, vibeColors.borderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { onSelectIndex((currentIndex - 1 + listings.size) % listings.size) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous profile")
                }
                IconButton(
                    onClick = onGift,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(vibeColors.coinGold.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = "Send gift", tint = vibeColors.coinGold, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onChat,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Translate Chat", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = onBook,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(if (active.hourlyRate <= 0.0) "Connect" else "Book", fontSize = 12.sp)
                }
                IconButton(
                    onClick = { onSelectIndex((currentIndex + 1) % listings.size) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next profile")
                }
            }
        }
    }
}

@Composable
private fun RankedPortraitCard(
    rank: Int,
    buddy: BuddyListing,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .size(width = 114.dp, height = 142.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(
                    id = if (buddy.category == "GAMING") R.drawable.img_creator_avatar_2_1796893904054
                    else R.drawable.img_creator_avatar_1_1796893905497
                ),
                contentDescription = buddy.displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.8f))))
            )
            Text(
                text = rank.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(buddy.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(buddy.city, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
            }
        }
    }
}

@Composable
private fun BuddyCard(
    listing: BuddyListing,
    onBook: () -> Unit,
    onGift: () -> Unit,
    onChat: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(
                        id = if (listing.category == "GAMING") R.drawable.img_creator_avatar_2_1796893904054
                        else R.drawable.img_creator_avatar_1_1796893905497
                    ),
                    contentDescription = listing.displayName,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(listing.displayName, style = MaterialTheme.typography.titleMedium)
                        if (listing.verifiedAdult) {
                            Icon(Icons.Filled.Verified, contentDescription = "18+ Verified", tint = vibeColors.verifiedGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = listing.personaRole,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${listing.city} · ${listing.languages} · ${listing.maritalStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (listing.hourlyRate <= 0.0) "MATCH" else "$${listing.hourlyRate.toInt()}/hr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (listing.bio.isNotBlank()) {
                Text(listing.bio, style = MaterialTheme.typography.bodyMedium)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onGift,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = "Gift buddy", tint = vibeColors.coinGold, modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = onChat,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Translate")
                }
                Button(
                    onClick = onBook,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (listing.hourlyRate <= 0.0) "Connect" else "Book")
                }
            }
        }
    }
}

@Composable
private fun BookingSummaryRow(booking: BuddyBooking) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        color = vibeColors.softCardSurface,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${booking.buddyName} · ${booking.hours}h", style = MaterialTheme.typography.titleSmall)
                Text("${booking.personaRole} · ${booking.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "${booking.status} ($${booking.totalAmount.toInt()})",
                style = MaterialTheme.typography.labelMedium,
                color = vibeColors.verifiedGreen
            )
        }
    }
}

@Composable
private fun NearbyMapAndGroundingContent(
    viewModel: MatchViewModel,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit
) {
    val context = LocalContext.current
    val vibeColors = LocalVibeLinkColors.current
    val hangoutsState by viewModel.hangoutsState.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("Cozy gaming cafe or social coffee lounge") }
    var cityHint by remember { mutableStateOf("Kolkata, India") }
    var userLatLng by remember { mutableStateOf(LatLng(22.5726, 88.3639)) }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { perms ->
            locationGranted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
    )

    LaunchedEffect(locationGranted) {
        if (locationGranted) {
            try {
                val fused = LocationServices.getFusedLocationProviderClient(context)
                fused.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        userLatLng = LatLng(loc.latitude, loc.longitude)
                        cityHint = "${"%.3f".format(loc.latitude)}, ${"%.3f".format(loc.longitude)}"
                    }
                }
            } catch (_: SecurityException) {
            }
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLatLng, 12.5f)
    }
    LaunchedEffect(userLatLng) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(userLatLng, 12.5f)
    }

    val hasMapsKey = BuildConfig.MAPS_API_KEY.isNotBlank() && BuildConfig.MAPS_API_KEY != "MY_MAPS_API_KEY"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            if (hasMapsKey) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState
                    ) {
                        Marker(
                            state = MarkerState(position = userLatLng),
                            title = "VibeLink Meetup Zone",
                            snippet = "Verified 18+ hangout radar"
                        )
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = vibeColors.softCardSurface,
                    border = BorderStroke(1.dp, vibeColors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Interactive Google Map Ready", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Add MAPS_API_KEY in AI Studio Secrets to render live map tiles. Nearby Maps Grounding works right below!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!locationGranted) {
                            OutlinedButton(
                                onClick = {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Use My Location")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("FIND REAL MEETUP SPOTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = cityHint,
                onValueChange = { cityHint = it },
                label = { Text("City or Coordinates") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("What hangout or gaming cafe?") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (isGuest) onRequireSignIn("search grounded nearby hangouts")
                        else viewModel.searchGroundedHangouts(query, cityHint)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("search_hangouts_button")
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Search grounded hangouts")
                }
            }
        }

        when (val res = hangoutsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(res.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(14.dp))
                    }
                }
            }
            is UiState.Success -> {
                item {
                    GroundedResultCard(res.data) { uriString ->
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uriString)))
                        } catch (_: Exception) {
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun GroundedResultCard(
    result: GroundedHangoutResult,
    onOpenUri: (String) -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("VERIFIED GOOGLE MAPS PICKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(result.summaryText, style = MaterialTheme.typography.bodyMedium)
            if (result.places.isNotEmpty()) {
                result.places.forEach { place ->
                    Surface(
                        color = vibeColors.softCardSurface,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !place.uri.isNullOrBlank()) {
                                place.uri?.let(onOpenUri)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(place.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            if (!place.uri.isNullOrBlank()) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in Google Maps", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookBuddyDialog(
    listing: BuddyListing,
    onConfirm: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var hours by remember { mutableIntStateOf(1) }
    var paymentMethod by remember { mutableStateOf("VibePay Demo") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Book 18+ Buddy Session", style = MaterialTheme.typography.titleLarge)
                Text("${listing.displayName} · ${listing.personaRole}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Session Duration: $hours hr(s)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (hours > 1) hours-- }) { Text("-") }
                        OutlinedButton(onClick = { if (hours < 8) hours++ }) { Text("+") }
                    }
                }
                Text("Demo Payment Gateway", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("VibePay Demo", "UPI Demo", "Card Demo").forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }
                Text(
                    text = "Total: $${(listing.hourlyRate * hours).toInt()}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onConfirm(hours, paymentMethod) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Confirm & Pay") }
                }
            }
        }
    }
}

@Composable
private fun CreateBuddyListingDialog(
    defaultName: String,
    onCreate: (String, String, String, String, String, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var category by remember { mutableStateOf("COMPANION") }
    var role by remember { mutableStateOf("Friendly Mentor / Gaming Duo") }
    var city by remember { mutableStateOf("Kolkata") }
    var languages by remember { mutableStateOf("English, Bengali") }
    var rateText by remember { mutableStateOf("15") }
    var bio by remember { mutableStateOf("Verified 18+ social hangout & squad companion.") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Offer Verified 18+ Buddy Service", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MATCH", "COMPANION", "GAMING").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Personality / Persona Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rateText, onValueChange = { rateText = it }, label = { Text("Rate $/hr") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = languages, onValueChange = { languages = it }, label = { Text("Languages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val rate = rateText.toDoubleOrNull() ?: 0.0
                            onCreate(name, category, role, city, languages, rate, bio)
                        },
                        enabled = name.isNotBlank() && role.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Publish") }
                }
            }
        }
    }
}
