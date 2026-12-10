package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LiveStreamRoom
import com.example.model.MomentPost
import com.example.model.PkBattle
import com.example.model.ShopProduct
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserLevelBadge
import com.example.ui.theme.DancingScriptFontFamily
import com.example.ui.theme.LocalVibeLinkColors
import com.example.viewmodel.FeedViewModel

private val SEED_TAGS = listOf("All", "#TechSeeds", "#GamingSeeds", "#DailyMoment", "#MusicVibe")

@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    userProfile: UserProfile?,
    preferredLanguage: String,
    products: List<ShopProduct>,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    onOpenGiftForTarget: (recipientName: String, contextLabel: String, pkBattleId: String?, pkSide: String?, streamId: String?) -> Unit,
    onAddToCart: (ShopProduct) -> Unit,
    onJumpToOfflineStudio: () -> Unit
) {
    val momentsState by viewModel.momentsState.collectAsStateWithLifecycle()
    val liveStreamsState by viewModel.liveStreamsState.collectAsStateWithLifecycle()
    val pkBattlesState by viewModel.pkBattlesState.collectAsStateWithLifecycle()
    val selectedSeed by viewModel.selectedSeedFilter.collectAsStateWithLifecycle()
    val activeStreamId by viewModel.activeStreamId.collectAsStateWithLifecycle()
    val activePkBattleId by viewModel.activePkBattleId.collectAsStateWithLifecycle()
    val liveComments by viewModel.liveCommentsState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var showCreateMoment by remember { mutableStateOf(false) }
    var showGoLiveDialog by remember { mutableStateOf(false) }
    var showStartPkDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var feedModeTab by remember { mutableIntStateOf(0) } // 0 = All Editorial, 1 = PK Wars Focus

    val vibeColors = LocalVibeLinkColors.current
    val liveStreams = (liveStreamsState as? UiState.Success)?.data.orEmpty()
    val pkBattles = (pkBattlesState as? UiState.Success)?.data.orEmpty()
    val activeRoom = liveStreams.find { it.id == activeStreamId }
    val activePk = pkBattles.find { it.id == activePkBattleId }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (actionMessage != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.clearActionMessage() }
                    ) {
                        Text(
                            text = actionMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Segmented Switch + Search Pill + Quick Create Row (Velora Editorial Header)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = vibeColors.softCardSurface,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            listOf("Explore Moments", "PK War Arena").forEachIndexed { idx, label ->
                                val active = feedModeTab == idx
                                Surface(
                                    color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shape = CircleShape,
                                    shadowElevation = if (active) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { feedModeTab = idx }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search moments, hosts, PK wars...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = vibeColors.borderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isGuest) onRequireSignIn("start a live stream")
                                else showGoLiveDialog = true
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, vibeColors.borderSubtle),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("go_live_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Go Live", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (isGuest) onRequireSignIn("launch a Live PK War")
                                else showStartPkDialog = true
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, vibeColors.pkRightRose.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = vibeColors.pkRightRose),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_pk_war_button")
                        ) {
                            Icon(Icons.Filled.SportsKabaddi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PK War", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (isGuest) onRequireSignIn("post daily moments")
                                else showCreateMoment = true
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_moment_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Post", maxLines = 1)
                        }
                    }
                }
            }

            // Section 1: Featured Live Shopping Rooms (Screenshot 1 Hero Carousel Style)
            if (feedModeTab == 0 && liveStreams.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "EXCLUSIVE LIVE STAGE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text("Trending Live Rooms", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = "VibeLink Studio",
                                    fontFamily = DancingScriptFontFamily,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(liveStreams, key = { it.id }) { stream ->
                                EditorialLiveHeroCard(
                                    stream = stream,
                                    onClick = { viewModel.openLiveStream(stream.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: BLAST TODAY · Live PK Wars (Screenshot 1 2-Column Alabaster Cards!)
            if (pkBattles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "BLAST TODAY · PK WAR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val pkChunks = pkBattles.chunked(2)
                        pkChunks.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { battle ->
                                    PkBlastCard(
                                        battle = battle,
                                        onClick = { viewModel.openPkBattle(battle.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            if (feedModeTab == 0) {
                // Filter Bar
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SEED_TAGS) { tag ->
                            FilterChip(
                                selected = selectedSeed == tag,
                                onClick = { viewModel.selectSeedFilter(tag) },
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                // Section 3: Moments Feed
                when (val state = momentsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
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
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    is UiState.Success -> {
                        val filtered = state.data.filter { post ->
                            val matchesSeed = selectedSeed == "All" || post.seedTag.equals(selectedSeed, ignoreCase = true)
                            val matchesSearch = searchQuery.isBlank() ||
                                post.caption.contains(searchQuery, ignoreCase = true) ||
                                post.authorName.contains(searchQuery, ignoreCase = true)
                            matchesSeed && matchesSearch
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    color = vibeColors.softCardSurface,
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("No moments match your filter", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Share a daily moment or start a PK War to light up the feed!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { post ->
                                MomentPostCard(
                                    post = post,
                                    onLike = {
                                        if (isGuest) onRequireSignIn("like moments")
                                        else viewModel.likeMoment(post)
                                    },
                                    onSendGift = {
                                        if (isGuest) onRequireSignIn("send animated gifts")
                                        else onOpenGiftForTarget(post.authorName, "MOMENT GIFT", null, null, null)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Live Stream Overlay
        if (activeRoom != null) {
            LiveStreamOverlay(
                room = activeRoom,
                comments = liveComments,
                preferredLanguage = preferredLanguage,
                products = products,
                onSendComment = { text, targetLang ->
                    if (isGuest) {
                        onRequireSignIn("send translated live comments")
                    } else {
                        viewModel.sendTranslatedLiveComment(
                            streamId = activeRoom.id,
                            authorName = userProfile?.displayName ?: "Viewer",
                            text = text,
                            sourceLang = preferredLanguage,
                            targetLang = targetLang
                        )
                    }
                },
                onSendGiftToHost = {
                    if (isGuest) {
                        onRequireSignIn("send gifts during live streams")
                    } else {
                        onOpenGiftForTarget(activeRoom.hostName, "LIVE ROOM", null, null, activeRoom.id)
                    }
                },
                onBuyPinned = { prod ->
                    if (isGuest) {
                        onRequireSignIn("shop from live streams")
                    } else {
                        onAddToCart(prod)
                        viewModel.recordLivePurchase(activeRoom.id, prod.price)
                    }
                },
                onDownloadForOfflineEdit = {
                    if (isGuest) {
                        onRequireSignIn("download and edit live clips")
                    } else {
                        viewModel.closeLiveStream()
                        onJumpToOfflineStudio()
                    }
                },
                onClose = { viewModel.closeLiveStream() }
            )
        }

        // Full-Screen PK War Arena Overlay
        if (activePk != null) {
            PkBattleArenaOverlay(
                battle = activePk,
                onSendGiftLeft = {
                    if (isGuest) onRequireSignIn("support creators in Live PK Wars")
                    else onOpenGiftForTarget(activePk.leftHostName, "PK LEFT", activePk.id, "LEFT", null)
                },
                onSendGiftRight = {
                    if (isGuest) onRequireSignIn("support creators in Live PK Wars")
                    else onOpenGiftForTarget(activePk.rightHostName, "PK RIGHT", activePk.id, "RIGHT", null)
                },
                onClose = { viewModel.closePkBattle() }
            )
        }
    }

    if (showCreateMoment) {
        CreateMomentDialog(
            onPublish = { caption, seedTag, mediaKey ->
                viewModel.createMoment(
                    authorName = userProfile?.displayName ?: "Vibe Creator",
                    authorVerified = userProfile?.verifiedAdult == true,
                    caption = caption,
                    seedTag = seedTag,
                    mediaKey = mediaKey
                )
                showCreateMoment = false
            },
            onDismiss = { showCreateMoment = false }
        )
    }

    if (showGoLiveDialog) {
        GoLiveSetupDialog(
            products = products,
            onStartLive = { title, category, pinnedProduct ->
                viewModel.startGoLiveRoom(
                    hostName = userProfile?.displayName ?: "Vibe Host",
                    title = title,
                    category = category,
                    pinnedProduct = pinnedProduct
                )
                showGoLiveDialog = false
            },
            onDismiss = { showGoLiveDialog = false }
        )
    }

    if (showStartPkDialog) {
        StartPkWarDialog(
            defaultHostName = userProfile?.displayName ?: "Host",
            onStartPk = { title, opponent, category ->
                viewModel.startPkWar(
                    hostName = userProfile?.displayName ?: "Host",
                    opponentName = opponent,
                    title = title,
                    category = category,
                    hostLevel = userProfile?.level ?: 2L
                )
                showStartPkDialog = false
            },
            onDismiss = { showStartPkDialog = false }
        )
    }
}

@Composable
private fun EditorialLiveHeroCard(stream: LiveStreamRoom, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(268.dp)
            .height(148.dp)
            .clickable(onClick = onClick)
            .testTag("live_room_card_${stream.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_live_stage_banner_1796893903793),
                contentDescription = stream.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(color = MaterialTheme.colorScheme.secondary, shape = CircleShape) {
                        Text(
                            text = "LIVE · ${stream.viewerCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(color = Color.Black.copy(alpha = 0.55f), shape = CircleShape) {
                        Text(
                            text = "$${stream.gmvTotal.toInt()} GMV",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stream.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stream.hostName} · ${stream.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.90f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Join live stream",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PkBlastCard(
    battle: PkBattle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vibeColors = LocalVibeLinkColors.current
    Surface(
        color = vibeColors.softCardSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("pk_battle_card_${battle.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Circular medallion with overlapping mini avatars + 99+ pill (Velora BLAST TODAY layout)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_creator_avatar_1_1796893905497),
                    contentDescription = battle.leftHostName,
                    modifier = Modifier
                        .offset(x = (-22).dp)
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, vibeColors.pkLeftBlue, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Image(
                    painter = painterResource(id = R.drawable.img_creator_avatar_2_1796893904054),
                    contentDescription = battle.rightHostName,
                    modifier = Modifier
                        .offset(x = 22.dp)
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, vibeColors.pkRightRose, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "PK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = battle.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${battle.leftHostName.split(" ").first()} vs ${battle.rightHostName.split(" ").first()}",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${battle.leftScore} · ${battle.rightScore} pts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MomentPostCard(
    post: MomentPost,
    onLike: () -> Unit,
    onSendGift: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    val scale = remember { Animatable(1f) }
    var likedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(likedOnce) {
        if (likedOnce) {
            scale.animateTo(1.25f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
            scale.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, vibeColors.borderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(
                        id = if (post.mediaKey == "avatar_2") R.drawable.img_creator_avatar_2_1796893904054
                        else R.drawable.img_creator_avatar_1_1796893905497
                    ),
                    contentDescription = "${post.authorName} avatar",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(post.authorName, style = MaterialTheme.typography.titleSmall)
                        if (post.authorVerified) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Verified creator",
                                tint = vibeColors.verifiedGreen,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        UserLevelBadge(level = if (post.authorVerified) 12 else 5)
                    }
                    Text(
                        text = post.seedTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (post.mediaKey.startsWith("content://") || post.mediaKey.startsWith("http")) {
                AsyncImage(
                    model = post.mediaKey,
                    contentDescription = post.caption,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                val resId = when (post.mediaKey) {
                    "avatar_2" -> R.drawable.img_creator_avatar_2_1796893904054
                    "product_1" -> R.drawable.img_trending_product_1_1796893904256
                    else -> R.drawable.img_live_stage_banner_1796893903793
                }
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = post.caption,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(195.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Text(post.caption, style = MaterialTheme.typography.bodyLarge)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            likedOnce = !likedOnce
                            onLike()
                        },
                        modifier = Modifier.scale(scale.value)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Like moment",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text("${post.likesCount} likes", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${post.commentsCount} comments",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        onClick = onSendGift,
                        color = vibeColors.softCardSurface,
                        shape = CircleShape,
                        modifier = Modifier.testTag("moment_gift_button_${post.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = "Send gift", tint = vibeColors.coinGold, modifier = Modifier.size(15.dp))
                            Text("Gift", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
