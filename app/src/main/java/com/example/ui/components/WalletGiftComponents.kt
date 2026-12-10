package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.GiftBurstEvent
import com.example.model.GiftCatalog
import com.example.model.GiftCatalogItem
import com.example.model.LevelSystem
import com.example.model.LevelUpCelebration
import com.example.model.TopUpCatalog
import com.example.model.TopUpPack
import com.example.model.UserProfile
import com.example.model.WalletTransaction
import com.example.ui.theme.LocalVibeLinkColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WalletAndTopUpDialog(
    profile: UserProfile?,
    transactions: List<WalletTransaction>,
    isBusy: Boolean,
    onTopUp: (TopUpPack, String) -> Unit,
    onDismiss: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    val levelProgress = remember(profile?.xp) {
        LevelSystem.progressForXp(profile?.xp ?: 120L)
    }
    var selectedMethod by remember { mutableStateOf("UPI Demo") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, vibeColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = vibeColors.coinGold
                        )
                        Text("VibeWallet & Level", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close wallet")
                    }
                }

                // Level & XP Card
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UserLevelBadge(level = levelProgress.level)
                                Text(
                                    text = levelProgress.tierTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${levelProgress.currentXp} / ${levelProgress.nextLevelXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { levelProgress.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "Top up coins or send gifts in PK Battles & Live rooms to boost XP and unlock higher creator levels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Coins + Diamonds Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = vibeColors.softCardSurface,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("COINS BALANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${profile?.coinsBalance ?: 0}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = vibeColors.coinGold
                            )
                        }
                    }
                    Surface(
                        color = vibeColors.softCardSurface,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("DIAMONDS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Diamond, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${profile?.diamondsBalance ?: 0}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                Text("DEMO TOP-UP METHOD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI Demo", "Card Demo", "VibePay").forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                Text("RECHARGE PACKAGES (INCLUDES BONUS XP)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TopUpCatalog.PACKS.forEach { pack ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                1.dp,
                                if (pack.badge == "Most Popular") MaterialTheme.colorScheme.primary else vibeColors.borderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isBusy) { onTopUp(pack, selectedMethod) }
                                .testTag("topup_pack_${pack.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${pack.totalCoins} Coins",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (pack.badge != null) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = pack.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "+${pack.bonusCoins} bonus coins · +${pack.xpBonus} XP boost",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vibeColors.verifiedGreen
                                    )
                                }
                                Button(
                                    onClick = { onTopUp(pack, selectedMethod) },
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text(pack.priceDisplay)
                                    }
                                }
                            }
                        }
                    }
                }

                if (transactions.isNotEmpty()) {
                    HorizontalDivider(color = vibeColors.borderSubtle)
                    Text("RECENT WALLET ACTIVITY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    transactions.take(5).forEach { tx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tx.paymentMethod} · +${tx.xpGained} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = if (tx.coinsDelta >= 0) "+${tx.coinsDelta}" else "${tx.coinsDelta}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tx.coinsDelta >= 0) vibeColors.verifiedGreen else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GiftTrayDialog(
    recipientName: String,
    contextLabel: String,
    coinsBalance: Long,
    userLevel: Int,
    onSelectGift: (GiftCatalogItem) -> Unit,
    onOpenTopUp: () -> Unit,
    onDismiss: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current
    var selectedGift by remember { mutableStateOf(GiftCatalog.ITEMS.first()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, vibeColors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SEND GIFT · $contextLabel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text("To $recipientName", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(
                        onClick = {
                            onDismiss()
                            onOpenTopUp()
                        },
                        color = vibeColors.softCardSurface,
                        shape = CircleShape,
                        modifier = Modifier.testTag("gift_tray_topup_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = "Top up coins", tint = vibeColors.coinGold, modifier = Modifier.size(16.dp))
                            Text("$coinsBalance", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2 rows x 3 columns Gift Grid
                val rows = GiftCatalog.ITEMS.chunked(3)
                rows.forEach { rowGifts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowGifts.forEach { gift ->
                            val isSelected = selectedGift.id == gift.id
                            val accent = Color(gift.accentHex)
                            Surface(
                                onClick = { selectedGift = gift },
                                color = if (isSelected) accent.copy(alpha = 0.14f) else vibeColors.softCardSurface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else vibeColors.borderSubtle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gift_item_${gift.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(text = gift.emoji, fontSize = 26.sp)
                                    Text(
                                        text = gift.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${gift.coinCost} Coins",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vibeColors.coinGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+${gift.xpReward} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vibeColors.verifiedGreen
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = vibeColors.softCardSurface,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UserLevelBadge(level = userLevel)
                            Text(selectedGift.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("+${selectedGift.pkPoints} PK pts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            onSelectGift(selectedGift)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("confirm_send_gift_button")
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send (${selectedGift.coinCost})")
                    }
                }
            }
        }
    }
}

@Composable
fun GiftAnimationOverlay(
    event: GiftBurstEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.7f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.15f),
        modifier = modifier
    ) {
        if (event != null) {
            val burstProgress = remember(event.id) { Animatable(0f) }
            val bounceScale = remember(event.id) { Animatable(0.5f) }

            LaunchedEffect(event.id) {
                burstProgress.snapTo(0f)
                bounceScale.snapTo(0.5f)
                bounceScale.animateTo(1.18f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                bounceScale.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                burstProgress.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
            }

            val accent = Color(event.gift.accentHex)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                // Radial sparkling burst particles on Canvas
                Canvas(
                    modifier = Modifier
                        .size(280.dp)
                        .alpha((1f - burstProgress.value * 0.75f).coerceIn(0f, 1f))
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    val ringCount = 14
                    for (i in 0 until ringCount) {
                        val angle = (i * (360f / ringCount)) * (Math.PI / 180.0)
                        val r = maxR * (0.25f + 0.72f * burstProgress.value)
                        val pt = Offset(
                            x = center.x + (cos(angle) * r).toFloat(),
                            y = center.y + (sin(angle) * r).toFloat()
                        )
                        drawCircle(
                            color = if (i % 2 == 0) accent else Color(0xFFF59E0B),
                            radius = (14f * (1f - burstProgress.value * 0.6f)).coerceAtLeast(3f),
                            center = pt
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        radius = maxR * 0.85f,
                        center = center
                    )
                }

                // Floating Gift Banner Card
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(2.dp, accent),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .scale(bounceScale.value)
                        .offset { IntOffset(0, (-22f * burstProgress.value).roundToInt()) }
                        .padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(text = event.gift.emoji, fontSize = 44.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                UserLevelBadge(level = event.senderLevel)
                                Text(
                                    text = event.senderName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Sent ${event.gift.name} to ${event.recipientName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${event.gift.xpReward} XP · ${if (event.side == "SOLO") "Gift Blast" else "${event.side} +${event.gift.pkPoints} PK"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (event.comboCount > 1) {
                            Surface(
                                color = accent,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "x${event.comboCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelUpCelebrationOverlay(
    celebration: LevelUpCelebration?,
    onDismiss: () -> Unit
) {
    if (celebration == null) return
    val vibeColors = LocalVibeLinkColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, vibeColors.coinGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(vibeColors.coinGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = vibeColors.coinGold,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Text("LEVEL UP!", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                UserLevelBadge(level = celebration.newLevel)
                Text(
                    text = "You reached ${celebration.tierTitle} status (+${celebration.xpGained} XP)!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Awesome!")
                }
            }
        }
    }
}
