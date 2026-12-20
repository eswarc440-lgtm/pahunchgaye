package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PahunchDao {

    @Query(
        "SELECT * FROM trips WHERE status = 'ACTIVE' OR status = 'OVERDUE_ALERTED' " +
            "ORDER BY startedAtMillis DESC LIMIT 1"
    )
    fun observeActiveTrip(): Flow<TripEntity?>

    @Query("SELECT * FROM trips ORDER BY startedAtMillis DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE id = :tripId LIMIT 1")
    suspend fun getTripById(tripId: Long): TripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: Long)

    @Query("SELECT * FROM trip_points WHERE tripId = :tripId ORDER BY timestampMillis ASC")
    fun observePointsForTrip(tripId: Long): Flow<List<TripPointEntity>>

    @Query("SELECT COUNT(*) FROM trip_points WHERE tripId = :tripId AND isSynced = 0")
    suspend fun countUnsyncedPoints(tripId: Long): Int

    @Query("SELECT COUNT(*) FROM trip_points WHERE tripId = :tripId AND isSynced = 1")
    suspend fun countSyncedPoints(tripId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoint(point: TripPointEntity): Long

    @Query("UPDATE trip_points SET isSynced = 1 WHERE tripId = :tripId AND isSynced = 0")
    suspend fun markAllPointsSynced(tripId: Long): Int

    @Query("SELECT * FROM saved_contacts ORDER BY isPrimary DESC, name ASC")
    fun observeContacts(): Flow<List<SavedContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: SavedContactEntity): Long

    @Update
    suspend fun updateContact(contact: SavedContactEntity)

    @Query("UPDATE saved_contacts SET isPrimary = 0")
    suspend fun clearPrimaryContacts()

    @Query("DELETE FROM saved_contacts WHERE id = :contactId")
    suspend fun deleteContactById(contactId: Long)
}
