package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScenarioDao {
    @Query("SELECT * FROM saved_scenarios ORDER BY createdAtEpochMs ASC")
    fun getAllScenarios(): Flow<List<SavedScenarioEntity>>

    @Query("SELECT COUNT(*) FROM saved_scenarios")
    suspend fun getScenarioCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenario(scenario: SavedScenarioEntity): Long

    @Query("DELETE FROM saved_scenarios WHERE id = :id")
    suspend fun deleteScenarioById(id: Long)

    @Query("DELETE FROM saved_scenarios")
    suspend fun clearAll()
}
