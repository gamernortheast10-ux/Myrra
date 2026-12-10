package com.example.viewmodel

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.VibeAiService
import com.example.data.VibeRepository
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.UiState
import com.example.model.VoiceTurn
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ChatVoiceVM"

@OptIn(PublicPreviewAPI::class)
class ChatVoiceViewModel(
    private val repository: VibeRepository,
    private val aiService: VibeAiService,
    private val currentUserId: String
) : ViewModel() {

    val threadsState: StateFlow<UiState<List<ChatThread>>> = repository.observeChatThreads(currentUserId)
        .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chat threads", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load chats"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedThreadId = MutableStateFlow<String?>(null)
    val selectedThreadId: StateFlow<String?> = _selectedThreadId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<List<ChatMessage>> = _selectedThreadId
        .flatMapLatest { threadId ->
            if (threadId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeChatMessages(currentUserId, threadId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _chatNotice = MutableStateFlow<String?>(null)
    val chatNotice: StateFlow<String?> = _chatNotice.asStateFlow()

    // Gemini Live Voice state
    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    private val _isVoiceConnecting = MutableStateFlow(false)
    val isVoiceConnecting: StateFlow<Boolean> = _isVoiceConnecting.asStateFlow()

    private val _voiceStatusText = MutableStateFlow("Tap Mic to start real-time Gemini Live voice conversation")
    val voiceStatusText: StateFlow<String> = _voiceStatusText.asStateFlow()

    private val _voiceTurns = MutableStateFlow<List<VoiceTurn>>(emptyList())
    val voiceTurns: StateFlow<List<VoiceTurn>> = _voiceTurns.asStateFlow()

    private var liveSession: LiveSession? = null
    private var voiceJob: Job? = null

    fun selectThread(threadId: String?) {
        _selectedThreadId.value = threadId
    }

    fun clearChatNotice() {
        _chatNotice.value = null
    }

    fun createThread(title: String, targetLanguage: String) {
        viewModelScope.launch {
            val res = repository.createChatThread(title, targetLanguage)
            res.onSuccess { newId ->
                _selectedThreadId.value = newId
            }.onFailure { err ->
                _chatNotice.value = err.localizedMessage ?: "Failed to create chat."
            }
        }
    }

    fun changeThreadTargetLanguage(threadId: String, targetLanguage: String) {
        viewModelScope.launch {
            repository.updateThreadTargetLanguage(threadId, targetLanguage)
            _chatNotice.value = "Auto-translate target switched to $targetLanguage"
        }
    }

    fun sendTranslatedMessage(
        thread: ChatThread,
        senderName: String,
        text: String,
        sourceLang: String
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _isTranslating.value = true
            val translationRes = aiService.translateMessage(
                text = trimmed,
                sourceLanguage = sourceLang,
                targetLanguage = thread.targetLanguage
            )
            val translatedText = translationRes.getOrElse { err ->
                _isTranslating.value = false
                _chatNotice.value = "Translation error: ${err.localizedMessage}"
                return@launch
            }
            val writeRes = repository.sendEncryptedTranslatedMessage(
                thread = thread,
                senderName = senderName,
                originalText = trimmed,
                translatedText = translatedText,
                sourceLang = sourceLang,
                targetLang = thread.targetLanguage
            )
            _isTranslating.value = false
            if (writeRes.isFailure) {
                _chatNotice.value = writeRes.exceptionOrNull()?.localizedMessage ?: "Message send failed."
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startLiveVoiceConversation(userLanguage: String, partnerLanguage: String) {
        if (_isVoiceActive.value || _isVoiceConnecting.value) return
        voiceJob?.cancel()
        voiceJob = viewModelScope.launch {
            _isVoiceConnecting.value = true
            _voiceStatusText.value = "Connecting to Gemini Live ($userLanguage ↔ $partnerLanguage)..."
            try {
                val session = aiService.startGeminiLiveVoiceSession(userLanguage, partnerLanguage)
                liveSession = session
                _isVoiceConnecting.value = false
                _isVoiceActive.value = true
                _voiceStatusText.value = "Live Audio Connected — Speak naturally in $userLanguage"
                _voiceTurns.value = _voiceTurns.value + VoiceTurn(
                    id = "sys_${System.currentTimeMillis()}",
                    speaker = "Gemini Live",
                    text = "Voice interpreter active ($userLanguage ↔ $partnerLanguage). Speak anytime!"
                )
                session.startAudioConversation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live session error", e)
                _isVoiceConnecting.value = false
                _isVoiceActive.value = false
                _voiceStatusText.value = "Live voice error: ${e.localizedMessage ?: "Connection unavailable"}"
            }
        }
    }

    fun sendLiveVoiceTextPrompt(prompt: String) {
        val session = liveSession ?: return
        if (prompt.isBlank()) return
        viewModelScope.launch {
            try {
                _voiceTurns.value = _voiceTurns.value + VoiceTurn(
                    id = "u_${System.currentTimeMillis()}",
                    speaker = "You",
                    text = prompt
                )
                session.send(prompt)
            } catch (e: Exception) {
                Log.e(TAG, "Failed sending prompt to Live session", e)
                _voiceStatusText.value = "Voice prompt error: ${e.localizedMessage}"
            }
        }
    }

    fun stopLiveVoiceConversation() {
        voiceJob?.cancel()
        voiceJob = null
        viewModelScope.launch {
            try {
                liveSession?.stopAudioConversation()
                liveSession?.close()
            } catch (_: Exception) {
            } finally {
                liveSession = null
                _isVoiceActive.value = false
                _isVoiceConnecting.value = false
                _voiceStatusText.value = "Voice session ended"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceJob?.cancel()
        try {
            liveSession?.stopAudioConversation()
        } catch (_: Exception) {
        }
    }
}
