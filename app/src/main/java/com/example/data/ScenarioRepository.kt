package com.example.data

import kotlinx.coroutines.flow.Flow

class ScenarioRepository(private val scenarioDao: ScenarioDao) {

    val scenarios: Flow<List<SavedScenarioEntity>> = scenarioDao.getAllScenarios()

    suspend fun pinScenario(scenario: SavedScenarioEntity): Boolean {
        if (scenarioDao.getScenarioCount() >= MAX_PINNED_SCENARIOS) {
            return false
        }
        scenarioDao.insertScenario(scenario)
        return true
    }

    suspend fun deleteScenario(id: Long) {
        scenarioDao.deleteScenarioById(id)
    }

    suspend fun clearAll() {
        scenarioDao.clearAll()
    }

    companion object {
        const val MAX_PINNED_SCENARIOS = 3
    }
}
