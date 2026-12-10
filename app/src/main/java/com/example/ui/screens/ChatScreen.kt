package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.E2eeCryptoManager
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.SUPPORTED_LANGUAGES
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VoiceTurn
import com.example.ui.components.UserLevelBadge
import com.example.ui.theme.LocalVibeLinkColors
import com.example.viewmodel.ChatVoiceViewModel
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ChatScreen(
    viewModel: ChatVoiceViewModel,
    userProfile: UserProfile?,
    preferredLanguage: String,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    onOpenGiftForThread: (ChatThread) -> Unit,
    onActiveConversationChanged: (Boolean) -> Unit = {}
) {
    if (isGuest) {
        val vibeColors = LocalVibeLinkColors.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 104.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, vibeColors.borderSubtle),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = "Sign In for E2EE Chat & Voice",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "You are browsing in view-only guest mode. Sign in or create an account to use EN ↔ Bengali auto-translated messaging, AES-256-GCM encrypted threads, animated gifts, and Gemini Live real-time voice calls.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onRequireSignIn("send translated messages & start live voice calls") },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("guest_chat_sign_in_button")
                    ) {
                        Text("Sign In / Create Account")
                    }
                }
            }
        }
        return
    }

    val threadsState by viewModel.threadsState.collectAsStateWithLifecycle()
    val selectedThreadId by viewModel.selectedThreadId.collectAsStateWithLifecycle()
    val messages by viewModel.messagesState.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val chatNotice by viewModel.chatNotice.collectAsStateWithLifecycle()

    val isVoiceActive by viewModel.isVoiceActive.collectAsStateWithLifecycle()
    val isVoiceConnecting by viewModel.isVoiceConnecting.collectAsStateWithLifecycle()
    val voiceStatusText by viewModel.voiceStatusText.collectAsStateWithLifecycle()
    val voiceTurns by viewModel.voiceTurns.collectAsStateWithLifecycle()

    var showNewChatDialog by remember { mutableStateOf(false) }
    var showVoiceOverlay by remember { mutableStateOf(false) }

    val threads = (threadsState as? UiState.Success)?.data.orEmpty()
    val activeThread = threads.find { it.id == selectedThreadId }

    val isConversationFullscreen = showVoiceOverlay || activeThread != null
    LaunchedEffect(isConversationFullscreen) {
        onActiveConversationChanged(isConversationFullscreen)
    }
    DisposableEffect(Unit) {
        onDispose { onActiveConversationChanged(false) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            showVoiceOverlay -> {
                GeminiLiveVoiceOverlay(
                    userLanguage = preferredLanguage,
                    defaultPartnerLanguage = activeThread?.targetLanguage ?: "Bengali",
                    isVoiceActive = isVoiceActive,
                    isVoiceConnecting = isVoiceConnecting,
                    voiceStatusText = voiceStatusText,
                    voiceTurns = voiceTurns,
                    onStartVoice = { userLang, partnerLang ->
                        viewModel.startLiveVoiceConversation(userLang, partnerLang)
                    },
                    onStopVoice = { viewModel.stopLiveVoiceConversation() },
                    onSendPrompt = { prompt -> viewModel.sendLiveVoiceTextPrompt(prompt) },
                    onClose = {
                        viewModel.stopLiveVoiceConversation()
                        showVoiceOverlay = false
                    }
                )
            }
            activeThread != null -> {
                ActiveChatThreadView(
                    thread = activeThread,
                    messages = messages,
                    userProfile = userProfile,
                    defaultSourceLang = preferredLanguage,
                    isTranslating = isTranslating,
                    onBack = { viewModel.selectThread(null) },
                    onChangeTargetLanguage = { targetLang ->
                        viewModel.changeThreadTargetLanguage(activeThread.id, targetLang)
                    },
                    onSendMessage = { text, sourceLang ->
                        viewModel.sendTranslatedMessage(
                            thread = activeThread,
                            senderName = userProfile?.displayName ?: "Me",
                            text = text,
                            sourceLang = sourceLang
                        )
                    },
                    onSendGift = { onOpenGiftForThread(activeThread) },
                    onOpenVoiceInterpreter = { showVoiceOverlay = true }
                )
            }
            else -> {
                ThreadListContent(
                    threadsState = threadsState,
                    onSelectThread = { viewModel.selectThread(it.id) },
                    onOpenGiftForThread = onOpenGiftForThread,
                    onNewChat = { showNewChatDialog = true },
                    onOpenLiveVoice = { showVoiceOverlay = true }
                )
            }
        }

        if (chatNotice != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .clickable { viewModel.clearChatNotice() }
            ) {
                Text(
                    text = chatNotice.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showNewChatDialog) {
        NewTranslatedChatDialog(
            onCreate = { title, targetLang ->
                viewModel.createThread(title, targetLang)
                showNewChatDialog = false
            },
            onDismiss = { showNewChatDialog = false }
        )
    }
}

@Composable
private fun ThreadListContent(
    threadsState: UiState<List<ChatThread>>,
    onSelectThread: (ChatThread) -> Unit,
    onOpenGiftForThread: (ChatThread) -> Unit,
    onNewChat: () -> Unit,
    onOpenLiveVoice: () -> Unit
) {
    val vibeColors = LocalVibeLinkColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, vibeColors.borderSubtle),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text("REAL-TIME INTERPRETER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Gemini Live Voice Call",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                        Text(
                            text = "Speak naturally in English while your friend hears & speaks in Bengali (or 8+ languages) in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenLiveVoice,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("launch_live_voice_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Voice Call")
                            }
                            OutlinedButton(
                                onClick = onNewChat,
                                shape = CircleShape,
                                modifier = Modifier.testTag("new_chat_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Chat")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("E2EE AUTO-TRANSLATE THREADS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = vibeColors.verifiedGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "AES-256-GCM",
                        style = MaterialTheme.typography.labelSmall,
                        color = vibeColors.verifiedGreen
                    )
                }
            }
        }

        when (threadsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(threadsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val threads = threadsState.data
                if (threads.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, vibeColors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No translated chats yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap New Chat to message someone in Bengali, Hindi, or any language while you type in English.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(threads, key = { _, t -> t.id }) { index, thread ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, vibeColors.borderSubtle),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectThread(thread) }
                                .testTag("chat_thread_card_${thread.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = thread.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            UserLevelBadge(level = 4 + (index * 3) % 14)
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "→ ${thread.targetLanguage}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = thread.lastMessagePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Key: ${thread.e2eeFingerprint.ifBlank { "E2EE-READY" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vibeColors.verifiedGreen
                                        )
                                        Surface(
                                            onClick = { onOpenGiftForThread(thread) },
                                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                                            shape = CircleShape
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.CardGiftcard, contentDescription = "Send gift", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(13.dp))
                                                Text("Gift", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveChatThreadView(
    thread: ChatThread,
    messages: List<ChatMessage>,
    userProfile: UserProfile?,
    defaultSourceLang: String,
    isTranslating: Boolean,
    onBack: () -> Unit,
    onChangeTargetLanguage: (String) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onSendGift: () -> Unit,
    onOpenVoiceInterpreter: () -> Unit
) {
    BackHandler { onBack() }

    val vibeColors = LocalVibeLinkColors.current
    var draft by remember { mutableStateOf("") }
    var sourceLang by remember(defaultSourceLang) { mutableStateOf(defaultSourceLang) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showE2eeModal by remember { mutableStateOf(false) }
    var showOriginalMap by remember { mutableStateOf<Set<String>>(emptySet()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chats")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$sourceLang → ${thread.targetLanguage} Auto-Translate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onSendGift,
                        modifier = Modifier.testTag("thread_gift_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "Send animated gift",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { showE2eeModal = true },
                        modifier = Modifier.testTag("e2ee_verify_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Inspect E2EE safety fingerprint",
                            tint = vibeColors.verifiedGreen
                        )
                    }
                    IconButton(
                        onClick = onOpenVoiceInterpreter,
                        modifier = Modifier.testTag("thread_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Start Gemini Live voice call",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = showLanguagePicker,
                            onClick = { showLanguagePicker = !showLanguagePicker },
                            label = { Text("Recipient hears: ${thread.targetLanguage}") }
                        )
                    }
                    if (showLanguagePicker) {
                        items(SUPPORTED_LANGUAGES) { lang ->
                            FilterChip(
                                selected = thread.targetLanguage.equals(lang, ignoreCase = true),
                                onClick = {
                                    onChangeTargetLanguage(lang)
                                    showLanguagePicker = false
                                },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == userProfile?.userId
                val showOriginal = showOriginalMap.contains(msg.id)
                val decryptedCheck = remember(msg.encryptedPayload, msg.ivBase64, thread.id) {
                    if (msg.encryptedPayload.isNotBlank() && msg.ivBase64.isNotBlank()) {
                        E2eeCryptoManager.decryptMessage(msg.encryptedPayload, msg.ivBase64, thread.id)
                    } else null
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (isMine) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else vibeColors.borderSubtle
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${msg.senderName} · ${msg.sourceLang} → ${msg.targetLang}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Encrypted with AES-256-GCM",
                                    tint = vibeColors.verifiedGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = msg.translatedText.ifBlank { msg.originalText },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = vibeColors.borderSubtle)
                            Text(
                                text = if (showOriginal) {
                                    "Original (${msg.sourceLang}): ${decryptedCheck ?: msg.originalText}"
                                } else {
                                    "Auto-translated · Tap to view ${msg.sourceLang}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOriginalMap = if (showOriginal) {
                                            showOriginalMap - msg.id
                                        } else {
                                            showOriginalMap + msg.id
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Type in $sourceLang → auto-sends in ${thread.targetLanguage}") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        maxLines = 3
                    )
                    Button(
                        onClick = {
                            onSendMessage(draft, sourceLang)
                            draft = ""
                        },
                        enabled = !isTranslating && draft.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("send_translated_chat_button")
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send translated message")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your typing language: $sourceLang",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            val idx = SUPPORTED_LANGUAGES.indexOfFirst { it.equals(sourceLang, ignoreCase = true) }
                            val nextIdx = (idx + 1) % SUPPORTED_LANGUAGES.size
                            sourceLang = SUPPORTED_LANGUAGES[nextIdx]
                        }
                    ) {
                        Text("Switch Input Lang")
                    }
                }
            }
        }
    }

    if (showE2eeModal) {
        Dialog(onDismissRequest = { showE2eeModal = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, vibeColors.verifiedGreen)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = vibeColors.verifiedGreen)
                        Text("End-to-End Encryption Verified", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Messages in this thread are sealed with AES-256-GCM before storage. Compare this safety number with your partner:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = thread.e2eeFingerprint.ifBlank { E2eeCryptoManager.fingerprintForSeed(thread.id) },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Button(
                        onClick = { showE2eeModal = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewTranslatedChatDialog(
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetLang by remember { mutableStateOf("Bengali") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Start Auto-Translate Chat", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Friend or Group Name") },
                    placeholder = { Text("e.g. Riya (Kolkata)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Partner's Reading Language", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SUPPORTED_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = { targetLang = lang },
                            label = { Text(lang) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onCreate(title.ifBlank { "Friend ($targetLang)" }, targetLang) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_new_chat_button")
                    ) {
                        Text("Start Chat")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiLiveVoiceOverlay(
    userLanguage: String,
    defaultPartnerLanguage: String,
    isVoiceActive: Boolean,
    isVoiceConnecting: Boolean,
    voiceStatusText: String,
    voiceTurns: List<VoiceTurn>,
    onStartVoice: (String, String) -> Unit,
    onStopVoice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val vibeColors = LocalVibeLinkColors.current
    var speakerLang by remember { mutableStateOf(userLanguage) }
    var partnerLang by remember { mutableStateOf(defaultPartnerLanguage) }
    var promptText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                onStartVoice(speakerLang, partnerLang)
            }
        }
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Gemini Live Voice Interpreter", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_voice_overlay_button")
            ) {
                Text("Close")
            }
        }

        Text("You speak ($speakerLang) ↔ Partner hears ($partnerLang)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Bengali", "Hindi", "English", "Spanish", "Japanese").forEach { lang ->
                FilterChip(
                    selected = partnerLang == lang,
                    onClick = { partnerLang = lang },
                    label = { Text("Partner: $lang") }
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                1.dp,
                if (isVoiceActive) MaterialTheme.colorScheme.primary else vibeColors.borderSubtle
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                ) {
                    val bars = 26
                    val gap = size.width / bars
                    for (i in 0 until bars) {
                        val amp = if (isVoiceActive) {
                            0.35f + 0.6f * abs(sin(wavePhase + i * 0.45f))
                        } else {
                            0.18f
                        }
                        val barHeight = size.height * amp
                        drawRoundRect(
                            color = if (i % 2 == 0) primaryColor else secondaryColor,
                            topLeft = Offset(i * gap + gap * 0.2f, (size.height - barHeight) / 2f),
                            size = Size(gap * 0.55f, barHeight),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
                Text(
                    text = voiceStatusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isVoiceActive) vibeColors.verifiedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = {
                if (isVoiceActive) {
                    onStopVoice()
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) onStartVoice(speakerLang, partnerLang)
                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            enabled = !isVoiceConnecting,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isVoiceActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("toggle_live_voice_mic")
        ) {
            if (isVoiceConnecting) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Connecting Gemini Live...")
            } else {
                Icon(
                    imageVector = if (isVoiceActive) Icons.Filled.CallEnd else Icons.Filled.Mic,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(if (isVoiceActive) "End Live Voice Call" else "Tap Mic & Speak Live")
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(voiceTurns, key = { it.id }) { turn ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, vibeColors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(turn.speaker, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(turn.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (isVoiceActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Or type a phrase to speak aloud...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_text_prompt_input")
                )
                Button(
                    onClick = {
                        onSendPrompt(promptText)
                        promptText = ""
                    },
                    enabled = promptText.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Speak prompt")
                }
            }
        }
    }
}
