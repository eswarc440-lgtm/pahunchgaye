package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PahunchDatabase
import com.example.data.local.SavedContactEntity
import com.example.data.local.TripEntity
import com.example.data.local.TripPointEntity
import com.example.data.local.TripStatus
import com.example.data.preferences.TravelerPrefsRepository
import com.example.data.repository.JourneyRepository
import com.example.domain.CorridorPreset
import com.example.domain.GEOFENCE_RADIUS_METERS
import com.example.domain.GeoUtils
import com.example.domain.KnownCorridors
import com.example.domain.LatLon
import com.example.location.LiveLocationTracker
import com.example.location.SafetyNotificationHelper
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PahunchViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = PahunchDatabase.getInstance(appContext)
    private val repository = JourneyRepository(appContext, db.pahunchDao())
    private val prefsRepo = TravelerPrefsRepository(appContext)
    private val locationTracker = LiveLocationTracker(appContext)

    private val _uiState = MutableStateFlow(
        MainUiState(
            hasLocationPermission = locationTracker.hasLocationPermission(),
            isOnline = repository.isOnline(),
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var gpsJob: Job? = null
    private var pointsJob: Job? = null
    private var observedTripId: Long? = null
    private var lastWeatherRefreshMillis: Long = 0L
    private var lastReverseGeocodeMillis: Long = 0L

    init {
        SafetyNotificationHelper.ensureChannels(appContext)

        viewModelScope.launch {
            val savedProfile = prefsRepo.profileFlow.first()
            _uiState.update { state ->
                state.copy(
                    profile = savedProfile,
                    form = state.form.copy(
                        travelerName = savedProfile.name,
                        travelerEmail = savedProfile.email,
                    ),
                )
            }
            prefsRepo.profileFlow.collectLatest { profile ->
                _uiState.update { it.copy(profile = profile) }
            }
        }

        viewModelScope.launch {
            repository.allTrips.collectLatest { trips ->
                _uiState.update { it.copy(historyTrips = trips) }
            }
        }

        viewModelScope.launch {
            repository.contacts.collectLatest { contacts ->
                _uiState.update { state ->
                    val primary = contacts.firstOrNull { it.isPrimary } ?: contacts.firstOrNull()
                    val updatedForm = if (state.form.contactEmail.isBlank() && primary != null) {
                        state.form.copy(
                            contactName = primary.name,
                            contactEmail = primary.email,
                            contactPhone = primary.phone,
                        )
                    } else {
                        state.form
                    }
                    state.copy(contacts = contacts, form = updatedForm)
                }
            }
        }

        viewModelScope.launch {
            repository.activeTrip.collectLatest { trip ->
                _uiState.update { it.copy(activeTrip = trip) }
                if (trip == null) {
                    stopActiveMonitors()
                    observedTripId = null
                    _uiState.update { it.copy(activeTripPoints = emptyList(), remainingMillis = 0L) }
                } else if (observedTripId != trip.id) {
                    observedTripId = trip.id
                    startActiveMonitors(trip)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
        val active = _uiState.value.activeTrip
        if (granted && active != null && active.shareLiveGps && !active.isDemoMode) {
            restartGpsUpdates(active)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearFormError() {
        _uiState.update { it.copy(form = it.form.copy(errorMessage = null)) }
    }

    fun updateForm(transform: (TripFormState) -> TripFormState) {
        _uiState.update { it.copy(form = transform(it.form).copy(errorMessage = null)) }
    }

    fun applyCorridorPreset(preset: CorridorPreset) {
        _uiState.update { state ->
            state.copy(
                currentTab = AppTab.JOURNEY,
                form = state.form.copy(
                    originInput = preset.origin.name,
                    destinationInput = preset.destination.name,
                    etaMinutesInput = preset.suggestedEtaMinutes.toString(),
                    errorMessage = null,
                ),
                statusMessage = "Corridor loaded: ${preset.label}",
            )
        }
    }

    fun applyContactToForm(contact: SavedContactEntity) {
        _uiState.update { state ->
            state.copy(
                currentTab = AppTab.JOURNEY,
                form = state.form.copy(
                    contactName = contact.name,
                    contactEmail = contact.email,
                    contactPhone = contact.phone,
                    errorMessage = null,
                ),
                statusMessage = "Guardian set to ${contact.name}",
            )
        }
    }

    fun startTrip() {
        val form = _uiState.value.form
        val travelerName = form.travelerName.trim()
        val travelerEmail = form.travelerEmail.trim()
        val contactEmail = form.contactEmail.trim()
        val contactName = form.contactName.trim().ifBlank { "Trusted Contact" }
        val contactPhone = form.contactPhone.trim()
        val destInput = form.destinationInput.trim()

        when {
            travelerName.isEmpty() -> {
                setFormError("Please enter your name.")
                return
            }
            contactEmail.isEmpty() || !contactEmail.contains("@") -> {
                setFormError("Please enter a valid trusted contact email.")
                return
            }
            destInput.isEmpty() -> {
                setFormError("Please enter a destination village or town.")
                return
            }
        }

        val etaMinutes = form.etaMinutesInput.trim().toIntOrNull()?.takeIf { it > 0 }
        if (etaMinutes == null && form.destinationInput.isBlank()) {
            setFormError("Enter a valid travel time in minutes.")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(form = it.form.copy(isStarting = true, errorMessage = null)) }

            val online = repository.isOnline()
            _uiState.update { it.copy(isOnline = online) }

            // Resolve origin: typed input OR auto-GPS OR fallback Eluru
            val originPair = if (form.originInput.isNotBlank()) {
                val resolved = repository.resolvePlace(form.originInput)
                if (resolved == null) {
                    setFormError("Could not locate '${form.originInput}'. Try a nearby town name.")
                    return@launch
                }
                resolved.displayName to LatLon(resolved.lat, resolved.lon)
            } else {
                val gps = locationTracker.getLastKnownLocation()
                if (gps != null) {
                    val label = if (online) repository.reverseGeocode(gps.lat, gps.lon)
                    else repository.nearestPreset(gps)
                    label to gps
                } else {
                    // Graceful fallback when GPS fix is unavailable (e.g., indoors/emulator)
                    KnownCorridors.ELURU.displayName to LatLon(
                        KnownCorridors.ELURU.lat,
                        KnownCorridors.ELURU.lon,
                    )
                }
            }

            val destResolved = repository.resolvePlace(destInput)
            if (destResolved == null) {
                setFormError("Could not locate '$destInput'. Try adding district/state name.")
                return@launch
            }

            val originCoords = originPair.second
            val destCoords = LatLon(destResolved.lat, destResolved.lon)
            val distKm = GeoUtils.distanceKm(originCoords.lat, originCoords.lon, destCoords.lat, destCoords.lon)
            val resolvedEta = etaMinutes ?: GeoUtils.estimateMinutesFromDistanceKm(distKm)

            // Save identity defaults for zero-friction future trips
            prefsRepo.saveIdentity(travelerName, travelerEmail)

            val now = System.currentTimeMillis()
            val durationMillis = GeoUtils.computeDurationMillis(resolvedEta, form.demoMode)
            val weather = repository.fetchWeather(originCoords.lat, originCoords.lon)

            val newTrip = TripEntity(
                travelerName = travelerName,
                travelerEmail = travelerEmail,
                contactName = contactName,
                contactEmail = contactEmail,
                contactPhone = contactPhone,
                originName = originPair.first,
                originLat = originCoords.lat,
                originLon = originCoords.lon,
                destName = destResolved.displayName,
                destLat = destCoords.lat,
                destLon = destCoords.lon,
                etaMinutes = resolvedEta,
                isDemoMode = form.demoMode,
                shareLiveGps = form.shareLiveGps,
                startedAtMillis = now,
                deadlineMillis = now + durationMillis,
                status = TripStatus.ACTIVE,
                currentLat = originCoords.lat,
                currentLon = originCoords.lon,
                currentLocationLabel = originPair.first,
                lastVisibilityMeters = weather?.visibilityMeters,
                lastTempC = weather?.temperatureC,
                lastHumidity = weather?.humidity,
                lastWindKmh = weather?.windKmh,
                lastWeatherCode = weather?.weatherCode,
                remainingDistanceKm = distKm,
                guardianShareId = UUID.randomUUID().toString().take(8),
            )

            val tripId = repository.insertTrip(newTrip)
            val (unsynced, synced) = repository.bufferPoint(
                tripId = tripId,
                lat = originCoords.lat,
                lon = originCoords.lon,
                visibilityMeters = weather?.visibilityMeters,
            )
            repository.updateTrip(
                newTrip.copy(
                    id = tripId,
                    bufferedPointCount = unsynced,
                    syncedPointCount = synced,
                )
            )

            lastWeatherRefreshMillis = now
            lastReverseGeocodeMillis = now

            _uiState.update { state ->
                state.copy(
                    currentTab = AppTab.JOURNEY,
                    form = state.form.copy(isStarting = false, errorMessage = null),
                    statusMessage = if (form.demoMode) {
                        "Demo tracking started (1 min = 1 sec, min 60s)"
                    } else {
                        "Monitored journey started"
                    },
                )
            }
        }
    }

    private fun setFormError(message: String) {
        _uiState.update {
            it.copy(form = it.form.copy(isStarting = false, errorMessage = message))
        }
    }

    fun confirmSafeArrival(byGeofence: Boolean = false) {
        val trip = _uiState.value.activeTrip ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val (unsynced, synced) = repository.flushBufferedPoints(trip.id)
            val updated = trip.copy(
                status = if (byGeofence) TripStatus.ARRIVED_GEOFENCE else TripStatus.ARRIVED,
                completedAtMillis = now,
                bufferedPointCount = unsynced,
                syncedPointCount = synced,
                remainingDistanceKm = if (byGeofence) 0.0 else trip.remainingDistanceKm,
            )
            repository.updateTrip(updated)
            SafetyNotificationHelper.showSafeArrival(appContext, trip.destName, byGeofence)
            _uiState.update {
                it.copy(
                    statusMessage = if (byGeofence) {
                        "Entered 500 m geofence — auto-arrived safely!"
                    } else {
                        "Pahunch gaye! Safe arrival recorded & alerts cancelled."
                    }
                )
            }
        }
    }

    fun cancelActiveTrip() {
        val trip = _uiState.value.activeTrip ?: return
        viewModelScope.launch {
            repository.updateTrip(
                trip.copy(
                    status = TripStatus.CANCELLED,
                    completedAtMillis = System.currentTimeMillis(),
                )
            )
            SafetyNotificationHelper.cancelEscalation(appContext)
            _uiState.update { it.copy(statusMessage = "Trip cancelled. Ready for a new journey.") }
        }
    }

    fun deleteHistoryTrip(tripId: Long) {
        viewModelScope.launch {
            repository.deleteTrip(tripId)
            _uiState.update { it.copy(statusMessage = "Journey removed from history.") }
        }
    }

    fun manualSyncGpsAndWeather() {
        val trip = _uiState.value.activeTrip ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingTelemetry = true, isOnline = repository.isOnline()) }
            val gps = if (!trip.isDemoMode) locationTracker.getLastKnownLocation() else null
            val targetLat = gps?.lat ?: trip.currentLat
            val targetLon = gps?.lon ?: trip.currentLon
            refreshTelemetryForLocation(trip, targetLat, targetLon, forceNetwork = true)
            _uiState.update {
                it.copy(
                    isRefreshingTelemetry = false,
                    statusMessage = if (repository.isOnline()) {
                        "GPS, visibility & offline buffer synced."
                    } else {
                        "Offline — GPS saved locally in buffer."
                    },
                )
            }
        }
    }

    fun simulateOverdueEscalation() {
        val trip = _uiState.value.activeTrip ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = trip.copy(
                deadlineMillis = now - 1_000L,
                status = TripStatus.OVERDUE_ALERTED,
                alertEscalatedAtMillis = now,
            )
            repository.updateTrip(updated)
            SafetyNotificationHelper.showOverdueEscalation(
                context = appContext,
                travelerName = trip.travelerName,
                destination = trip.destName,
                contactEmail = trip.contactEmail,
                vibrate = _uiState.value.profile.soundAlertEnabled,
            )
            _uiState.update {
                it.copy(statusMessage = "Escalation alert triggered for ${trip.contactEmail}.")
            }
        }
    }

    fun saveContact(name: String, email: String, phone: String, relation: String, isPrimary: Boolean) {
        if (name.isBlank() || !email.contains("@")) return
        viewModelScope.launch {
            repository.saveContact(
                SavedContactEntity(
                    name = name.trim(),
                    email = email.trim(),
                    phone = phone.trim(),
                    relation = relation.trim().ifBlank { "Family" },
                    isPrimary = isPrimary,
                )
            )
            _uiState.update { it.copy(statusMessage = "Saved guardian ${name.trim()}") }
        }
    }

    fun setPrimaryContact(contact: SavedContactEntity) {
        viewModelScope.launch {
            repository.setPrimaryContact(contact)
            _uiState.update { it.copy(statusMessage = "${contact.name} set as primary guardian.") }
        }
    }

    fun deleteContact(contactId: Long) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
            _uiState.update { it.copy(statusMessage = "Guardian deleted.") }
        }
    }

    fun setAutoGeofence(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoGeofence(enabled) }
    }

    fun setSoundAlert(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundAlert(enabled) }
    }

    fun saveTravelerIdentity(name: String, email: String) {
        viewModelScope.launch {
            prefsRepo.saveIdentity(name, email)
            _uiState.update { state ->
                state.copy(
                    form = state.form.copy(travelerName = name.trim(), travelerEmail = email.trim()),
                    statusMessage = "Default traveler profile saved.",
                )
            }
        }
    }

    fun buildGuardianShareText(trip: TripEntity): String {
        val mapUrl = GeoUtils.buildGuardianMapUrl(trip.currentLat, trip.currentLon)
        val visText = GeoUtils.formatVisibility(trip.lastVisibilityMeters)
        val etaText = GeoUtils.formatClock(trip.deadlineMillis)
        val statusLabel = when (trip.status) {
            TripStatus.OVERDUE_ALERTED -> "ALERT: Check-in overdue!"
            TripStatus.ARRIVED, TripStatus.ARRIVED_GEOFENCE -> "Arrived safely"
            else -> "Live journey in progress"
        }
        return buildString {
            appendLine("Pahunch Gaye? — $statusLabel")
            appendLine("Traveler: ${trip.travelerName}")
            appendLine("Route: ${trip.originName} -> ${trip.destName}")
            appendLine("Current Location: ${trip.currentLocationLabel}")
            appendLine(String.format(java.util.Locale.US, "Remaining: %.2f km", trip.remainingDistanceKm))
            appendLine("Weather Visibility: $visText")
            appendLine("Expected Check-in: $etaText")
            append("Live Map Pin: $mapUrl")
        }
    }

    private fun startActiveMonitors(initialTrip: TripEntity) {
        stopActiveMonitors()

        pointsJob = viewModelScope.launch {
            repository.observePointsForTrip(initialTrip.id).collectLatest { points ->
                _uiState.update { it.copy(activeTripPoints = points) }
            }
        }

        if (initialTrip.shareLiveGps && !initialTrip.isDemoMode && locationTracker.hasLocationPermission()) {
            restartGpsUpdates(initialTrip)
        }

        timerJob = viewModelScope.launch {
            while (true) {
                val trip = _uiState.value.activeTrip ?: break
                val now = System.currentTimeMillis()
                val remaining = trip.deadlineMillis - now
                val online = repository.isOnline()
                _uiState.update { it.copy(remainingMillis = remaining, isOnline = online) }

                // Demo Mode smoothly advances position along origin -> destination
                if (trip.isDemoMode && trip.status == TripStatus.ACTIVE) {
                    val totalDuration = (trip.deadlineMillis - trip.startedAtMillis).coerceAtLeast(1_000L)
                    // Reach ~92% of distance by ETA so user can either wait for escalation or test arrival
                    val elapsed = (now - trip.startedAtMillis).coerceAtLeast(0L)
                    val fraction = (elapsed.toDouble() / totalDuration.toDouble()).coerceIn(0.0, 0.94)
                    val simPoint = GeoUtils.interpolate(
                        LatLon(trip.originLat, trip.originLon),
                        LatLon(trip.destLat, trip.destLon),
                        fraction,
                    )
                    // Update every ~5 seconds during demo
                    if (elapsed % 5_000L < 1_050L && fraction > 0.01) {
                        refreshTelemetryForLocation(trip, simPoint.lat, simPoint.lon, forceNetwork = false)
                    }
                }

                // Trigger escalation if deadline expired without confirmation
                if (remaining <= 0L && trip.status == TripStatus.ACTIVE) {
                    val escalated = trip.copy(
                        status = TripStatus.OVERDUE_ALERTED,
                        alertEscalatedAtMillis = now,
                    )
                    repository.updateTrip(escalated)
                    SafetyNotificationHelper.showOverdueEscalation(
                        context = appContext,
                        travelerName = trip.travelerName,
                        destination = trip.destName,
                        contactEmail = trip.contactEmail,
                        vibrate = _uiState.value.profile.soundAlertEnabled,
                    )
                }

                // Periodic weather visibility refresh every 90s for live trips
                if (!trip.isDemoMode && online && now - lastWeatherRefreshMillis > 90_000L) {
                    refreshTelemetryForLocation(trip, trip.currentLat, trip.currentLon, forceNetwork = true)
                }

                delay(1_000L)
            }
        }
    }

    private fun restartGpsUpdates(trip: TripEntity) {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            locationTracker.locationUpdates(intervalMs = 6_000L).collectLatest { coords ->
                val latest = _uiState.value.activeTrip ?: return@collectLatest
                refreshTelemetryForLocation(latest, coords.lat, coords.lon, forceNetwork = false)
            }
        }
    }

    private suspend fun refreshTelemetryForLocation(
        trip: TripEntity,
        lat: Double,
        lon: Double,
        forceNetwork: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val distMeters = GeoUtils.distanceMeters(lat, lon, trip.destLat, trip.destLon)
        val distKm = distMeters / 1000.0

        val shouldRefreshWeather = forceNetwork || now - lastWeatherRefreshMillis > 45_000L
        val weather = if (shouldRefreshWeather) {
            lastWeatherRefreshMillis = now
            repository.fetchWeather(lat, lon)
        } else null

        val shouldReverseGeocode = forceNetwork || now - lastReverseGeocodeMillis > 25_000L
        val label = if (shouldReverseGeocode && repository.isOnline()) {
            lastReverseGeocodeMillis = now
            repository.reverseGeocode(lat, lon)
        } else {
            trip.currentLocationLabel
        }

        val vis = weather?.visibilityMeters ?: trip.lastVisibilityMeters
        val (unsynced, synced) = repository.bufferPoint(
            tripId = trip.id,
            lat = lat,
            lon = lon,
            visibilityMeters = vis,
        )

        val updated = trip.copy(
            currentLat = lat,
            currentLon = lon,
            currentLocationLabel = label,
            lastVisibilityMeters = vis,
            lastTempC = weather?.temperatureC ?: trip.lastTempC,
            lastHumidity = weather?.humidity ?: trip.lastHumidity,
            lastWindKmh = weather?.windKmh ?: trip.lastWindKmh,
            lastWeatherCode = weather?.weatherCode ?: trip.lastWeatherCode,
            remainingDistanceKm = distKm,
            bufferedPointCount = unsynced,
            syncedPointCount = synced,
        )
        repository.updateTrip(updated)

        // Geofenced Auto-Arrival (500 m radius from destination — PDF roadmap!)
        if (_uiState.value.profile.autoGeofenceEnabled &&
            !trip.isDemoMode &&
            distMeters <= GEOFENCE_RADIUS_METERS &&
            (trip.status == TripStatus.ACTIVE || trip.status == TripStatus.OVERDUE_ALERTED)
        ) {
            confirmSafeArrival(byGeofence = true)
        }
    }

    private fun stopActiveMonitors() {
        timerJob?.cancel()
        gpsJob?.cancel()
        pointsJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        stopActiveMonitors()
    }
}
