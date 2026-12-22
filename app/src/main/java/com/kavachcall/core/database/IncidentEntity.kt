package com.kavachcall.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Derived incident metadata only — no raw audio, no full transcripts
 * (docs/PRIVACY_SECURITY.md "Local storage").
 */
@Entity(tableName = "incidents")
data class IncidentEntity(
    @PrimaryKey val eventId: String,
    val timestampMs: Long,
    val riskScore: Int,
    val riskTier: String,
    val matchedStages: String,
    val evidenceReasons: String,
    val sourceMode: String,
    val modelStatus: String,
    val guardianNotificationStatus: String,
)

@Dao
interface IncidentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(incident: IncidentEntity)

    @Query("SELECT * FROM incidents ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<IncidentEntity>>

    @Query("SELECT COUNT(*) FROM incidents")
    suspend fun count(): Int

    @Query("DELETE FROM incidents WHERE eventId = :eventId")
    suspend fun delete(eventId: String)

    @Query("DELETE FROM incidents")
    suspend fun deleteAll()
}
