package com.example.ui.state

import com.example.data.local.SavedContactEntity
import com.example.data.local.TripEntity
import com.example.data.local.TripPointEntity
import com.example.data.preferences.TravelerProfile

enum class AppTab(val label: String) {
    JOURNEY("Journey"),
    HISTORY("History"),
    CONTACTS("Contacts"),
}

data class TripFormState(
    val travelerName: String = "",
    val travelerEmail: String = "",
    val contactName: String = "",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val originInput: String = "",
    val destinationInput: String = "",
    val etaMinutesInput: String = "45",
    val shareLiveGps: Boolean = true,
    val demoMode: Boolean = false,
    val isStarting: Boolean = false,
    val errorMessage: String? = null,
)

data class MainUiState(
    val currentTab: AppTab = AppTab.JOURNEY,
    val profile: TravelerProfile = TravelerProfile(),
    val form: TripFormState = TripFormState(),
    val activeTrip: TripEntity? = null,
    val activeTripPoints: List<TripPointEntity> = emptyList(),
    val historyTrips: List<TripEntity> = emptyList(),
    val contacts: List<SavedContactEntity> = emptyList(),
    val remainingMillis: Long = 0L,
    val isOnline: Boolean = true,
    val isRefreshingTelemetry: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val statusMessage: String? = null,
)
