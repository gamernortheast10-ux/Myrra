package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.ReelItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.LocalVibeLinkColors
import com.example.viewmodel.ReelsViewModel
import kotlinx.coroutines.launch

@Composable
fun ReelsScreen(
    viewModel: ReelsViewModel,
    userProfile: UserProfile?,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    onOpenGiftForCreator: (String) -> Unit,
    openStudioInitially: Boolean = false
) {
    val context = LocalContext.current
    val vibeColors = LocalVibeLinkColors.current
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val offlineIds by viewModel.offlineReelIds.collectAsStateWithLifecycle()
    val downloadingId by viewModel.downloadingReelId.collectAsStateWithLifecycle()
    val studioMessage by viewModel.studioMessage.collectAsStateWithLifecycle()

    var editingReel by remember { mutableStateOf<ReelItem?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    var showGridExplore by remember { mutableStateOf(false) }
    var startPageIndex by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                editingReel = ReelItem(
                    id = "local_pick",
                    creatorName = userProfile?.displayName ?: "Creator",
                    title = "My Offline Edited Reel",
                    videoUrl = uri.toString(),
                    filterName = "Warm Editorial",
                    captionOverlay = "Edited locally with VibeLink Studio"
                )
            }
        }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = reelsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val reels = state.data
                LaunchedEffect(openStudioInitially, reels) {
                    if (openStudioInitially && editingReel == null && reels.isNotEmpty()) {
                        editingReel = reels.first()
                    }
                }

                if (reels.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("No Reels yet", style = MaterialTheme.typography.titleLarge)
                            Button(onClick = {
                                if (isGuest) onRequireSignIn("open the offline reel studio")
                                else videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }) {
                                Text("Open Offline Reel Studio")
                            }
                        }
                    }
                } else if (showGridExplore) {
                    // Velora Screenshot 1 Right Screen: Crisp 3-Column Visual Grid!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("EXPLORE TRENDING REELS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                onClick = { showGridExplore = false },
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Text("Player", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 104.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(reels, key = { _, item -> item.id }) { idx, reel ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .aspectRatio(0.82f)
                                        .clickable {
                                            startPageIndex = idx
                                            showGridExplore = false
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            painter = painterResource(
                                                id = if (idx % 2 == 0) R.drawable.img_live_stage_banner_1796893903793
                                                else R.drawable.img_creator_avatar_2_1796893904054
                                            ),
                                            contentDescription = reel.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = reel.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${reel.creatorName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.75f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(initialPage = startPageIndex.coerceIn(0, reels.lastIndex), pageCount = { reels.size })
                    LaunchedEffect(startPageIndex) {
                        if (startPageIndex in reels.indices && pagerState.currentPage != startPageIndex) {
                            scope.launch { pagerState.scrollToPage(startPageIndex) }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        VerticalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val reel = reels[page]
                            val isCurrentPage = pagerState.currentPage == page
                            val isOffline = offlineIds.contains(reel.id)
                            val localFile = viewModel.localOfflineFileIfExists(context, reel.id)
                            val playUri = if (localFile != null) Uri.fromFile(localFile).toString() else reel.videoUrl

                            ReelPage(
                                reel = reel,
                                playUri = playUri,
                                isCurrentPage = isCurrentPage,
                                isMuted = isMuted,
                                isOfflineSaved = isOffline,
                                isDownloading = downloadingId == reel.id,
                                onToggleMute = { isMuted = !isMuted },
                                onLike = {
                                    if (isGuest) onRequireSignIn("like reels")
                                    else viewModel.likeReel(reel)
                                },
                                onGiftCreator = {
                                    if (isGuest) onRequireSignIn("send animated gifts to reel creators")
                                    else onOpenGiftForCreator(reel.creatorName)
                                },
                                onDownloadOffline = {
                                    if (isGuest) onRequireSignIn("download reels for offline editing")
                                    else viewModel.downloadReelForOffline(context, reel)
                                },
                                onOpenEditor = {
                                    if (isGuest) onRequireSignIn("edit and publish reels")
                                    else editingReel = reel
                                },
                                onPickLocalVideo = {
                                    if (isGuest) {
                                        onRequireSignIn("upload videos to your channel")
                                    } else {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    }
                                }
                            )
                        }

                        // Top-Right Grid Explore Switcher Pill
                        Surface(
                            onClick = { showGridExplore = true },
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp)
                                .testTag("reels_grid_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.GridView, contentDescription = "Grid view", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Grid", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (studioMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .clickable { viewModel.clearStudioMessage() }
            ) {
                Text(
                    text = studioMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (editingReel != null) {
        OfflineReelStudioDialog(
            initialReel = editingReel!!,
            onPublish = { title, filter, captionOverlay, trimStartMs, trimEndMs ->
                viewModel.publishEditedReel(
                    creatorName = userProfile?.displayName ?: "Vibe Creator",
                    title = title,
                    sourceVideoUrl = editingReel!!.videoUrl,
                    filterName = filter,
                    captionOverlay = captionOverlay,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs
                )
                editingReel = null
            },
            onDismiss = { editingReel = null }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ReelPage(
    reel: ReelItem,
    playUri: String,
    isCurrentPage: Boolean,
    isMuted: Boolean,
    isOfflineSaved: Boolean,
    isDownloading: Boolean,
    onToggleMute: () -> Unit,
    onLike: () -> Unit,
    onGiftCreator: () -> Unit,
    onDownloadOffline: () -> Unit,
    onOpenEditor: () -> Unit,
    onPickLocalVideo: () -> Unit
) {
    val context = LocalContext.current
    val vibeColors = LocalVibeLinkColors.current

    val exoPlayer = remember(playUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playUri))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }

    LaunchedEffect(isCurrentPage, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
        exoPlayer.playWhenReady = isCurrentPage
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    val filterTint = when (reel.filterName) {
        "Hyper Magenta" -> Color(0x28E11D48)
        "Obsidian Noir" -> Color(0x440E1019)
        "Warm Gold" -> Color(0x24D97706)
        else -> Color(0x18332F7A)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view -> view.player = exoPlayer },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(filterTint)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = vibeColors.verifiedGreen, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isOfflineSaved) "Offline · ${reel.filterName}" else "${reel.filterName} · Cloud",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        // Right Action Rail (padded clear of floating bottom pill)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onLike,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = "Like reel", tint = MaterialTheme.colorScheme.secondary)
                }
                Text("${reel.likesCount}", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onGiftCreator,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(vibeColors.coinGold)
                        .testTag("reel_gift_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = "Gift creator", tint = Color.Black)
                }
                Text("Gift", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onDownloadOffline,
                    enabled = !isDownloading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("download_reel_button")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = if (isOfflineSaved) Icons.Filled.DownloadDone else Icons.Filled.Download,
                            contentDescription = "Download reel for offline editing",
                            tint = if (isOfflineSaved) vibeColors.verifiedGreen else Color.White
                        )
                    }
                }
                Text(if (isOfflineSaved) "Offline" else "Save", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onOpenEditor,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("edit_reel_studio_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Open offline reel editor", tint = MaterialTheme.colorScheme.onPrimary)
                }
                Text("Edit", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onPickLocalVideo,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = "Pick local video", tint = Color.White)
                }
                Text("Upload", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Toggle audio mute",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 88.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "@${reel.creatorName}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = reel.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            if (reel.captionOverlay.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = reel.captionOverlay,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                text = "Trim: ${reel.trimStartMs / 1000}s – ${reel.trimEndMs / 1000}s · ${reel.category}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfflineReelStudioDialog(
    initialReel: ReelItem,
    onPublish: (String, String, String, Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialReel.title) }
    var captionOverlay by remember { mutableStateOf(initialReel.captionOverlay) }
    var selectedFilter by remember { mutableStateOf(initialReel.filterName) }
    var trimRange by remember { mutableStateOf(0f..15f) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Offline Reel Studio & Cloud Backup", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Edit your downloaded clip offline (trim, filter preset, caption overlay), then upload directly to your channel with cloud backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Channel Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = captionOverlay,
                    onValueChange = { captionOverlay = it },
                    label = { Text("Translated Subtitle / Caption Overlay") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Filter Preset", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Warm Editorial", "Hyper Magenta", "Obsidian Noir", "Warm Gold").forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) }
                        )
                    }
                }
                Text(
                    text = "Trim Window: ${trimRange.start.toInt()}s to ${trimRange.endInclusive.toInt()}s",
                    style = MaterialTheme.typography.labelLarge
                )
                RangeSlider(
                    value = trimRange,
                    onValueChange = { trimRange = it },
                    valueRange = 0f..30f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onPublish(
                                title,
                                selectedFilter,
                                captionOverlay,
                                (trimRange.start * 1000).toLong(),
                                (trimRange.endInclusive * 1000).toLong()
                            )
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_edited_reel_button")
                    ) {
                        Text("Upload & Backup")
                    }
                }
            }
        }
    }
}
