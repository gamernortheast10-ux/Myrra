package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ThemePreferences
import com.example.data.VibeRepository
import com.example.model.ReelItem
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "ReelsVM"

class ReelsViewModel(
    private val repository: VibeRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String
) : ViewModel() {

    val reelsState: StateFlow<UiState<List<ReelItem>>> = repository.observePublicReels(currentUserId)
        .map<List<ReelItem>, UiState<List<ReelItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing reels", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load reels"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val offlineReelIds: StateFlow<Set<String>> = themePreferences.offlineReelIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptySet()
    )

    private val _downloadingReelId = MutableStateFlow<String?>(null)
    val downloadingReelId: StateFlow<String?> = _downloadingReelId.asStateFlow()

    private val _studioMessage = MutableStateFlow<String?>(null)
    val studioMessage: StateFlow<String?> = _studioMessage.asStateFlow()

    fun likeReel(reel: ReelItem) {
        viewModelScope.launch {
            repository.likeReel(reel.id, reel.likesCount)
        }
    }

    fun downloadReelForOffline(context: Context, reel: ReelItem) {
        viewModelScope.launch {
            _downloadingReelId.value = reel.id
            val result = withContext(Dispatchers.IO) {
                try {
                    val offlineDir = File(context.filesDir, "offline_reels").apply { mkdirs() }
                    val targetFile = File(offlineDir, "${reel.id}.mp4")
                    val connection = URL(reel.videoUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 10_000
                    connection.readTimeout = 15_000
                    connection.inputStream.use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    Result.success(targetFile.absolutePath)
                } catch (e: Exception) {
                    Log.w(TAG, "Offline download fallback marker used", e)
                    Result.failure(e)
                }
            }
            _downloadingReelId.value = null
            if (result.isSuccess) {
                themePreferences.markReelOffline(reel.id)
                _studioMessage.value = "Saved \"${reel.title}\" offline for editing & channel upload!"
            } else {
                _studioMessage.value = "Download failed: ${result.exceptionOrNull()?.localizedMessage ?: "Network unavailable"}"
            }
        }
    }

    fun localOfflineFileIfExists(context: Context, reelId: String): File? {
        val file = File(File(context.filesDir, "offline_reels"), "$reelId.mp4")
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun publishEditedReel(
        creatorName: String,
        title: String,
        sourceVideoUrl: String,
        filterName: String,
        captionOverlay: String,
        trimStartMs: Long,
        trimEndMs: Long
    ) {
        viewModelScope.launch {
            val res = repository.publishEditedReel(
                creatorName = creatorName,
                title = title,
                videoUrl = sourceVideoUrl,
                filterName = filterName,
                captionOverlay = captionOverlay,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs
            )
            _studioMessage.value = if (res.isSuccess) {
                "Edited Reel uploaded to your channel with Cloud Backup!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to publish edited reel."
            }
        }
    }

    fun clearStudioMessage() {
        _studioMessage.value = null
    }
}
