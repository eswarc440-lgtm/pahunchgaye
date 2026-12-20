package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.PahunchDao
import com.example.data.local.SavedContactEntity
import com.example.data.local.TripEntity
import com.example.data.local.TripPointEntity
import com.example.data.remote.NetworkClient
import com.example.domain.GeoUtils
import com.example.domain.KnownCorridors
import com.example.domain.LatLon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ResolvedPlace(
    val displayName: String,
    val lat: Double,
    val lon: Double,
    val fromCacheFallback: Boolean = false,
)

data class WeatherSnapshot(
    val visibilityMeters: Int?,
    val temperatureC: Double?,
    val humidity: Int?,
    val windKmh: Double?,
    val weatherCode: Int?,
)

class JourneyRepository(
    private val context: Context,
    private val dao: PahunchDao,
) {
    private val openMeteo = NetworkClient.openMeteoApi
    private val nominatim = NetworkClient.nominatimApi

    val activeTrip: Flow<TripEntity?> = dao.observeActiveTrip()
    val allTrips: Flow<List<TripEntity>> = dao.observeAllTrips()
    val contacts: Flow<List<SavedContactEntity>> = dao.observeContacts()

    fun observePointsForTrip(tripId: Long): Flow<List<TripPointEntity>> =
        dao.observePointsForTrip(tripId)

    suspend fun insertTrip(trip: TripEntity): Long = dao.insertTrip(trip)
    suspend fun updateTrip(trip: TripEntity) = dao.updateTrip(trip)
    suspend fun deleteTrip(tripId: Long) = dao.deleteTripById(tripId)

    suspend fun saveContact(contact: SavedContactEntity) {
        if (contact.isPrimary) {
            dao.clearPrimaryContacts()
        }
        dao.insertContact(contact)
    }

    suspend fun setPrimaryContact(contact: SavedContactEntity) {
        dao.clearPrimaryContacts()
        dao.updateContact(contact.copy(isPrimary = true))
    }

    suspend fun deleteContact(contactId: Long) = dao.deleteContactById(contactId)

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun bufferPoint(
        tripId: Long,
        lat: Double,
        lon: Double,
        visibilityMeters: Int?,
        markSyncedIfOnline: Boolean = true,
    ): Pair<Int, Int> {
        val onlineNow = markSyncedIfOnline && isOnline()
        dao.insertPoint(
            TripPointEntity(
                tripId = tripId,
                latitude = lat,
                longitude = lon,
                timestampMillis = System.currentTimeMillis(),
                visibilityMeters = visibilityMeters,
                isSynced = onlineNow,
            )
        )
        if (onlineNow) {
            dao.markAllPointsSynced(tripId)
        }
        val unsynced = dao.countUnsyncedPoints(tripId)
        val synced = dao.countSyncedPoints(tripId)
        return unsynced to synced
    }

    suspend fun flushBufferedPoints(tripId: Long): Pair<Int, Int> {
        if (isOnline()) {
            dao.markAllPointsSynced(tripId)
        }
        val unsynced = dao.countUnsyncedPoints(tripId)
        val synced = dao.countSyncedPoints(tripId)
        return unsynced to synced
    }

    suspend fun resolvePlace(query: String): ResolvedPlace? = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext null

        // Instant match for known regional presets when exact name matches
        KnownCorridors.findByName(trimmed)?.let { preset ->
            if (!isOnline() || preset.name.equals(trimmed, ignoreCase = true)) {
                return@withContext ResolvedPlace(
                    displayName = preset.displayName,
                    lat = preset.lat,
                    lon = preset.lon,
                    fromCacheFallback = !isOnline(),
                )
            }
        }

        // Try live OSM Nominatim search
        try {
            val results = nominatim.searchPlace(query = trimmed)
            val first = results.firstOrNull()
            if (first != null) {
                val lat = first.lat.toDoubleOrNull()
                val lon = first.lon.toDoubleOrNull()
                if (lat != null && lon != null) {
                    val label = first.name?.takeIf { it.isNotBlank() }
                        ?.let { name ->
                            val parts = first.displayName.split(",").map { it.trim() }
                            if (parts.size >= 2) "$name, ${parts[1]}" else name
                        }
                        ?: first.displayName.split(",").take(2).joinToString(", ")
                    return@withContext ResolvedPlace(
                        displayName = label,
                        lat = lat,
                        lon = lon,
                        fromCacheFallback = false,
                    )
                }
            }
        } catch (_: Exception) {
            // Fall through to regional preset cache if available
        }

        KnownCorridors.findByName(trimmed)?.let { preset ->
            return@withContext ResolvedPlace(
                displayName = preset.displayName,
                lat = preset.lat,
                lon = preset.lon,
                fromCacheFallback = true,
            )
        }
        null
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val result = nominatim.reverseGeocode(latitude = lat, longitude = lon)
            val short = result.address?.shortLabel()
            if (!short.isNullOrBlank()) return@withContext short
            val display = result.displayName?.split(",")?.take(2)?.joinToString(", ")?.trim()
            if (!display.isNullOrBlank()) return@withContext display
        } catch (_: Exception) {
            // Graceful coordinate fallback below
        }
        GeoUtils.formatCoords(lat, lon)
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        try {
            val resp = openMeteo.getCurrentWeather(latitude = lat, longitude = lon)
            val current = resp.current ?: return@withContext null
            WeatherSnapshot(
                visibilityMeters = current.visibilityMeters?.toInt(),
                temperatureC = current.temperatureC,
                humidity = current.relativeHumidity,
                windKmh = current.windSpeedKmh,
                weatherCode = current.weatherCode,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun nearestPreset(latLon: LatLon): String {
        val closest = KnownCorridors.allPlaces.minByOrNull {
            GeoUtils.distanceMeters(latLon.lat, latLon.lon, it.lat, it.lon)
        } ?: return GeoUtils.formatCoords(latLon.lat, latLon.lon)
        val distKm = GeoUtils.distanceKm(latLon.lat, latLon.lon, closest.lat, closest.lon)
        return if (distKm < 2.5) closest.displayName else GeoUtils.formatCoords(latLon.lat, latLon.lon)
    }
}
