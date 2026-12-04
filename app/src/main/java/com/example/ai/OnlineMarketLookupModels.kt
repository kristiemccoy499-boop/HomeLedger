package com.example.ai

data class MarketRateSnapshot(
    val usdaDirectRatePct: Double,
    val usdaGuaranteedRatePct: Double,
    val fha30RatePct: Double,
    val fhaArmRatePct: Double,
    val conv30RatePct: Double,
    val conv15RatePct: Double,
    val vaRatePct: Double,
    val dpaRatePct: Double
)

data class MarketLookupResult(
    val resolvedLocationLabel: String,
    val resolvedStateCode: String,
    val effectivePropertyTaxRatePct: Double,
    val typicalHomeInsuranceRatePct: Double,
    val homesteadExemptionDollars: Double,
    val homesteadExemptionNote: String,
    val usdaDirectIncomeLimit80Ami: Double,
    val usdaDirectVeryLowLimit50Ami: Double,
    val usdaGuaranteedIncomeLimit115Ami: Double,
    val usdaRuralEligibilityNote: String,
    val fhaCountyLoanLimit: Double,
    val conformingCountyLoanLimit: Double,
    val marketRates: MarketRateSnapshot,
    val dataAsOfNote: String,
    val accuracyCaveat: String
)

sealed interface OnlineLookupUiState {
    data object Idle : OnlineLookupUiState
    data object Loading : OnlineLookupUiState
    data class Success(val result: MarketLookupResult) : OnlineLookupUiState
    data class Error(val message: String) : OnlineLookupUiState
}
