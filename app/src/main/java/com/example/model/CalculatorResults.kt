package com.example.model

data class IncomeSummary(
    val primaryActualMonthly: Double = 0.0,
    val coActualMonthly: Double = 0.0,
    val taxableMonthlyWages: Double = 0.0,
    val nonTaxableMonthlySs: Double = 0.0,
    val combinedActualMonthly: Double = 0.0,
    val combinedActualAnnual: Double = 0.0,
    val qualifyingMonthlyUsdaConvVa: Double = 0.0,
    val qualifyingMonthlyFhaDpa: Double = 0.0,
    val dependentDeductionAnnual: Double = 0.0,
    val usdaAdjustedAnnualIncome: Double = 0.0,
    val usdaAdjustedMonthlyIncome: Double = 0.0,
    val monthlyTaxWithheld: Double = 0.0,
    val medicareDeductions: Double = 0.0,
    val netTakeHomeMonthly: Double = 0.0,
    val usdaFrontEndMaxPiti: Double = 0.0,
    val usdaBackEndMaxPiti: Double = 0.0,
    val usdaEffectiveMaxPiti: Double = 0.0
)

data class SaleProceedsSummary(
    val salePrice: Double = 0.0,
    val sellingFees: Double = 0.0,
    val mortgagePayoff: Double = 0.0,
    val backTaxes: Double = 0.0,
    val capitalGains: Double = 0.0,
    val netSaleProceeds: Double = 0.0,
    val effectiveNetProceeds: Double = 0.0
)

data class HomeClosingSummary(
    val homePrice: Double = 0.0,
    val cashDownPayment: Double = 0.0,
    val downPaymentPct: Double = 0.0,
    val baseLoanAmount: Double = 0.0,
    val homesteadExemption: Double = 0.0,
    val taxableHomeValue: Double = 0.0,
    val annualPropertyTax: Double = 0.0,
    val monthlyPropertyTax: Double = 0.0,
    val annualHomeInsurance: Double = 0.0,
    val monthlyHomeInsurance: Double = 0.0,
    val monthlyHoa: Double = 0.0,
    val itemizedClosingUsed: Boolean = false,
    val grossClosingCosts: Double = 0.0,
    val effectiveClosingCostsPct: Double = 0.0,
    val discountPointsCount: Double = 0.0,
    val discountPointsCost: Double = 0.0,
    val discountPointsRateReduction: Double = 0.0,
    val sellerConcessions: Double = 0.0,
    val netClosingCosts: Double = 0.0,
    val totalCashNeeded: Double = 0.0,
    val postClosingCashReserve: Double = 0.0
)

data class ArmStressTest(
    val initialYears1To5Piti: Double = 0.0,
    val initialRate: Double = 0.0,
    val year6CapPiti: Double = 0.0,
    val year6Rate: Double = 0.0,
    val lifetimeCapPiti: Double = 0.0,
    val lifetimeCapRate: Double = 0.0
)

data class VaResidualCheck(
    val region: VaRegion,
    val requiredResidualMonthly: Double,
    val estimatedResidualMonthly: Double,
    val passes: Boolean
)

data class PmiDropOffInfo(
    val initialMonthlyPmi: Double = 0.0,
    val standardDropOffMonth80Ltv: Int = 0,
    val standardDropOffMonth78Ltv: Int = 0,
    val acceleratedDropOffMonth78Ltv: Int = 0,
    val monthsFasterWithExtra: Int = 0,
    val standardTotalPmiPaid: Double = 0.0,
    val acceleratedTotalPmiPaid: Double = 0.0,
    val pmiDollarsSaved: Double = 0.0
)

data class LoanComparisonResult(
    val program: LoanProgramType,
    val termYears: Int,
    val noteRatePct: Double,
    val effectiveNoteRatePct: Double,
    val upfrontFeeAmount: Double,
    /** Annual upfront-fee rate actually used (VA table %, FHA 1.75, USDA Guar. 1.0, else 0). */
    val upfrontFeeRatePctUsed: Double = 0.0,
    val financedLoanAmount: Double,
    val monthlyPrincipalAndInterest: Double,
    val monthlyPropertyTax: Double,
    val monthlyHomeInsurance: Double,
    val monthlyHoa: Double,
    val monthlyMortgageInsurance: Double,
    /** Annual MI/MIP rate actually used (PMI by LTV x FICO, FHA MIP, USDA Guar. 0.35, else 0). */
    val mortgageInsuranceRatePctUsed: Double = 0.0,
    val totalMonthlyPitiMi: Double,
    val unsubsidizedMonthlyPiti: Double,
    val usdaSubsidyApplied: Boolean = false,
    val usdaMonthlySubsidySavings: Double = 0.0,
    val usdaEffectiveInterestRatePct: Double = 0.0,
    val usdaAssetCheckWarning: Boolean = false,
    val usdaAssetLimit: Double = 15000.0,
    val usdaCountyLimitEntered: Double = 0.0,
    val usdaCountyLimitExceeded: Boolean = false,
    val countyLoanLimitEntered: Double = 0.0,
    val countyLoanLimitExceeded: Boolean = false,
    val dpaAssistanceAmount: Double = 0.0,
    val dpaAppliedToDown: Double = 0.0,
    val dpaAppliedToClosing: Double = 0.0,
    val adjustedCashToClose: Double = 0.0,
    val qualifyingMonthlyIncomeUsed: Double = 0.0,
    val grossUpPercentUsed: Int = 0,
    val frontEndDtiPct: Double = 0.0,
    val backEndDtiPct: Double = 0.0,
    val frontEndLimitPct: Double? = null,
    val backEndBenchmarkPct: Double = 41.0,
    val backEndMaxPct: Double = 41.0,
    val eligibilityStatus: EligibilityStatus = EligibilityStatus.PASS,
    val statusHeadline: String = "",
    val statusDetail: String = "",
    val fullTermTotalInterest: Double = 0.0,
    val fullTermTotalPayoff: Double = 0.0,
    val fiveYearTotalOutOfPocket: Double = 0.0,
    val maxAffordableHomePrice: Double = 0.0,
    val maxAffordableMonthlyPiti: Double = 0.0,
    val pointsUpfrontCost: Double = 0.0,
    val pointsMonthlyPiSavings: Double = 0.0,
    val pointsBreakEvenMonths: Double = 0.0,
    val armStressTest: ArmStressTest? = null,
    val vaResidualCheck: VaResidualCheck? = null,
    val pmiDropOff: PmiDropOffInfo? = null
)

data class BudgetCashflowSummary(
    val currentMonthlyRent: Double = 0.0,
    val rentVsBuyDiff: Double = 0.0,
    val monthlyMaintenanceReserve: Double = 0.0,
    val totalLivingExpenses: Double = 0.0,
    val extraPrincipalDeducted: Double = 0.0,
    val totalMonthlyBaselineExpenses: Double = 0.0,
    val moneyLeftOverMonthly: Double = 0.0,
    val savingsRateOfNetPct: Double = 0.0,
    val savingsRateOfGrossPct: Double = 0.0,
    val emergencyFundRunwayMonths: Double = 0.0,
    val effectivePostClosingReserve: Double = 0.0
)

data class AmortizationRow(
    val periodNumber: Int,
    val periodLabel: String,
    val principalAndInterest: Double,
    val extraPrincipal: Double,
    val interestPaid: Double,
    val endingBalance: Double
)

data class AmortizationChartPoint(
    val year: Int,
    val standardBalance: Double,
    val acceleratedBalance: Double,
    val cumulativeInterest: Double
)

data class AmortizationSummary(
    val standardTermMonths: Int = 0,
    val acceleratedTermMonths: Int = 0,
    val monthsSaved: Int = 0,
    val standardTotalInterest: Double = 0.0,
    val acceleratedTotalInterest: Double = 0.0,
    val totalInterestSaved: Double = 0.0,
    val finalTotalPayoff: Double = 0.0,
    val pmiDropOff: PmiDropOffInfo? = null,
    val annualRows: List<AmortizationRow> = emptyList(),
    val monthlyRows: List<AmortizationRow> = emptyList(),
    val chartPoints: List<AmortizationChartPoint> = emptyList()
)

data class ParsedListingText(
    val purchasePrice: Double? = null,
    val monthlyHoa: Double? = null,
    val annualPropertyTaxDollars: Double? = null
)

data class CalculatorSnapshot(
    val inputs: CalculatorInputState = CalculatorInputState(),
    val income: IncomeSummary = IncomeSummary(),
    val saleProceeds: SaleProceedsSummary = SaleProceedsSummary(),
    val homeClosing: HomeClosingSummary = HomeClosingSummary(),
    val loanResults: Map<LoanProgramType, LoanComparisonResult> = emptyMap(),
    val activeLoan: LoanComparisonResult? = null,
    val budget: BudgetCashflowSummary = BudgetCashflowSummary(),
    val amortization: AmortizationSummary = AmortizationSummary()
)
