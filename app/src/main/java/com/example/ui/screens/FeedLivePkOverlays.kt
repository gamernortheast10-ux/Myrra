package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.LiveComment
import com.example.model.LiveStreamRoom
import com.example.model.PkBattle
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.ShopProduct
import com.example.ui.components.CameraPreviewBox
import com.example.ui.components.UserLevelBadge
import com.example.ui.theme.LocalVibeLinkColors
import kotlinx.coroutines.delay

@Composable
fun PkBattleArenaOverlay(
    battle: PkBattle,
    onSendGiftLeft: () -> Unit,
    onSendGiftRight: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val vibeColors = LocalVibeLinkColors.current

    var secondsRemaining by remember(battle.id) { mutableIntStateOf(battle.durationSeconds.toInt().coerceAtLeast(30)) }
    LaunchedEffect(battle.id) {
        while (secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
        }
    }

    val totalPoints = (battle.leftScore + battle.rightScore).coerceAtLeast(1L)
    val targetLeftRatio = (battle.leftScore.toFloat() / totalPoints.toFloat()).coerceIn(0.12f, 0.88f)
    val animatedLeftRatio by animateFloatAsState(
        targetValue = targetLeftRatio,
        animationSpec = tween(durationMillis = 550),
        label = "pk_bar_ratio"
    )

    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val timerLabel = "%02d:%02d".format(mins, secs)

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = vibeColors.pkRightRose,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "PK WAR LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = vibeColors.softCardSurface,
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (secondsRemaining > 0) timerLabel else "FINAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(battle.title, style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_pk_arena")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close PK War Arena")
                }
            }

            // Split Versus Arena Stage
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Challenger Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, vibeColors.pkLeftBlue),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_creator_avatar_1_1796893905497),
                            contentDescription = battle.leftHostName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserLevelBadge(level = battle.leftLevel.toInt())
                                Surface(color = vibeColors.pkLeftBlue, shape = CircleShape) {
                                    Text(
                                        text = "${battle.leftStreak}W",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column {
                                Text(battle.leftHostName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "${battle.leftScore} pts",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Right Challenger Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, vibeColors.pkRightRose),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_creator_avatar_2_1796893904054),
                            contentDescription = battle.rightHostName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserLevelBadge(level = battle.rightLevel.toInt())
                                Surface(color = vibeColors.pkRightRose, shape = CircleShape) {
                                    Text(
                                        text = "${battle.rightStreak}W",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column {
                                Text(battle.rightHostName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = "${battle.rightScore} pts",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color(0xFFFDA4AF),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Animated PK Tug-of-War Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(vibeColors.pkRightRose)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedLeftRatio)
                            .background(vibeColors.pkLeftBlue),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = " ${battle.leftScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "${battle.rightScore} ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
                val leaderText = when {
                    battle.leftScore > battle.rightScore -> "${battle.leftHostName} leads by ${battle.leftScore - battle.rightScore} pts"
                    battle.rightScore > battle.leftScore -> "${battle.rightHostName} leads by ${battle.rightScore - battle.leftScore} pts"
                    else -> "Tied battle! Send a gift to break the tie"
                }
                Text(
                    text = leaderText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Last Gift Feed Pill
            if (battle.lastGiftLabel.isNotBlank()) {
                Surface(
                    color = vibeColors.softCardSurface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = vibeColors.coinGold)
                        UserLevelBadge(level = battle.lastSenderLevel.toInt().coerceAtLeast(1))
                        Text(
                            text = "${battle.lastSenderName} triggered ${battle.lastGiftLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Dual Support Gift Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onSendGiftLeft,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = vibeColors.pkLeftBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pk_gift_left_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gift ${battle.leftHostName.split(" ").first()}", maxLines = 1)
                }
                Button(
                    onClick = onSendGiftRight,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = vibeColors.pkRightRose),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("pk_gift_right_button")
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gift ${battle.rightHostName.split(" ").first()}", maxLines = 1)
                }
            }

            Spacer(Modifier.weight(1f))

            Surface(
                color = vibeColors.softCardSurface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Every gift in PK War awards XP to level up your VibeLink profile and launches an arena animation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(74.dp))
        }
    }
}

@Composable
fun LiveStreamOverlay(
    room: LiveStreamRoom,
    comments: List<LiveComment>,
    preferredLanguage: String,
    products: List<ShopProduct>,
    onSendComment: (String, String) -> Unit,
    onSendGiftToHost: () -> Unit,
    onBuyPinned: (ShopProduct) -> Unit,
    onDownloadForOfflineEdit: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val vibeColors = LocalVibeLinkColors.current
    var draftComment by remember { mutableStateOf("") }
    var targetLang by remember { mutableStateOf(if (preferredLanguage == "Bengali") "English" else "Bengali") }
    var heartBurstCount by remember { mutableIntStateOf(0) }
    var useCameraFeed by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> useCameraFeed = granted }
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                if (useCameraFeed) {
                    CameraPreviewBox(modifier = Modifier.fillMaxSize())
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_live_stage_banner_1796893903793),
                        contentDescription = room.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "QQ LIVE · ${room.viewerCount} watching · $${room.gmvTotal.toInt()} GMV",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(room.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(
                                text = "Host: ${room.hostName} · Stream not auto-saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_live_overlay")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close live stream", tint = Color.White)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) useCameraFeed = !useCameraFeed
                                else cameraLauncher.launch(Manifest.permission.CAMERA)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (useCameraFeed) "Stage" else "Camera", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onDownloadForOfflineEdit,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Save & Edit", fontSize = 12.sp)
                        }
                        Button(
                            onClick = onSendGiftToHost,
                            colors = ButtonDefaults.buttonColors(containerColor = vibeColors.coinGold, contentColor = Color.Black),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("live_send_gift_button")
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gift", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { heartBurstCount++ }) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Send live heart", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            val pinnedProduct = products.find { it.id == room.pinnedProductId } ?: products.firstOrNull()
            if (pinnedProduct != null) {
                Surface(
                    color = vibeColors.softCardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, vibeColors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trending_product_1_1796893904256),
                            contentDescription = pinnedProduct.title,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PINNED LIVE DEAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(pinnedProduct.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$${pinnedProduct.price} · ${pinnedProduct.vendorName}", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(onClick = { onBuyPinned(pinnedProduct) }, shape = CircleShape) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Buy")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Live Translate ($preferredLanguage → $targetLang)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        val idx = SUPPORTED_LANGUAGES.indexOf(targetLang)
                        targetLang = SUPPORTED_LANGUAGES[(idx + 1) % SUPPORTED_LANGUAGES.size]
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(targetLang, style = MaterialTheme.typography.labelSmall)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(comments, key = { it.id }) { comment ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, vibeColors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(comment.authorName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(comment.translatedText, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Original (${comment.sourceLang}): ${comment.originalText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftComment,
                    onValueChange = { draftComment = it },
                    placeholder = { Text("Say something in $preferredLanguage...") },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onSendComment(draftComment, targetLang)
                        draftComment = ""
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send live comment", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun CreateMomentDialog(
    onPublish: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var seedTag by remember { mutableStateOf("#DailyMoment") }
    var pickedMedia by remember { mutableStateOf("stage_banner") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) pickedMedia = uri.toString() }
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Share Daily Moment or Seed", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("What's happening?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("#DailyMoment", "#TechSeeds", "#GamingSeeds").forEach { tag ->
                        FilterChip(
                            selected = seedTag == tag,
                            onClick = { seedTag = tag },
                            label = { Text(tag, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedMedia.startsWith("content://")) "Photo Attached" else "Attach Photo (Photo Picker)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onPublish(caption, seedTag, pickedMedia) },
                        enabled = caption.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Publish") }
                }
            }
        }
    }
}

@Composable
fun GoLiveSetupDialog(
    products: List<ShopProduct>,
    onStartLive: (String, String, ShopProduct?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Velora Studio Drop & Live Q&A") }
    var category by remember { mutableStateOf("Live Shop") }
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Start QQ-Style Live Room", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "Note: Live broadcasts are NOT auto-saved to your channel. Download locally afterward to edit & upload with cloud backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Stream Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Live Shop", "Gaming", "Music").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                if (products.isNotEmpty()) {
                    Text("Pin Live Shopping Product", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(products) { prod ->
                            FilterChip(
                                selected = selectedProduct?.id == prod.id,
                                onClick = { selectedProduct = prod },
                                label = { Text("${prod.title.take(18)} ($${prod.price})") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onStartLive(title, category, selectedProduct) },
                        enabled = title.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f)
                    ) { Text("Go Live Now") }
                }
            }
        }
    }
}

@Composable
fun StartPkWarDialog(
    defaultHostName: String,
    onStartPk: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("$defaultHostName vs Squad PK Showdown") }
    var opponentName by remember { mutableStateOf("Riya Roy") }
    var category by remember { mutableStateOf("Music PK") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SportsKabaddi, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Launch Live PK War", style = MaterialTheme.typography.titleLarge)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Battle Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opponentName,
                    onValueChange = { opponentName = it },
                    label = { Text("Challenger Opponent Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Music PK", "Gaming PK", "Talent PK").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onStartPk(title, opponentName, category) },
                        enabled = title.trim().length >= 2 && opponentName.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_start_pk_button")
                    ) { Text("Start PK") }
                }
            }
        }
    }
}
