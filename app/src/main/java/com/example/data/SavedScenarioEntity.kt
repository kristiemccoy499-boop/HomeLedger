package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_scenarios")
data class SavedScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val homePrice: Double,
    val loanTypeName: String,
    val cashToClose: Double,
    val monthlyPiti: Double,
    val moneyLeftOverMonthly: Double,
    val backEndDtiPct: Double,
    val interestRatePct: Double,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
