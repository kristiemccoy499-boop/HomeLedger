package com.example.model

enum class IncomeMode(val label: String, val shortLabel: String) {
    HOURLY("Hourly Pay", "Hourly"),
    MONTHLY("Monthly Pay", "Monthly"),
    SOCIAL_SECURITY("Non-Taxable SS", "Social Sec.")
}

enum class BuyerStatus(val label: String) {
    FIRST_TIME("First-Time / Not Selling"),
    SELLING_CURRENT("Selling Current Home")
}

enum class FicoTier(
    val label: String,
    val convPmi: String,
    val conv30: String,
    val conv15: String,
    val fha30: String,
    val fhaArm: String,
    val usdaGuar: String,
    val vaRate: String,
    val dpaRate: String
) {
    TIER_620("620–659", "1.15", "7.125", "6.45", "6.50", "6.00", "6.50", "6.375", "6.875"),
    TIER_660("660–699", "0.85", "6.875", "6.20", "6.375", "5.875", "6.375", "6.25", "6.625"),
    TIER_700("700–739", "0.65", "6.625", "5.95", "6.25", "5.75", "6.25", "6.125", "6.50"),
    TIER_740("740–779", "0.45", "6.375", "5.75", "6.125", "5.625", "6.125", "6.00", "6.375"),
    TIER_780("780+", "0.35", "6.25", "5.625", "6.00", "5.50", "6.00", "5.875", "6.25")
}

enum class VaRegion(val label: String) {
    SOUTH("South"),
    MIDWEST("Midwest"),
    NORTHEAST("Northeast"),
    WEST("West")
}

enum class LoanProgramType(
    val title: String,
    val shortTitle: String,
    val defaultRate: Double,
    val minDownPct: Double,
    val defaultTermYears: Int
) {
    USDA_502_DIRECT("USDA 502 Direct", "USDA Direct", 5.125, 0.0, 33),
    USDA_GUARANTEED("USDA Guaranteed", "USDA Guar.", 6.25, 0.0, 30),
    FHA_30_FIXED("FHA 30-Yr Fixed", "FHA 30-Yr", 6.25, 3.5, 30),
    FHA_5_1_ARM("FHA 5/1 ARM", "FHA 5/1", 5.75, 3.5, 30),
    CONV_30_FIXED("Conventional 30-Yr", "Conv 30-Yr", 6.625, 3.0, 30),
    CONV_15_FIXED("Conventional 15-Yr", "Conv 15-Yr", 5.95, 3.0, 15),
    VA_VLB("VA / State Veterans", "VA / VLB", 6.125, 0.0, 30),
    DPA_HFA("Down Payment Assist", "DPA / HFA", 6.50, 0.0, 30)
}

enum class DpaType(val label: String) {
    GRANT("Non-Repayable Grant"),
    FORGIVABLE_SECOND("0% Forgivable 2nd Lien")
}

enum class AmortizationViewMode(val label: String) {
    ANNUAL("Annual Summary"),
    MONTHLY("Monthly Schedule")
}

enum class EligibilityStatus(val label: String) {
    PASS("PASS"),
    BORDERLINE("BORDERLINE / ASSET CHECK"),
    OVER_LIMIT("OVER LIMIT / MIN DOWN REQUIRED")
}

/**
 * All user-editable inputs. Dollar inputs initialize to empty/0 so every user starts
 * with a clean slate, while market rates and standard underwriting rules are pre-populated.
 */
data class CalculatorInputState(
    // Section 1: Income, Co-Borrower, Non-Taxable Social Security & Dependents
    val primaryIncomeMode: IncomeMode = IncomeMode.HOURLY,
    val primaryHourlyRate: String = "",
    val primaryHoursPerWeek: String = "40",
    val primaryMonthlyPay: String = "",
    val primarySocialSecurity: String = "",
    val coBorrowerEnabled: Boolean = false,
    val coIncomeMode: IncomeMode = IncomeMode.MONTHLY,
    val coHourlyRate: String = "",
    val coHoursPerWeek: String = "40",
    val coMonthlyPay: String = "",
    val coSocialSecurity: String = "",
    val medicareBenefitDeductions: String = "",
    val householdSize: Int = 1,
    val dependentsUnder18: Int = 0,
    val taxWithholdingPct: String = "18.0",
    val existingMonthlyDebts: String = "",
    val existingCashSavings: String = "",

    // Section 2: Buyer Status (Selling Current Home)
    val buyerStatus: BuyerStatus = BuyerStatus.FIRST_TIME,
    val currentSalePrice: String = "",
    val remainingMortgagePayoff: String = "",
    val backPropertyTaxes: String = "",
    val capitalGainsSetAside: String = "",
    val realtorSellingCostsPct: String = "7.0",

    // Section 3: Target Home, State Tax, Homestead, Itemized Closing, Credits & Points
    val listingPasteText: String = "",
    val targetCityOrCounty: String = "",
    val selectedStateCode: String = "TX",
    val homePurchasePrice: String = "",
    val cashDownPayment: String = "",
    val annualPropertyTaxRatePct: String = "1.74",
    val homesteadExemptionAmount: String = "",
    val annualHomeInsuranceRatePct: String = "0.85",
    val itemizedClosingEnabled: Boolean = false,
    val buyerClosingCostsPct: String = "3.0",
    val closingLenderFees: String = "",
    val closingTitleAppraisalFees: String = "",
    val closingPrepaidInterest: String = "",
    val closingInitialEscrow: String = "",
    val sellerConcessions: String = "",
    val discountPoints: String = "0",
    val monthlyHoaDues: String = "",

    // Section 4: Multi-Loan Comparison Engine settings
    val selectedFicoTier: FicoTier = FicoTier.TIER_700,
    val selectedLoanProgram: LoanProgramType = LoanProgramType.USDA_502_DIRECT,
    val usdaDirectRate: String = "5.125",
    val usdaDirectTermYears: Int = 33,
    val usdaDirectSubsidyEnabled: Boolean = true,
    val usdaDirectElderlyHousehold: Boolean = false,
    val usdaCountyIncomeLimit: String = "",
    val usdaGuaranteedIncomeLimit: String = "",
    val usdaRuralEligibilityNote: String = "",
    val fhaCountyLoanLimit: String = "",
    val conformingCountyLoanLimit: String = "",
    val usdaGuaranteedRate: String = "6.25",
    val fha30Rate: String = "6.25",
    val fhaArmRate: String = "5.75",
    val conv30Rate: String = "6.625",
    val conv15Rate: String = "5.95",
    val convPmiRatePct: String = "0.65",
    val vaRate: String = "6.125",
    val vaFundingFeePct: String = "2.15",
    val vaFundingFeeExempt: Boolean = false,
    val vaRegion: VaRegion = VaRegion.SOUTH,
    val dpaRate: String = "6.50",
    val dpaPercent: Int = 4,
    val dpaType: DpaType = DpaType.GRANT,

    // Section 5: Rent vs Buy, Cost of Living & Maintenance
    val currentMonthlyRent: String = "",
    val maintenanceReservePct: String = "0.0",
    val groceriesHousehold: String = "",
    val utilitiesInternet: String = "",
    val gasAutoInsurance: String = "",
    val healthcarePhoneSubs: String = "",
    val otherUnnamedExpenses: String = "",
    val deductExtraPrincipalFromBudget: Boolean = false,

    // Section 6: Saved Scenarios
    val scenarioLabelInput: String = "",

    // Section 7: Extra Principal & Amortization
    val extraMonthlyPrincipal: String = "",
    val amortizationViewMode: AmortizationViewMode = AmortizationViewMode.ANNUAL
)
