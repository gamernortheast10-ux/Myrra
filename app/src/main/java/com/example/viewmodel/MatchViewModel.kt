package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.VibeAiService
import com.example.data.VibeRepository
import com.example.model.BuddyBooking
import com.example.model.BuddyListing
import com.example.model.GroundedHangoutResult
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MatchVM"

class MatchViewModel(
    private val repository: VibeRepository,
    private val aiService: VibeAiService,
    private val currentUserId: String
) : ViewModel() {

    val listingsState: StateFlow<UiState<List<BuddyListing>>> = repository.observeBuddyListings(currentUserId)
        .map<List<BuddyListing>, UiState<List<BuddyListing>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing buddy listings", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load listings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val bookingsState: StateFlow<UiState<List<BuddyBooking>>> = repository.observeUserBookings(currentUserId)
        .map<List<BuddyBooking>, UiState<List<BuddyBooking>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bookings", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load bookings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _selectedCategory = MutableStateFlow("ALL")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _hangoutsState = MutableStateFlow<UiState<GroundedHangoutResult>?>(null)
    val hangoutsState: StateFlow<UiState<GroundedHangoutResult>?> = _hangoutsState.asStateFlow()

    private val _bookingMessage = MutableStateFlow<String?>(null)
    val bookingMessage: StateFlow<String?> = _bookingMessage.asStateFlow()

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun clearBookingMessage() {
        _bookingMessage.value = null
    }

    fun bookBuddy(listing: BuddyListing, hours: Int, paymentMethod: String) {
        viewModelScope.launch {
            val res = repository.bookBuddySession(listing, hours, paymentMethod)
            _bookingMessage.value = if (res.isSuccess) {
                "Confirmed ${hours}h session with ${listing.displayName} via $paymentMethod!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Booking failed."
            }
        }
    }

    fun publishBuddyListing(
        displayName: String,
        category: String,
        personaRole: String,
        city: String,
        languages: String,
        hourlyRate: Double,
        bio: String
    ) {
        viewModelScope.launch {
            val res = repository.createBuddyListing(
                displayName = displayName,
                category = category,
                personaRole = personaRole,
                city = city,
                languages = languages,
                hourlyRate = hourlyRate,
                bio = bio
            )
            _bookingMessage.value = if (res.isSuccess) {
                "Your verified 18+ listing is now active on VibeLink Match!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Could not create listing."
            }
        }
    }

    fun searchGroundedHangouts(query: String, cityHint: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _hangoutsState.value = UiState.Loading
            val res = aiService.findGroundedHangouts(query.trim(), cityHint.ifBlank { "Kolkata, India" })
            _hangoutsState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Hangout search failed.") }
            )
        }
    }
}
