package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object TripStatus {
    const val ACTIVE = "ACTIVE"
    const val ARRIVED = "ARRIVED"
    const val ARRIVED_GEOFENCE = "ARRIVED_GEOFENCE"
    const val OVERDUE_ALERTED = "OVERDUE_ALERTED"
    const val CANCELLED = "CANCELLED"
}

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val travelerName: String,
    val travelerEmail: String,
    val contactName: String,
    val contactEmail: String,
    val contactPhone: String,
    val originName: String,
    val originLat: Double,
    val originLon: Double,
    val destName: String,
    val destLat: Double,
    val destLon: Double,
    val etaMinutes: Int,
    val isDemoMode: Boolean,
    val shareLiveGps: Boolean,
    val startedAtMillis: Long,
    val deadlineMillis: Long,
    val completedAtMillis: Long? = null,
    val status: String = TripStatus.ACTIVE,
    val currentLat: Double,
    val currentLon: Double,
    val currentLocationLabel: String,
    val lastVisibilityMeters: Int? = null,
    val lastTempC: Double? = null,
    val lastHumidity: Int? = null,
    val lastWindKmh: Double? = null,
    val lastWeatherCode: Int? = null,
    val remainingDistanceKm: Double,
    val bufferedPointCount: Int = 0,
    val syncedPointCount: Int = 0,
    val alertEscalatedAtMillis: Long? = null,
    val guardianShareId: String,
)
