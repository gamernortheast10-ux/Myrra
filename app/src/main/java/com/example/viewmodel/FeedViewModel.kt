package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.VibeAiService
import com.example.data.VibeRepository
import com.example.model.LiveComment
import com.example.model.LiveStreamRoom
import com.example.model.MomentPost
import com.example.model.PkBattle
import com.example.model.ShopProduct
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

private const val TAG = "FeedVM"

class FeedViewModel(
    private val repository: VibeRepository,
    private val aiService: VibeAiService,
    private val currentUserId: String
) : ViewModel() {

    val momentsState: StateFlow<UiState<List<MomentPost>>> = repository.observePublicMoments(currentUserId)
        .map<List<MomentPost>, UiState<List<MomentPost>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing moments", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load moments"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val liveStreamsState: StateFlow<UiState<List<LiveStreamRoom>>> = repository.observeLiveStreams(currentUserId)
        .map<List<LiveStreamRoom>, UiState<List<LiveStreamRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing live streams", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load live streams"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val pkBattlesState: StateFlow<UiState<List<PkBattle>>> = repository.observePkBattles(currentUserId)
        .map<List<PkBattle>, UiState<List<PkBattle>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing PK battles", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load PK wars"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedSeedFilter = MutableStateFlow("All")
    val selectedSeedFilter: StateFlow<String> = _selectedSeedFilter.asStateFlow()

    private val _activeStreamId = MutableStateFlow<String?>(null)
    val activeStreamId: StateFlow<String?> = _activeStreamId.asStateFlow()

    private val _activePkBattleId = MutableStateFlow<String?>(null)
    val activePkBattleId: StateFlow<String?> = _activePkBattleId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val liveCommentsState: StateFlow<List<LiveComment>> = _activeStreamId
        .flatMapLatest { streamId ->
            if (streamId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeLiveComments(currentUserId, streamId)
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

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun selectSeedFilter(tag: String) {
        _selectedSeedFilter.value = tag
    }

    fun openLiveStream(streamId: String) {
        _activeStreamId.value = streamId
    }

    fun closeLiveStream() {
        _activeStreamId.value = null
    }

    fun openPkBattle(battleId: String) {
        _activePkBattleId.value = battleId
    }

    fun closePkBattle() {
        _activePkBattleId.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun createMoment(
        authorName: String,
        authorVerified: Boolean,
        caption: String,
        seedTag: String,
        mediaKey: String = "stage_banner"
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createMoment(authorName, authorVerified, caption, seedTag, mediaKey)
            _isBusy.value = false
            _actionMessage.value = if (res.isSuccess) {
                "Moment published to VibeLink Feed!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not publish moment."
            }
        }
    }

    fun likeMoment(moment: MomentPost) {
        viewModelScope.launch {
            repository.likeMoment(moment.id, moment.likesCount)
        }
    }

    fun startGoLiveRoom(
        hostName: String,
        title: String,
        category: String,
        pinnedProduct: ShopProduct?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.startLiveStream(hostName, title, category, pinnedProduct)
            _isBusy.value = false
            res.onSuccess { streamId ->
                _activeStreamId.value = streamId
                _actionMessage.value = "You are LIVE! Stream is not auto-saved to channel — save locally to edit & upload later."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to go live."
            }
        }
    }

    fun startPkWar(
        hostName: String,
        opponentName: String,
        title: String,
        category: String,
        hostLevel: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.startPkBattle(hostName, opponentName, title, category, hostLevel)
            _isBusy.value = false
            res.onSuccess { battleId ->
                _activePkBattleId.value = battleId
                _actionMessage.value = "PK War Arena is LIVE! Support creators with gifts to boost their bar & your XP."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to start PK battle."
            }
        }
    }

    fun sendTranslatedLiveComment(
        streamId: String,
        authorName: String,
        text: String,
        sourceLang: String,
        targetLang: String
    ) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val translatedResult = aiService.translateMessage(text, sourceLang, targetLang)
            val translatedText = translatedResult.getOrElse {
                _actionMessage.value = "Translation failed: ${it.localizedMessage}"
                return@launch
            }
            val saveRes = repository.sendLiveComment(
                streamId = streamId,
                authorName = authorName,
                originalText = text,
                translatedText = translatedText,
                sourceLang = sourceLang,
                targetLang = targetLang
            )
            if (saveRes.isFailure) {
                _actionMessage.value = saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to post comment."
            }
        }
    }

    fun recordLivePurchase(streamId: String, amount: Double) {
        viewModelScope.launch {
            val res = repository.recordLiveStreamSale(streamId, amount)
            if (res.isSuccess) {
                _actionMessage.value = "Live flash purchase recorded! Analytics updated."
            }
        }
    }
}
