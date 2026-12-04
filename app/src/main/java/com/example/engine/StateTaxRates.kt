package com.example.engine

data class StateTaxEntry(
    val code: String,
    val name: String,
    val effectiveRatePct: Double
)

/**
 * Average effective annual property tax rates by US state + DC (in percent).
 */
object StateTaxRates {
    val allStates: List<StateTaxEntry> = listOf(
        StateTaxEntry("AL", "Alabama", 0.38),
        StateTaxEntry("AK", "Alaska", 1.07),
        StateTaxEntry("AZ", "Arizona", 0.52),
        StateTaxEntry("AR", "Arkansas", 0.57),
        StateTaxEntry("CA", "California", 0.71),
        StateTaxEntry("CO", "Colorado", 0.49),
        StateTaxEntry("CT", "Connecticut", 1.96),
        StateTaxEntry("DE", "Delaware", 0.53),
        StateTaxEntry("DC", "District of Columbia", 0.55),
        StateTaxEntry("FL", "Florida", 0.82),
        StateTaxEntry("GA", "Georgia", 0.81),
        StateTaxEntry("HI", "Hawaii", 0.27),
        StateTaxEntry("ID", "Idaho", 0.53),
        StateTaxEntry("IL", "Illinois", 2.08),
        StateTaxEntry("IN", "Indiana", 0.77),
        StateTaxEntry("IA", "Iowa", 1.43),
        StateTaxEntry("KS", "Kansas", 1.34),
        StateTaxEntry("KY", "Kentucky", 0.80),
        StateTaxEntry("LA", "Louisiana", 0.55),
        StateTaxEntry("ME", "Maine", 1.10),
        StateTaxEntry("MD", "Maryland", 1.00),
        StateTaxEntry("MA", "Massachusetts", 1.12),
        StateTaxEntry("MI", "Michigan", 1.32),
        StateTaxEntry("MN", "Minnesota", 1.05),
        StateTaxEntry("MS", "Mississippi", 0.75),
        StateTaxEntry("MO", "Missouri", 0.91),
        StateTaxEntry("MT", "Montana", 0.74),
        StateTaxEntry("NE", "Nebraska", 1.54),
        StateTaxEntry("NV", "Nevada", 0.50),
        StateTaxEntry("NH", "New Hampshire", 1.89),
        StateTaxEntry("NJ", "New Jersey", 2.23),
        StateTaxEntry("NM", "New Mexico", 0.72),
        StateTaxEntry("NY", "New York", 1.64),
        StateTaxEntry("NC", "North Carolina", 0.70),
        StateTaxEntry("ND", "North Dakota", 0.98),
        StateTaxEntry("OH", "Ohio", 1.36),
        StateTaxEntry("OK", "Oklahoma", 0.85),
        StateTaxEntry("OR", "Oregon", 0.83),
        StateTaxEntry("PA", "Pennsylvania", 1.36),
        StateTaxEntry("RI", "Rhode Island", 1.35),
        StateTaxEntry("SC", "South Carolina", 0.51),
        StateTaxEntry("SD", "South Dakota", 1.09),
        StateTaxEntry("TN", "Tennessee", 0.55),
        StateTaxEntry("TX", "Texas", 1.74),
        StateTaxEntry("UT", "Utah", 0.52),
        StateTaxEntry("VT", "Vermont", 1.78),
        StateTaxEntry("VA", "Virginia", 0.74),
        StateTaxEntry("WA", "Washington", 0.84),
        StateTaxEntry("WV", "West Virginia", 0.54),
        StateTaxEntry("WI", "Wisconsin", 1.51),
        StateTaxEntry("WY", "Wyoming", 0.55)
    )

    val rateByState: Map<String, Double> = allStates.associate { it.code to it.effectiveRatePct }

    fun entryForState(code: String): StateTaxEntry? =
        allStates.firstOrNull { it.code.equals(code, ignoreCase = true) }

    fun rateForState(code: String): Double? = rateByState[code.uppercase()]
}
