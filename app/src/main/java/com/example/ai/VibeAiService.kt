package com.example.ai

import android.annotation.SuppressLint
import android.util.Log
import com.example.model.GroundedHangoutResult
import com.example.model.GroundedPlace
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "VibeAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class VibeAiService {

    private fun createTranslationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are VibeLink's instant real-time chat translator. " +
                        "Translate the user's message accurately and naturally into the requested target language. " +
                        "Output ONLY the translated text with no quotes, no preamble, and no explanation."
                )
            }
        )

    private val primaryTranslator by lazy {
        createTranslationModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTranslator by lazy {
        createTranslationModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryMapsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleMaps())
        )
    }

    private val fallbackMapsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            tools = listOf(Tool.googleMaps())
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun translateMessage(
        text: String,
        sourceLanguage: String,
        targetLanguage: String
    ): Result<String> {
        if (text.isBlank()) return Result.success("")
        if (sourceLanguage.equals(targetLanguage, ignoreCase = true)) {
            return Result.success(text)
        }
        return try {
            val prompt = "Translate from $sourceLanguage to $targetLanguage:\n$text"
            val translated = runWithFallback(primaryTranslator, fallbackTranslator) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString().trim()
            }
            if (translated.isNotBlank()) {
                Result.success(translated)
            } else {
                Result.failure(IllegalStateException("Translator returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            Result.failure(Exception("Translation timed out. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun findGroundedHangouts(
        query: String,
        cityHint: String
    ): Result<GroundedHangoutResult> {
        return try {
            val fullPrompt = "Find real, currently open social hangout spots, cafes, or gaming lounges for: \"$query\" near $cityHint. " +
                "Give concise recommendations with atmosphere highlights and why it fits a VibeLink meetup."
            val result = runWithFallback(primaryMapsModel, fallbackMapsModel) { model ->
                val response = model.generateContent(fullPrompt)
                val summary = response.text.orEmpty().trim()
                val chunks = response.candidates.firstOrNull()
                    ?.groundingMetadata
                    ?.groundingChunks
                    .orEmpty()
                val places = chunks.mapNotNull { chunk ->
                    val maps = chunk.maps
                    if (maps != null) {
                        GroundedPlace(
                            title = maps.title ?: "Verified Map Place",
                            uri = maps.uri,
                            placeId = maps.placeId
                        )
                    } else {
                        val web = chunk.web
                        if (web != null) {
                            GroundedPlace(
                                title = web.title ?: "Place Source",
                                uri = web.uri,
                                placeId = null
                            )
                        } else null
                    }
                }.distinctBy { it.title }
                GroundedHangoutResult(
                    summaryText = summary.ifBlank { "No place summary returned." },
                    places = places
                )
            }
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Maps grounding timed out", e)
            Result.failure(Exception("Nearby hangout search timed out.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Maps grounding failed", e)
            Result.failure(e)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    @SuppressLint("MissingPermission")
    suspend fun startGeminiLiveVoiceSession(
        userLanguage: String,
        partnerLanguage: String
    ) = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
        modelName = "gemini-4-live",
        generationConfig = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice("CHARON"))
        },
        systemInstruction = content {
            text(
                "You are VibeLink's real-time bilingual voice interpreter and social companion. " +
                    "The user speaks $userLanguage and wants natural conversation or instant spoken translation into $partnerLanguage. " +
                    "Keep replies warm, concise, and conversational."
            )
        }
    ).connect()
}
