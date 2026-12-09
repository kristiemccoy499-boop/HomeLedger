package com.example.engine

import com.example.model.AmortizationChartPoint
import com.example.model.AmortizationRow
import com.example.model.AmortizationSummary
import com.example.model.ArmStressTest
import com.example.model.BudgetCashflowSummary
import com.example.model.BuyerStatus
import com.example.model.CalculatorInputState
import com.example.model.CalculatorSnapshot
import com.example.model.EligibilityStatus
import com.example.model.HomeClosingSummary
import com.example.model.IncomeMode
import com.example.model.IncomeSummary
import com.example.model.LoanComparisonResult
import com.example.model.LoanProgramType
import com.example.model.PmiDropOffInfo
import com.example.model.SaleProceedsSummary
import com.example.model.VaRegion
import com.example.model.VaResidualCheck
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow

/**
 * Pure deterministic calculation engine for Household Income, Home Sale Proceeds,
 * Target Home Escrow/Closing (with Homestead Exemption & Itemized Closing Costs),
 * 8-Program Multi-Loan Underwriting (USDA AMI, VA Residual Income, ARM Stress Test,
 * PMI Drop-Off Tracking), Cashflow/Runway, and Extra-Principal Amortization.
 */
object MortgageEngine {

    fun calculateAll(inputs: CalculatorInputState): CalculatorSnapshot {
        val income = calculateIncome(inputs)
        val sale = calculateSaleProceeds(inputs)
        val homeClosing = calculateHomeClosing(inputs, sale)

        val loanResults = LoanProgramType.entries.associateWith { program ->
            calculateLoanProgram(
                program = program,
                inputs = inputs,
                income = income,
                homeClosing = homeClosing,
                computeMaxAffordable = true
            )
        }

        val activeLoan = loanResults[inputs.selectedLoanProgram]
            ?: loanResults.values.first()

        val budget = calculateBudget(inputs, income, homeClosing, activeLoan)
        val amortization = calculateAmortization(inputs, homeClosing, activeLoan)

        return CalculatorSnapshot(
            inputs = inputs,
            income = income,
            saleProceeds = sale,
            homeClosing = homeClosing,
            loanResults = loanResults,
            activeLoan = activeLoan,
            budget = budget,
            amortization = amortization
        )
    }

    fun calculateIncome(inputs: CalculatorInputState): IncomeSummary {
        val primaryHourly = Formatters.parseDouble(inputs.primaryHourlyRate)
        val primaryHours = Formatters.parseDouble(inputs.primaryHoursPerWeek)
        val primaryMonthlyInput = Formatters.parseDouble(inputs.primaryMonthlyPay)
        val primarySsInput = Formatters.parseDouble(inputs.primarySocialSecurity)

        val primaryActualMonthly = when (inputs.primaryIncomeMode) {
            IncomeMode.HOURLY -> (primaryHourly * primaryHours * 52.0) / 12.0
            IncomeMode.MONTHLY -> primaryMonthlyInput
            IncomeMode.SOCIAL_SECURITY -> primarySsInput
        }
        val primaryIsSs = inputs.primaryIncomeMode == IncomeMode.SOCIAL_SECURITY

        val coActualMonthly = if (inputs.coBorrowerEnabled) {
            when (inputs.coIncomeMode) {
                IncomeMode.HOURLY -> {
                    val h = Formatters.parseDouble(inputs.coHourlyRate)
                    val hrs = Formatters.parseDouble(inputs.coHoursPerWeek)
                    (h * hrs * 52.0) / 12.0
                }
                IncomeMode.MONTHLY -> Formatters.parseDouble(inputs.coMonthlyPay)
                IncomeMode.SOCIAL_SECURITY -> Formatters.parseDouble(inputs.coSocialSecurity)
            }
        } else {
            0.0
        }
        val coIsSs = inputs.coBorrowerEnabled && inputs.coIncomeMode == IncomeMode.SOCIAL_SECURITY

        val taxableWages = (if (!primaryIsSs) primaryActualMonthly else 0.0) +
            (if (inputs.coBorrowerEnabled && !coIsSs) coActualMonthly else 0.0)
        val nonTaxableSs = (if (primaryIsSs) primaryActualMonthly else 0.0) +
            (if (coIsSs) coActualMonthly else 0.0)

        val combinedActualMonthly = taxableWages + nonTaxableSs
        val combinedActualAnnual = combinedActualMonthly * 12.0

        // Lender Gross-Up Rules (for DTI qualification ONLY)
        // +25% for USDA, Conventional, VA; +15% for FHA, DPA
        val qualifyingUsdaConvVa = taxableWages + (nonTaxableSs * 1.25)
        val qualifyingFhaDpa = taxableWages + (nonTaxableSs * 1.15)

        // USDA Adjusted Household Income: actual (non-grossed-up) minus $480/yr ($40/mo)
        // per dependent < 18, and minus a flat $400/yr for an elderly (62+) household.
        val dependentDeductionAnnual = inputs.dependentsUnder18.coerceAtLeast(0) * 480.0
        val elderlyDeductionAnnual = if (inputs.usdaDirectElderlyHousehold) 400.0 else 0.0
        val usdaAdjustedAnnual = (combinedActualAnnual - dependentDeductionAnnual - elderlyDeductionAnnual).coerceAtLeast(0.0)
        val usdaAdjustedMonthly = usdaAdjustedAnnual / 12.0

        // Tax withholding applies ONLY to taxable wages (0% on Social Security)
        val taxPct = Formatters.parseDouble(inputs.taxWithholdingPct).coerceIn(0.0, 60.0)
        val monthlyTaxWithheld = taxableWages * (taxPct / 100.0)
        val medicareDeductions = Formatters.parseDouble(inputs.medicareBenefitDeductions)
        val netTakeHome = (combinedActualMonthly - monthlyTaxWithheld - medicareDeductions).coerceAtLeast(0.0)

        val existingDebts = Formatters.parseDouble(inputs.existingMonthlyDebts)
        val usdaFrontMax = qualifyingUsdaConvVa * 0.29
        val usdaBackMax = (qualifyingUsdaConvVa * 0.41 - existingDebts).coerceAtLeast(0.0)
        val usdaEffectiveMaxPiti = minOf(usdaFrontMax, usdaBackMax)

        return IncomeSummary(
            primaryActualMonthly = primaryActualMonthly,
            coActualMonthly = coActualMonthly,
            taxableMonthlyWages = taxableWages,
            nonTaxableMonthlySs = nonTaxableSs,
            combinedActualMonthly = combinedActualMonthly,
            combinedActualAnnual = combinedActualAnnual,
            qualifyingMonthlyUsdaConvVa = qualifyingUsdaConvVa,
            qualifyingMonthlyFhaDpa = qualifyingFhaDpa,
            dependentDeductionAnnual = dependentDeductionAnnual,
            usdaAdjustedAnnualIncome = usdaAdjustedAnnual,
            usdaAdjustedMonthlyIncome = usdaAdjustedMonthly,
            monthlyTaxWithheld = monthlyTaxWithheld,
            medicareDeductions = medicareDeductions,
            netTakeHomeMonthly = netTakeHome,
            usdaFrontEndMaxPiti = usdaFrontMax,
            usdaBackEndMaxPiti = usdaBackMax,
            usdaEffectiveMaxPiti = usdaEffectiveMaxPiti
        )
    }

    fun calculateSaleProceeds(inputs: CalculatorInputState): SaleProceedsSummary {
        val salePrice = Formatters.parseDouble(inputs.currentSalePrice)
        val sellingPct = Formatters.parseDouble(inputs.realtorSellingCostsPct).coerceIn(0.0, 25.0)
        val sellingFees = salePrice * (sellingPct / 100.0)
        val payoff = Formatters.parseDouble(inputs.remainingMortgagePayoff)
        val backTaxes = Formatters.parseDouble(inputs.backPropertyTaxes)
        val capGains = Formatters.parseDouble(inputs.capitalGainsSetAside)
        val netProceeds = salePrice - sellingFees - payoff - backTaxes - capGains

        val effective = if (inputs.buyerStatus == BuyerStatus.SELLING_CURRENT) netProceeds else 0.0

        return SaleProceedsSummary(
            salePrice = salePrice,
            sellingFees = sellingFees,
            mortgagePayoff = payoff,
            backTaxes = backTaxes,
            capitalGains = capGains,
            netSaleProceeds = netProceeds,
            effectiveNetProceeds = effective
        )
    }

    fun calculateHomeClosing(
        inputs: CalculatorInputState,
        sale: SaleProceedsSummary,
        overrideHomePrice: Double? = null
    ): HomeClosingSummary {
        val homePrice = overrideHomePrice ?: Formatters.parseDouble(inputs.homePurchasePrice)
        val rawDown = Formatters.parseDouble(inputs.cashDownPayment)
        val cashDown = if (homePrice > 0.0) rawDown.coerceAtMost(homePrice) else rawDown
        val downPct = if (homePrice > 0.0) (cashDown / homePrice) * 100.0 else 0.0
        val baseLoan = (homePrice - cashDown).coerceAtLeast(0.0)

        // Homestead exemption reduces taxable assessed value before applying annual tax rate
        val homesteadExemption = Formatters.parseDouble(inputs.homesteadExemptionAmount)
        val taxableHomeValue = (homePrice - homesteadExemption).coerceAtLeast(0.0)

        val taxRate = Formatters.parseDouble(inputs.annualPropertyTaxRatePct).coerceIn(0.0, 15.0)
        val insRate = Formatters.parseDouble(inputs.annualHomeInsuranceRatePct).coerceIn(0.0, 15.0)
        val annualTax = taxableHomeValue * (taxRate / 100.0)
        val monthlyTax = annualTax / 12.0
        val annualIns = homePrice * (insRate / 100.0)
        val monthlyIns = annualIns / 12.0
        val monthlyHoa = Formatters.parseDouble(inputs.monthlyHoaDues)

        val grossClosing = if (inputs.itemizedClosingEnabled && overrideHomePrice == null) {
            Formatters.parseDouble(inputs.closingLenderFees) +
                Formatters.parseDouble(inputs.closingTitleAppraisalFees) +
                Formatters.parseDouble(inputs.closingPrepaidInterest) +
                Formatters.parseDouble(inputs.closingInitialEscrow)
        } else {
            val closingPct = Formatters.parseDouble(inputs.buyerClosingCostsPct).coerceIn(0.0, 15.0)
            homePrice * (closingPct / 100.0)
        }
        val effectiveClosingPct = if (homePrice > 0.0) (grossClosing / homePrice) * 100.0 else 0.0

        val pointsCount = Formatters.parseDouble(inputs.discountPoints).coerceIn(0.0, 3.0)
        val pointsCost = baseLoan * (pointsCount / 100.0)
        val pointsRateReduction = pointsCount * 0.25
        val concessions = Formatters.parseDouble(inputs.sellerConcessions)

        val netClosing = (grossClosing + pointsCost - concessions).coerceAtLeast(0.0)
        val totalCashNeeded = cashDown + netClosing
        val existingSavings = Formatters.parseDouble(inputs.existingCashSavings)
        val postClosingReserve = existingSavings + sale.effectiveNetProceeds - totalCashNeeded

        return HomeClosingSummary(
            homePrice = homePrice,
            cashDownPayment = cashDown,
            downPaymentPct = downPct,
            baseLoanAmount = baseLoan,
            homesteadExemption = homesteadExemption,
            taxableHomeValue = taxableHomeValue,
            annualPropertyTax = annualTax,
            monthlyPropertyTax = monthlyTax,
            annualHomeInsurance = annualIns,
            monthlyHomeInsurance = monthlyIns,
            monthlyHoa = monthlyHoa,
            itemizedClosingUsed = inputs.itemizedClosingEnabled && overrideHomePrice == null,
            grossClosingCosts = grossClosing,
            effectiveClosingCostsPct = effectiveClosingPct,
            discountPointsCount = pointsCount,
            discountPointsCost = pointsCost,
            discountPointsRateReduction = pointsRateReduction,
            sellerConcessions = concessions,
            netClosingCosts = netClosing,
            totalCashNeeded = totalCashNeeded,
            postClosingCashReserve = postClosingReserve
        )
    }

    fun calculateLoanProgram(
        program: LoanProgramType,
        inputs: CalculatorInputState,
        income: IncomeSummary,
        homeClosing: HomeClosingSummary,
        computeMaxAffordable: Boolean = true
    ): LoanComparisonResult {
        val homePrice = homeClosing.homePrice
        val baseLoan = homeClosing.baseLoanAmount
        val downPct = homeClosing.downPaymentPct
        val existingDebts = Formatters.parseDouble(inputs.existingMonthlyDebts)

        val rawNoteRate = when (program) {
            LoanProgramType.USDA_502_DIRECT -> Formatters.parseDouble(inputs.usdaDirectRate)
            LoanProgramType.USDA_GUARANTEED -> Formatters.parseDouble(inputs.usdaGuaranteedRate)
            LoanProgramType.FHA_30_FIXED -> Formatters.parseDouble(inputs.fha30Rate)
            LoanProgramType.FHA_5_1_ARM -> Formatters.parseDouble(inputs.fhaArmRate)
            LoanProgramType.CONV_30_FIXED -> Formatters.parseDouble(inputs.conv30Rate)
            LoanProgramType.CONV_15_FIXED -> Formatters.parseDouble(inputs.conv15Rate)
            LoanProgramType.VA_VLB -> Formatters.parseDouble(inputs.vaRate)
            LoanProgramType.DPA_HFA -> Formatters.parseDouble(inputs.dpaRate)
        }
        val effectiveRate = (rawNoteRate - homeClosing.discountPointsRateReduction).coerceAtLeast(0.125)

        val termYears = when (program) {
            LoanProgramType.USDA_502_DIRECT -> if (inputs.usdaDirectTermYears == 38) 38 else 33
            LoanProgramType.CONV_15_FIXED -> 15
            else -> 30
        }
        val termMonths = termYears * 12

        val usesFhaDpaGrossUp = program == LoanProgramType.FHA_30_FIXED ||
            program == LoanProgramType.FHA_5_1_ARM ||
            program == LoanProgramType.DPA_HFA
        val qualifyingIncome = if (usesFhaDpaGrossUp) {
            income.qualifyingMonthlyFhaDpa
        } else {
            income.qualifyingMonthlyUsdaConvVa
        }
        val grossUpPctUsed = if (income.nonTaxableMonthlySs > 0.0) {
            if (usesFhaDpaGrossUp) 15 else 25
        } else {
            0
        }

        // Lender-style effective score (lower of the two borrowers) drives
        // PMI pricing and the score-based eligibility rules below.
        val effectiveScore = effectiveCreditScore(inputs)
        var mortgageInsuranceRatePctUsed = 0.0
        var upfrontFeeRatePctUsed = 0.0

        var upfrontFee = 0.0
        var financedLoan = baseLoan
        var monthlyMi = 0.0
        var dpaAmount = 0.0
        var dpaToDown = 0.0
        var dpaToClosing = 0.0
        var adjustedCashToClose = homeClosing.totalCashNeeded
        var effectiveDownPct = downPct

        when (program) {
            LoanProgramType.USDA_502_DIRECT -> {
                upfrontFee = 0.0
                financedLoan = baseLoan
                monthlyMi = 0.0
            }
            LoanProgramType.USDA_GUARANTEED -> {
                upfrontFee = baseLoan * 0.01
                upfrontFeeRatePctUsed = 1.0
                financedLoan = baseLoan + upfrontFee
                mortgageInsuranceRatePctUsed = 0.35
                monthlyMi = (financedLoan * 0.0035) / 12.0
            }
            LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> {
                upfrontFee = baseLoan * 0.0175
                upfrontFeeRatePctUsed = 1.75
                financedLoan = baseLoan + upfrontFee
                val annualMipRate = if (downPct >= 5.0) 0.0050 else 0.0055
                mortgageInsuranceRatePctUsed = annualMipRate * 100.0
                monthlyMi = (baseLoan * annualMipRate) / 12.0
            }
            LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> {
                upfrontFee = 0.0
                financedLoan = baseLoan
                // PMI is auto-priced by LTV x effective FICO, not a flat rate.
                // (The legacy convPmiRatePct input is no longer used.)
                val pmiRatePct = pmiAnnualRatePctFor(effectiveScore, 100.0 - downPct) ?: 0.0
                mortgageInsuranceRatePctUsed = if (downPct >= 20.0) 0.0 else pmiRatePct
                monthlyMi = if (downPct >= 20.0) 0.0 else (baseLoan * (pmiRatePct / 100.0)) / 12.0
            }
            LoanProgramType.VA_VLB -> {
                // Funding fee from the VA table (down payment + first vs
                // subsequent use). The legacy vaFundingFeePct input is no
                // longer used.
                val feePct = if (inputs.vaFundingFeeExempt) 0.0
                else vaFundingFeePctFor(downPct, inputs.vaSubsequentUse)
                upfrontFeeRatePctUsed = feePct
                upfrontFee = baseLoan * (feePct / 100.0)
                financedLoan = baseLoan + upfrontFee
                monthlyMi = 0.0
            }
            LoanProgramType.DPA_HFA -> {
                val dpaPct = inputs.dpaPercent.coerceIn(2, 5) / 100.0
                dpaAmount = homePrice * dpaPct
                val neededForMinDown = (homePrice * 0.035 - homeClosing.cashDownPayment).coerceAtLeast(0.0)
                dpaToDown = minOf(dpaAmount, neededForMinDown)
                dpaToClosing = (dpaAmount - dpaToDown).coerceAtLeast(0.0)
                val combinedDown = homeClosing.cashDownPayment + dpaToDown
                effectiveDownPct = creditedDownPct(program, inputs, homeClosing)
                financedLoan = (homePrice - combinedDown).coerceAtLeast(0.0)
                adjustedCashToClose = homeClosing.cashDownPayment + (homeClosing.netClosingCosts - dpaToClosing).coerceAtLeast(0.0)
                // MI on the financed loan, priced by LTV x effective FICO.
                val pmiRatePct = pmiAnnualRatePctFor(effectiveScore, 100.0 - effectiveDownPct) ?: 0.0
                mortgageInsuranceRatePctUsed = if (effectiveDownPct >= 20.0) 0.0 else pmiRatePct
                monthlyMi = if (effectiveDownPct >= 20.0) 0.0 else (financedLoan * (pmiRatePct / 100.0)) / 12.0
            }
        }

        val unsubsidizedPi = calculateMonthlyPI(financedLoan, effectiveRate, termMonths)
        val unsubsidizedPitiNoHoa = unsubsidizedPi + homeClosing.monthlyPropertyTax + homeClosing.monthlyHomeInsurance
        val unsubsidizedTotalPitiMi = unsubsidizedPitiNoHoa + homeClosing.monthlyHoa + monthlyMi

        // USDA 502 Direct 1% Interest Payment Assistance Subsidy
        var activePi = unsubsidizedPi
        var activeTotalPitiMi = unsubsidizedTotalPitiMi
        var usdaSubsidySavings = 0.0
        var usdaEffectiveRate = effectiveRate
        val usdaSubsidyActive = program == LoanProgramType.USDA_502_DIRECT && inputs.usdaDirectSubsidyEnabled && financedLoan > 0.0

        if (usdaSubsidyActive) {
            val floor24Pct = income.usdaAdjustedMonthlyIncome * 0.24
            val piAt1Pct = calculateMonthlyPI(financedLoan, 1.0, termMonths)
            val pitiAt1Pct = piAt1Pct + homeClosing.monthlyPropertyTax + homeClosing.monthlyHomeInsurance
            val subsidizedCorePiti = maxOf(floor24Pct, pitiAt1Pct).coerceAtMost(unsubsidizedPitiNoHoa)
            usdaSubsidySavings = (unsubsidizedPitiNoHoa - subsidizedCorePiti).coerceAtLeast(0.0)
            activePi = (subsidizedCorePiti - homeClosing.monthlyPropertyTax - homeClosing.monthlyHomeInsurance).coerceAtLeast(0.0)
            activeTotalPitiMi = subsidizedCorePiti + homeClosing.monthlyHoa
            usdaEffectiveRate = solveEffectiveAnnualRate(financedLoan, activePi, termMonths, effectiveRate)
        }

        // Points Break-Even calculation
        val piWithoutPoints = calculateMonthlyPI(financedLoan, rawNoteRate, termMonths)
        val pointsMonthlySavings = if (homeClosing.discountPointsCount > 0.0) {
            (piWithoutPoints - unsubsidizedPi).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val pointsBreakEvenMonths = if (pointsMonthlySavings > 0.01 && homeClosing.discountPointsCost > 0.0) {
            homeClosing.discountPointsCost / pointsMonthlySavings
        } else {
            0.0
        }

        // FHA 5/1 ARM Rate Reset Stress Test
        val armStressTest = if (program == LoanProgramType.FHA_5_1_ARM) {
            val balAtMonth60 = remainingBalanceAfterMonths(financedLoan, effectiveRate, termMonths, 60)
            val remainingMonths = (termMonths - 60).coerceAtLeast(1)
            val yr6Rate = effectiveRate + 1.0
            val lifeRate = effectiveRate + 5.0
            val yr6Pi = calculateMonthlyPI(balAtMonth60, yr6Rate, remainingMonths)
            val lifePi = calculateMonthlyPI(balAtMonth60, lifeRate, remainingMonths)
            val fixedEscrowAndMi = homeClosing.monthlyPropertyTax + homeClosing.monthlyHomeInsurance +
                homeClosing.monthlyHoa + monthlyMi
            ArmStressTest(
                initialYears1To5Piti = activeTotalPitiMi,
                initialRate = effectiveRate,
                year6CapPiti = yr6Pi + fixedEscrowAndMi,
                year6Rate = yr6Rate,
                lifetimeCapPiti = lifePi + fixedEscrowAndMi,
                lifetimeCapRate = lifeRate
            )
        } else {
            null
        }

        // Optional Conventional PMI Auto Drop-Off (78% / 80% LTV)
        val extraPrincipal = Formatters.parseDouble(inputs.extraMonthlyPrincipal)
        val pmiDropOff = if ((program == LoanProgramType.CONV_30_FIXED || program == LoanProgramType.CONV_15_FIXED) &&
            monthlyMi > 0.0 && homePrice > 0.0 && financedLoan > 0.0
        ) {
            calculatePmiDropOff(
                homePrice = homePrice,
                initialLoan = financedLoan,
                annualRatePct = effectiveRate,
                termMonths = termMonths,
                monthlyPmi = monthlyMi,
                extraMonthlyPrincipal = extraPrincipal
            )
        } else {
            null
        }

        // Optional VA Regional Residual Income Check
        val vaResidualCheck = if (program == LoanProgramType.VA_VLB && homePrice > 0.0 && qualifyingIncome > 0.0) {
            val requiredResidual = vaRequiredResidualIncome(
                region = inputs.vaRegion,
                householdSize = inputs.householdSize,
                loanAmount = financedLoan
            )
            val userUtilities = Formatters.parseDouble(inputs.utilitiesInternet)
            val maintPct = Formatters.parseDouble(inputs.maintenanceReservePct)
            val estMaintUtil = maxOf(userUtilities + (homePrice * (maintPct / 100.0) / 12.0), 220.0)
            val estResidual = income.netTakeHomeMonthly - activeTotalPitiMi - existingDebts - estMaintUtil
            VaResidualCheck(
                region = inputs.vaRegion,
                requiredResidualMonthly = requiredResidual,
                estimatedResidualMonthly = estResidual,
                passes = estResidual >= requiredResidual
            )
        } else {
            null
        }

        // Optional USDA County AMI Limit Check (distinct Direct 80% AMI vs Guaranteed 115% AMI)
        val countyLimit = when (program) {
            LoanProgramType.USDA_502_DIRECT -> Formatters.parseDouble(inputs.usdaCountyIncomeLimit)
            LoanProgramType.USDA_GUARANTEED -> {
                val guar = Formatters.parseDouble(inputs.usdaGuaranteedIncomeLimit)
                if (guar > 0.0) guar else Formatters.parseDouble(inputs.usdaCountyIncomeLimit)
            }
            else -> 0.0
        }
        val countyLimitExceeded = (program == LoanProgramType.USDA_502_DIRECT || program == LoanProgramType.USDA_GUARANTEED) &&
            countyLimit > 0.0 && income.usdaAdjustedAnnualIncome > countyLimit

        // Optional County Loan Limit Check (FHA 1-unit cap vs FHFA Conforming cap on base loan)
        val countyLoanLimit = when (program) {
            LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> Formatters.parseDouble(inputs.fhaCountyLoanLimit)
            LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> Formatters.parseDouble(inputs.conformingCountyLoanLimit)
            else -> 0.0
        }
        val countyLoanLimitExceeded = countyLoanLimit > 0.0 && baseLoan > countyLoanLimit + 0.01

        // DTI & Eligibility Checks
        val frontEndDti = if (qualifyingIncome > 0.0) (activeTotalPitiMi / qualifyingIncome) * 100.0 else 0.0
        val backEndDti = if (qualifyingIncome > 0.0) ((activeTotalPitiMi + existingDebts) / qualifyingIncome) * 100.0 else 0.0

        val usdaAssetLimit = if (inputs.usdaDirectElderlyHousehold) 20_000.0 else 15_000.0
        val usdaAssetCheckWarning = program == LoanProgramType.USDA_502_DIRECT &&
            homeClosing.postClosingCashReserve > usdaAssetLimit

        val (frontLimit, backBenchmark, backMax) = when (program) {
            LoanProgramType.USDA_502_DIRECT, LoanProgramType.USDA_GUARANTEED -> Triple(29.0, 41.0, 41.0)
            LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> Triple(null, 43.0, 55.0)
            LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> Triple(null, 45.0, 50.0)
            LoanProgramType.VA_VLB -> Triple(null, 41.0, 50.0)
            LoanProgramType.DPA_HFA -> Triple(null, 45.0, 45.0)
        }

        // Minimum down is score-dependent (FHA: 3.5% at 580+, 10% at 500–579,
        // ineligible below 500) — the flat program minimum no longer applies.
        val requiredMinDown = requiredMinDownPct(program, effectiveScore)
        val minDownShortfall = homePrice > 0.0 &&
            (requiredMinDown == null || effectiveDownPct + 0.001 < requiredMinDown)

        val (status, headline, detailRaw) = evaluateEligibility(
            program = program,
            homePrice = homePrice,
            baseLoan = baseLoan,
            qualifyingIncome = qualifyingIncome,
            frontDti = frontEndDti,
            backDti = backEndDti,
            frontLimit = frontLimit,
            backBenchmark = backBenchmark,
            backMax = backMax,
            minDownShortfall = minDownShortfall,
            requiredMinDown = requiredMinDown ?: 0.0,
            effectiveDownPct = effectiveDownPct,
            effectiveScore = effectiveScore,
            sellerConcessions = homeClosing.sellerConcessions,
            usdaAssetWarning = usdaAssetCheckWarning,
            usdaAssetLimit = usdaAssetLimit,
            countyLimitExceeded = countyLimitExceeded,
            countyLimit = countyLimit,
            usdaAdjustedAnnual = income.usdaAdjustedAnnualIncome,
            countyLoanLimitExceeded = countyLoanLimitExceeded,
            countyLoanLimit = countyLoanLimit,
            vaResidualCheck = vaResidualCheck
        )

        // FHA: with 10%+ down, annual MIP ends after 11 years (132 months).
        // Monthly PITI is unchanged — MIP is inside the first 5 years anyway.
        val isFha = program == LoanProgramType.FHA_30_FIXED || program == LoanProgramType.FHA_5_1_ARM
        val detail = if (isFha && downPct >= 10.0 && status != EligibilityStatus.OVER_LIMIT) {
            "$detailRaw FHA annual MIP ends after 11 years (132 months) with 10%+ down."
        } else {
            detailRaw
        }

        val fullTermTotalPayoff = activePi * termMonths
        val fullTermTotalInterest = (fullTermTotalPayoff - financedLoan).coerceAtLeast(0.0)

        // 5-Year Out-of-Pocket estimate (Cash to close + 60 months payments, honoring PMI drop if < 60 mo)
        val pmiMonthsIn5Yr = if (pmiDropOff != null && pmiDropOff.standardDropOffMonth78Ltv in 1..60) {
            pmiDropOff.standardDropOffMonth78Ltv
        } else {
            60
        }
        val fiveYearPitiWithoutMi = (activeTotalPitiMi - monthlyMi) * 60.0
        val fiveYearMi = monthlyMi * pmiMonthsIn5Yr
        val fiveYearOutOfPocket = adjustedCashToClose + fiveYearPitiWithoutMi + fiveYearMi

        val (maxAffordable, maxAffordablePiti) = if (computeMaxAffordable) {
            solveMaxAffordable(program, inputs, income)
        } else {
            0.0 to 0.0
        }

        return LoanComparisonResult(
            program = program,
            termYears = termYears,
            noteRatePct = rawNoteRate,
            effectiveNoteRatePct = effectiveRate,
            upfrontFeeAmount = upfrontFee,
            upfrontFeeRatePctUsed = upfrontFeeRatePctUsed,
            financedLoanAmount = financedLoan,
            monthlyPrincipalAndInterest = activePi,
            monthlyPropertyTax = homeClosing.monthlyPropertyTax,
            monthlyHomeInsurance = homeClosing.monthlyHomeInsurance,
            monthlyHoa = homeClosing.monthlyHoa,
            monthlyMortgageInsurance = monthlyMi,
            mortgageInsuranceRatePctUsed = mortgageInsuranceRatePctUsed,
            totalMonthlyPitiMi = activeTotalPitiMi,
            unsubsidizedMonthlyPiti = unsubsidizedTotalPitiMi,
            usdaSubsidyApplied = usdaSubsidyActive,
            usdaMonthlySubsidySavings = usdaSubsidySavings,
            usdaEffectiveInterestRatePct = usdaEffectiveRate,
            usdaAssetCheckWarning = usdaAssetCheckWarning,
            usdaAssetLimit = usdaAssetLimit,
            usdaCountyLimitEntered = countyLimit,
            usdaCountyLimitExceeded = countyLimitExceeded,
            countyLoanLimitEntered = countyLoanLimit,
            countyLoanLimitExceeded = countyLoanLimitExceeded,
            dpaAssistanceAmount = dpaAmount,
            dpaAppliedToDown = dpaToDown,
            dpaAppliedToClosing = dpaToClosing,
            adjustedCashToClose = adjustedCashToClose,
            qualifyingMonthlyIncomeUsed = qualifyingIncome,
            grossUpPercentUsed = grossUpPctUsed,
            frontEndDtiPct = frontEndDti,
            backEndDtiPct = backEndDti,
            frontEndLimitPct = frontLimit,
            backEndBenchmarkPct = backBenchmark,
            backEndMaxPct = backMax,
            eligibilityStatus = status,
            statusHeadline = headline,
            statusDetail = detail,
            fullTermTotalInterest = fullTermTotalInterest,
            fullTermTotalPayoff = fullTermTotalPayoff,
            fiveYearTotalOutOfPocket = fiveYearOutOfPocket,
            maxAffordableHomePrice = maxAffordable,
            maxAffordableMonthlyPiti = maxAffordablePiti,
            pointsUpfrontCost = homeClosing.discountPointsCost,
            pointsMonthlyPiSavings = pointsMonthlySavings,
            pointsBreakEvenMonths = pointsBreakEvenMonths,
            armStressTest = armStressTest,
            vaResidualCheck = vaResidualCheck,
            pmiDropOff = pmiDropOff
        )
    }

    /**
     * Lender-style effective credit score: the lower of the two borrowers'
     * scores when both are entered (and a co-borrower is selected), else the
     * one entered, else the selected tier's representative score. Lenders
     * price and underwrite on the lower score for a joint application.
     */
    fun effectiveCreditScore(inputs: CalculatorInputState): Int {
        val scores = listOfNotNull(
            inputs.creditScore.toIntOrNull(),
            if (inputs.coBorrowerEnabled) inputs.coCreditScore.toIntOrNull() else null
        )
        return scores.minOrNull() ?: inputs.selectedFicoTier.representativeScore
    }

    /**
     * Minimum down payment (%) a lender requires for this program at this
     * effective score. Returns null when the score makes the program
     * ineligible outright (FHA below 500).
     */
    fun requiredMinDownPct(program: LoanProgramType, effectiveScore: Int): Double? = when (program) {
        LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> when {
            effectiveScore >= 580 -> 3.5
            effectiveScore >= 500 -> 10.0
            else -> null
        }
        LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> 3.0
        LoanProgramType.DPA_HFA -> 3.0
        else -> 0.0
    }

    /**
     * VA funding-fee % from the VA table: by down payment and first vs
     * subsequent use of the VA benefit (exemption is handled by the caller).
     */
    fun vaFundingFeePctFor(downPct: Double, subsequentUse: Boolean): Double = when {
        downPct < 5.0 -> if (subsequentUse) 3.3 else 2.15
        downPct < 10.0 -> 1.5
        else -> 1.25
    }

    /**
     * Seller-concession cap (% of home price) a lender allows for this program.
     * Exceeding it is a warning (BORDERLINE), not a change to the closing math.
     */
    fun sellerConcessionCapPct(program: LoanProgramType, downPct: Double): Double = when (program) {
        LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> 6.0
        LoanProgramType.USDA_502_DIRECT, LoanProgramType.USDA_GUARANTEED -> 6.0
        LoanProgramType.VA_VLB -> 4.0
        LoanProgramType.DPA_HFA -> 6.0
        LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> when {
            downPct < 10.0 -> 3.0
            downPct < 25.0 -> 6.0
            else -> 9.0
        }
    }

    /**
     * Down-payment % a lender would credit at this price, including DPA
     * assistance applied to the down payment. For non-DPA programs this is
     * just the cash down-payment %.
     */
    fun creditedDownPct(program: LoanProgramType, inputs: CalculatorInputState, closing: HomeClosingSummary): Double {
        if (program != LoanProgramType.DPA_HFA || closing.homePrice <= 0.0) return closing.downPaymentPct
        val dpaPct = inputs.dpaPercent.coerceIn(2, 5) / 100.0
        val dpaAmount = closing.homePrice * dpaPct
        val neededForMinDown = (closing.homePrice * 0.035 - closing.cashDownPayment).coerceAtLeast(0.0)
        val toDown = minOf(dpaAmount, neededForMinDown)
        return ((closing.cashDownPayment + toDown) / closing.homePrice) * 100.0
    }

    /**
     * Private mortgage insurance annual rate (%) by LTV band and effective
     * FICO score. Mid-points of published MGIC / Radian / Essent
     * borrower-paid MI rate cards — an estimate: actual MI quotes vary by
     * insurer, loan term and loan amount. Returns null when there is no MI
     * (LTV at/below 80%) or no MI card (score below 620).
     * Columns are the LTV bands 95.01–97, 90.01–95, 85.01–90, 80.01–85.
     */
    fun pmiAnnualRatePctFor(effectiveScore: Int, ltvPct: Double): Double? {
        if (effectiveScore < 620 || ltvPct <= 80.0) return null
        val band = when {
            ltvPct > 95.0 -> 0
            ltvPct > 90.0 -> 1
            ltvPct > 85.0 -> 2
            else -> 3
        }
        val row = when (effectiveScore) {
            in 760..850 -> doubleArrayOf(0.41, 0.30, 0.23, 0.19)
            in 740..759 -> doubleArrayOf(0.50, 0.38, 0.30, 0.25)
            in 720..739 -> doubleArrayOf(0.60, 0.48, 0.38, 0.30)
            in 700..719 -> doubleArrayOf(0.70, 0.55, 0.40, 0.30)
            in 680..699 -> doubleArrayOf(1.05, 0.80, 0.60, 0.45)
            in 660..679 -> doubleArrayOf(1.45, 1.15, 0.90, 0.68)
            in 640..659 -> doubleArrayOf(1.81, 1.44, 1.13, 0.85)
            else -> doubleArrayOf(2.29, 1.92, 1.57, 1.17) // 620–639
        }
        return row[band]
    }

    /**
     * Official VA Regional Monthly Residual Income Guidelines (Table 1 & Table 2).
     */
    fun vaRequiredResidualIncome(region: VaRegion, householdSize: Int, loanAmount: Double): Double {
        val size = householdSize.coerceAtLeast(1)
        val isLargeLoan = loanAmount >= 80_000.0
        val baseBySize = if (isLargeLoan) {
            when (region) {
                VaRegion.NORTHEAST -> listOf(450.0, 755.0, 909.0, 1025.0, 1062.0)
                VaRegion.MIDWEST -> listOf(441.0, 738.0, 889.0, 1003.0, 1039.0)
                VaRegion.SOUTH -> listOf(441.0, 738.0, 889.0, 1003.0, 1039.0)
                VaRegion.WEST -> listOf(491.0, 823.0, 990.0, 1117.0, 1158.0)
            }
        } else {
            when (region) {
                VaRegion.NORTHEAST -> listOf(390.0, 654.0, 788.0, 888.0, 921.0)
                VaRegion.MIDWEST -> listOf(382.0, 641.0, 772.0, 868.0, 902.0)
                VaRegion.SOUTH -> listOf(382.0, 641.0, 772.0, 868.0, 902.0)
                VaRegion.WEST -> listOf(425.0, 713.0, 859.0, 967.0, 1004.0)
            }
        }
        return if (size <= 5) {
            baseBySize[size - 1]
        } else {
            val extraMembers = (size - 5).coerceAtMost(2)
            baseBySize[4] + (extraMembers * (if (isLargeLoan) 80.0 else 75.0))
        }
    }

    fun calculatePmiDropOff(
        homePrice: Double,
        initialLoan: Double,
        annualRatePct: Double,
        termMonths: Int,
        monthlyPmi: Double,
        extraMonthlyPrincipal: Double
    ): PmiDropOffInfo {
        val target80 = homePrice * 0.80
        val target78 = homePrice * 0.78
        val monthlyRate = (annualRatePct / 100.0) / 12.0
        val scheduledPi = calculateMonthlyPI(initialLoan, annualRatePct, termMonths)

        var stdBal = initialLoan
        var stdMonth80 = 0
        var stdMonth78 = 0
        var month = 0
        while (stdBal > 0.01 && month < termMonths) {
            month++
            val interest = stdBal * monthlyRate
            val prin = (scheduledPi - interest).coerceAtLeast(0.0)
            stdBal = (stdBal - prin).coerceAtLeast(0.0)
            if (stdMonth80 == 0 && stdBal <= target80) stdMonth80 = month
            if (stdMonth78 == 0 && stdBal <= target78) {
                stdMonth78 = month
                break
            }
        }

        var accBal = initialLoan
        var accMonth78 = 0
        month = 0
        while (accBal > 0.01 && month < termMonths) {
            month++
            val interest = accBal * monthlyRate
            val prin = (scheduledPi - interest).coerceAtLeast(0.0)
            accBal = (accBal - prin - extraMonthlyPrincipal).coerceAtLeast(0.0)
            if (accMonth78 == 0 && accBal <= target78) {
                accMonth78 = month
                break
            }
        }

        val stdTotalPmi = monthlyPmi * stdMonth78
        val accTotalPmi = monthlyPmi * accMonth78
        val savedDollars = (stdTotalPmi - accTotalPmi).coerceAtLeast(0.0)
        val monthsFaster = (stdMonth78 - accMonth78).coerceAtLeast(0)

        return PmiDropOffInfo(
            initialMonthlyPmi = monthlyPmi,
            standardDropOffMonth80Ltv = stdMonth80,
            standardDropOffMonth78Ltv = stdMonth78,
            acceleratedDropOffMonth78Ltv = accMonth78,
            monthsFasterWithExtra = monthsFaster,
            standardTotalPmiPaid = stdTotalPmi,
            acceleratedTotalPmiPaid = accTotalPmi,
            pmiDollarsSaved = savedDollars
        )
    }

    private fun evaluateEligibility(
        program: LoanProgramType,
        homePrice: Double,
        baseLoan: Double,
        qualifyingIncome: Double,
        frontDti: Double,
        backDti: Double,
        frontLimit: Double?,
        backBenchmark: Double,
        backMax: Double,
        minDownShortfall: Boolean,
        requiredMinDown: Double,
        effectiveDownPct: Double,
        effectiveScore: Int,
        sellerConcessions: Double,
        usdaAssetWarning: Boolean,
        usdaAssetLimit: Double,
        countyLimitExceeded: Boolean,
        countyLimit: Double,
        usdaAdjustedAnnual: Double,
        countyLoanLimitExceeded: Boolean,
        countyLoanLimit: Double,
        vaResidualCheck: VaResidualCheck?
    ): Triple<EligibilityStatus, String, String> {
        if (homePrice <= 0.0 || qualifyingIncome <= 0.0) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "ENTER INCOME & HOME PRICE",
                "Add household income and a target home price to run underwriting checks."
            )
        }

        if (countyLimitExceeded) {
            return Triple(
                EligibilityStatus.OVER_LIMIT,
                "OVER COUNTY USDA INCOME LIMIT",
                "USDA Adjusted Annual Income (${Formatters.wholeCurrency(usdaAdjustedAnnual)}) exceeds your county limit (${Formatters.wholeCurrency(countyLimit)})."
            )
        }

        if (countyLoanLimitExceeded && (program == LoanProgramType.FHA_30_FIXED || program == LoanProgramType.FHA_5_1_ARM)) {
            return Triple(
                EligibilityStatus.OVER_LIMIT,
                "OVER COUNTY FHA LOAN LIMIT",
                "Base loan (${Formatters.wholeCurrency(baseLoan)}) exceeds your county's 1-unit FHA cap (${Formatters.wholeCurrency(countyLoanLimit)}). Increase down payment or lower price."
            )
        }

        if (minDownShortfall) {
            return Triple(
                EligibilityStatus.OVER_LIMIT,
                "MIN DOWN REQUIRED (${Formatters.percent(requiredMinDown, 1)})",
                "Current down payment is ${Formatters.percent(effectiveDownPct, 1)}. Increase down payment to at least ${Formatters.percent(requiredMinDown, 1)}."
            )
        }

        val isFhaProgram = program == LoanProgramType.FHA_30_FIXED || program == LoanProgramType.FHA_5_1_ARM
        if (isFhaProgram && effectiveScore < 500) {
            return Triple(
                EligibilityStatus.OVER_LIMIT,
                "FHA REQUIRES 500+ CREDIT SCORE",
                "Effective credit score $effectiveScore is below FHA's 500 minimum (10% down at 500–579, 3.5% at 580+)."
            )
        }

        val isConvProgram = program == LoanProgramType.CONV_30_FIXED || program == LoanProgramType.CONV_15_FIXED
        if (isConvProgram && effectiveScore < 620) {
            return Triple(
                EligibilityStatus.OVER_LIMIT,
                "CONVENTIONAL REQUIRES 620+ CREDIT",
                "Effective credit score $effectiveScore is below the 620 minimum for conventional loans."
            )
        }

        val exceedsFront = frontLimit != null && frontDti > frontLimit + 0.01
        val exceedsBackMax = backDti > backMax + 0.01
        if (exceedsFront || exceedsBackMax) {
            val reason = buildString {
                if (exceedsFront) append("Front-end DTI ${Formatters.percent(frontDti, 1)} exceeds ${Formatters.percent(frontLimit!!, 0)} limit. ")
                if (exceedsBackMax) append("Back-end DTI ${Formatters.percent(backDti, 1)} exceeds ${Formatters.percent(backMax, 0)} max.")
            }.trim()
            return Triple(EligibilityStatus.OVER_LIMIT, "OVER DTI LIMIT", reason)
        }

        val isUsdaProgram = program == LoanProgramType.USDA_502_DIRECT || program == LoanProgramType.USDA_GUARANTEED
        if (isUsdaProgram && effectiveScore < 640) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "USDA MANUAL UNDERWRITE LIKELY",
                "Effective credit score $effectiveScore is below 640; USDA automated approval typically needs 640+ — below that is a manual underwrite."
            )
        }

        // Seller concessions over the program cap: a warning only — the
        // closing-cost math is unchanged.
        val concessionCap = sellerConcessionCapPct(program, effectiveDownPct)
        val concessionsPct = if (homePrice > 0.0) (sellerConcessions / homePrice) * 100.0 else 0.0
        if (concessionsPct > concessionCap + 0.01) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "SELLER CONCESSIONS OVER CAP",
                "Seller concessions ${Formatters.percent(concessionsPct, 1)} exceed the ${program.shortTitle} cap of ${Formatters.percent(concessionCap, 1)} — the excess may need to come from the buyer or be removed."
            )
        }

        if (countyLoanLimitExceeded && (program == LoanProgramType.CONV_30_FIXED || program == LoanProgramType.CONV_15_FIXED)) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "JUMBO LOAN (> CONFORMING CAP)",
                "Base loan (${Formatters.wholeCurrency(baseLoan)}) exceeds your county's FHFA conforming limit (${Formatters.wholeCurrency(countyLoanLimit)}). Jumbo underwriting typically requires 10–20% down and extra reserves."
            )
        }

        if (vaResidualCheck != null && !vaResidualCheck.passes) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "VA RESIDUAL INCOME SHORTFALL",
                "Est. VA residual (${Formatters.currency(vaResidualCheck.estimatedResidualMonthly)}/mo) is below the ${vaResidualCheck.region.label} requirement (${Formatters.currency(vaResidualCheck.requiredResidualMonthly)}/mo)."
            )
        }

        val inBorderlineBand = backDti > backBenchmark + 0.01 && backDti <= backMax + 0.01
        if (inBorderlineBand) {
            val label = when (program) {
                LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM ->
                    "Back-end DTI ${Formatters.percent(backDti, 1)} exceeds 43% benchmark (AUS allows up to 55% with compensating factors)."
                LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED ->
                    "Back-end DTI ${Formatters.percent(backDti, 1)} exceeds 45% benchmark (DU/LP allows up to 50% with strong credit/reserves)."
                LoanProgramType.VA_VLB ->
                    "Back-end DTI ${Formatters.percent(backDti, 1)} exceeds 41% benchmark (requires strong VA residual income — currently passing)."
                else -> "Back-end DTI is in the borderline underwriting band."
            }
            return Triple(EligibilityStatus.BORDERLINE, "BORDERLINE DTI", label)
        }

        if (usdaAssetWarning) {
            return Triple(
                EligibilityStatus.BORDERLINE,
                "ASSET CHECK (> ${Formatters.wholeCurrency(usdaAssetLimit)})",
                "DTI passes, but post-closing cash reserves exceed USDA 502 Direct's ${Formatters.wholeCurrency(usdaAssetLimit)} non-retirement asset cap. Excess assets may be required toward down payment."
            )
        }

        return Triple(
            EligibilityStatus.PASS,
            "PASS — WITHIN GUIDELINES",
            "Meets ${program.shortTitle} down payment and DTI guidelines (${Formatters.percent(backDti, 1)} back-end DTI)."
        )
    }

    fun solveMaxAffordableHomePrice(
        program: LoanProgramType,
        inputs: CalculatorInputState,
        income: IncomeSummary
    ): Double = solveMaxAffordable(program, inputs, income).first

    fun solveMaxAffordable(
        program: LoanProgramType,
        inputs: CalculatorInputState,
        income: IncomeSummary
    ): Pair<Double, Double> {
        val usesFhaDpaGrossUp = program == LoanProgramType.FHA_30_FIXED ||
            program == LoanProgramType.FHA_5_1_ARM ||
            program == LoanProgramType.DPA_HFA
        val qualifyingIncome = if (usesFhaDpaGrossUp) income.qualifyingMonthlyFhaDpa else income.qualifyingMonthlyUsdaConvVa
        if (qualifyingIncome <= 0.0) return 0.0 to 0.0

        val sale = calculateSaleProceeds(inputs)
        val backTargetLimit = when (program) {
            LoanProgramType.USDA_502_DIRECT, LoanProgramType.USDA_GUARANTEED -> 41.0
            LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> 43.0
            LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> 45.0
            LoanProgramType.VA_VLB -> 41.0
            LoanProgramType.DPA_HFA -> 45.0
        }
        val frontTargetLimit = when (program) {
            LoanProgramType.USDA_502_DIRECT, LoanProgramType.USDA_GUARANTEED -> 29.0
            else -> null
        }

        val fhaCap = if (program == LoanProgramType.FHA_30_FIXED || program == LoanProgramType.FHA_5_1_ARM) {
            Formatters.parseDouble(inputs.fhaCountyLoanLimit)
        } else {
            0.0
        }

        val minHomeCheck = calculateLoanProgram(
            program = program,
            inputs = inputs,
            income = income,
            homeClosing = calculateHomeClosing(inputs, sale, overrideHomePrice = 10_000.0),
            computeMaxAffordable = false
        )
        val passesAtMin = (frontTargetLimit == null || minHomeCheck.frontEndDtiPct <= frontTargetLimit) &&
            minHomeCheck.backEndDtiPct <= backTargetLimit
        if (!passesAtMin) return 0.0 to 0.0

        // The tested price must also clear the program's minimum down
        // payment (score-dependent for FHA) — a fixed dollar down payment
        // is a smaller % as the price rises.
        val reqMinDown = requiredMinDownPct(program, effectiveCreditScore(inputs))
        var low = 10_000.0
        var high = 3_000_000.0
        repeat(32) {
            val mid = (low + high) / 2.0
            val closingAtMid = calculateHomeClosing(inputs, sale, overrideHomePrice = mid)
            val resultAtMid = calculateLoanProgram(
                program = program,
                inputs = inputs,
                income = income,
                homeClosing = closingAtMid,
                computeMaxAffordable = false
            )
            val okFront = frontTargetLimit == null || resultAtMid.frontEndDtiPct <= frontTargetLimit
            val okBack = resultAtMid.backEndDtiPct <= backTargetLimit
            val okFhaCap = fhaCap <= 0.0 || closingAtMid.baseLoanAmount <= fhaCap
            val okMinDown = reqMinDown != null &&
                creditedDownPct(program, inputs, closingAtMid) + 0.001 >= reqMinDown
            if (okFront && okBack && okFhaCap && okMinDown) {
                low = mid
            } else {
                high = mid
            }
        }
        val maxPrice = floor(low / 500.0) * 500.0
        val atMaxClosing = calculateHomeClosing(inputs, sale, overrideHomePrice = maxPrice)
        if (reqMinDown == null || creditedDownPct(program, inputs, atMaxClosing) + 0.001 < reqMinDown) {
            return 0.0 to 0.0
        }
        val atMaxResult = calculateLoanProgram(
            program = program,
            inputs = inputs,
            income = income,
            homeClosing = atMaxClosing,
            computeMaxAffordable = false
        )
        return maxPrice to atMaxResult.totalMonthlyPitiMi
    }

    fun calculateBudget(
        inputs: CalculatorInputState,
        income: IncomeSummary,
        homeClosing: HomeClosingSummary,
        activeLoan: LoanComparisonResult
    ): BudgetCashflowSummary {
        val currentRent = Formatters.parseDouble(inputs.currentMonthlyRent)
        val rentVsBuy = activeLoan.totalMonthlyPitiMi - currentRent

        val maintPct = Formatters.parseDouble(inputs.maintenanceReservePct).coerceIn(0.0, 10.0)
        val monthlyMaint = (homeClosing.homePrice * (maintPct / 100.0)) / 12.0

        val groceries = Formatters.parseDouble(inputs.groceriesHousehold)
        val utilities = Formatters.parseDouble(inputs.utilitiesInternet)
        val gasAuto = Formatters.parseDouble(inputs.gasAutoInsurance)
        val healthcare = Formatters.parseDouble(inputs.healthcarePhoneSubs)
        val other = Formatters.parseDouble(inputs.otherUnnamedExpenses)
        val livingExpenses = groceries + utilities + gasAuto + healthcare + other

        val existingDebts = Formatters.parseDouble(inputs.existingMonthlyDebts)
        val extraPrincipal = if (inputs.deductExtraPrincipalFromBudget) {
            Formatters.parseDouble(inputs.extraMonthlyPrincipal)
        } else {
            0.0
        }

        val totalBaseline = activeLoan.totalMonthlyPitiMi + existingDebts + monthlyMaint + livingExpenses + extraPrincipal
        val leftOver = income.netTakeHomeMonthly - totalBaseline

        val savingsRateNet = if (income.netTakeHomeMonthly > 0.0) {
            (leftOver / income.netTakeHomeMonthly) * 100.0
        } else {
            0.0
        }
        val savingsRateGross = if (income.combinedActualMonthly > 0.0) {
            (leftOver / income.combinedActualMonthly) * 100.0
        } else {
            0.0
        }

        val reserve = if (activeLoan.program == LoanProgramType.DPA_HFA) {
            val savings = Formatters.parseDouble(inputs.existingCashSavings)
            val sale = calculateSaleProceeds(inputs)
            savings + sale.effectiveNetProceeds - activeLoan.adjustedCashToClose
        } else {
            homeClosing.postClosingCashReserve
        }

        val runway = if (totalBaseline > 0.0 && reserve > 0.0) {
            reserve / totalBaseline
        } else {
            0.0
        }

        return BudgetCashflowSummary(
            currentMonthlyRent = currentRent,
            rentVsBuyDiff = rentVsBuy,
            monthlyMaintenanceReserve = monthlyMaint,
            totalLivingExpenses = livingExpenses,
            extraPrincipalDeducted = extraPrincipal,
            totalMonthlyBaselineExpenses = totalBaseline,
            moneyLeftOverMonthly = leftOver,
            savingsRateOfNetPct = savingsRateNet,
            savingsRateOfGrossPct = savingsRateGross,
            emergencyFundRunwayMonths = runway,
            effectivePostClosingReserve = reserve
        )
    }

    fun calculateAmortization(
        inputs: CalculatorInputState,
        homeClosing: HomeClosingSummary,
        activeLoan: LoanComparisonResult
    ): AmortizationSummary {
        val principal = activeLoan.financedLoanAmount
        val termMonths = activeLoan.termYears * 12
        val annualRate = if (activeLoan.usdaSubsidyApplied) {
            activeLoan.usdaEffectiveInterestRatePct
        } else {
            activeLoan.effectiveNoteRatePct
        }
        val extraMonthly = Formatters.parseDouble(inputs.extraMonthlyPrincipal)

        if (principal <= 0.0 || termMonths <= 0) {
            return AmortizationSummary(
                standardTermMonths = termMonths,
                acceleratedTermMonths = termMonths
            )
        }

        val monthlyRate = (annualRate / 100.0) / 12.0
        val scheduledPi = calculateMonthlyPI(principal, annualRate, termMonths)

        val standardTotalPayoff = scheduledPi * termMonths
        val standardTotalInterest = (standardTotalPayoff - principal).coerceAtLeast(0.0)

        var balance = principal
        var month = 0
        var totalInterestAccrued = 0.0
        val monthlyRows = ArrayList<AmortizationRow>(termMonths)
        val annualRows = ArrayList<AmortizationRow>(activeLoan.termYears + 1)
        var yearPi = 0.0
        var yearExtra = 0.0
        var yearInterest = 0.0

        val accBalanceByYear = mutableMapOf(0 to principal)
        val cumInterestByYear = mutableMapOf(0 to 0.0)

        while (balance > 0.005 && month < termMonths * 2) {
            month++
            val interest = balance * monthlyRate
            val scheduledPrincipal = (scheduledPi - interest).coerceAtLeast(0.0)

            val actualPrincipalFromPi: Double
            val actualExtra: Double
            val actualPi: Double

            if (scheduledPrincipal >= balance) {
                actualPrincipalFromPi = balance
                actualPi = balance + interest
                actualExtra = 0.0
            } else {
                actualPrincipalFromPi = scheduledPrincipal
                actualPi = scheduledPi
                val remainingAfterScheduled = balance - actualPrincipalFromPi
                actualExtra = minOf(extraMonthly, remainingAfterScheduled)
            }

            balance = (balance - actualPrincipalFromPi - actualExtra).coerceAtLeast(0.0)
            totalInterestAccrued += interest

            monthlyRows.add(
                AmortizationRow(
                    periodNumber = month,
                    periodLabel = "Mo $month",
                    principalAndInterest = actualPi,
                    extraPrincipal = actualExtra,
                    interestPaid = interest,
                    endingBalance = balance
                )
            )

            yearPi += actualPi
            yearExtra += actualExtra
            yearInterest += interest

            if (month % 12 == 0 || balance <= 0.005) {
                val yearNum = ceil(month / 12.0).toInt()
                annualRows.add(
                    AmortizationRow(
                        periodNumber = yearNum,
                        periodLabel = "Yr $yearNum",
                        principalAndInterest = yearPi,
                        extraPrincipal = yearExtra,
                        interestPaid = yearInterest,
                        endingBalance = balance
                    )
                )
                accBalanceByYear[yearNum] = balance
                cumInterestByYear[yearNum] = totalInterestAccrued
                yearPi = 0.0
                yearExtra = 0.0
                yearInterest = 0.0
            }
        }

        // Build dual-curve yearly chart points (Year 0 .. Standard Term Years)
        val totalYears = activeLoan.termYears
        val chartPoints = ArrayList<AmortizationChartPoint>(totalYears + 1)
        var lastAccBal = principal
        var lastCumInt = 0.0
        for (yr in 0..totalYears) {
            val stdBal = if (yr == 0) principal
            else remainingBalanceAfterMonths(principal, annualRate, termMonths, (yr * 12).coerceAtMost(termMonths))
            val accBal = accBalanceByYear[yr] ?: if (yr > ceil(month / 12.0).toInt()) 0.0 else lastAccBal
            val cumInt = cumInterestByYear[yr] ?: lastCumInt
            lastAccBal = accBal
            lastCumInt = cumInt
            chartPoints.add(
                AmortizationChartPoint(
                    year = yr,
                    standardBalance = stdBal,
                    acceleratedBalance = accBal,
                    cumulativeInterest = cumInt
                )
            )
        }

        val interestSaved = (standardTotalInterest - totalInterestAccrued).coerceAtLeast(0.0)
        val monthsSaved = (termMonths - month).coerceAtLeast(0)

        return AmortizationSummary(
            standardTermMonths = termMonths,
            acceleratedTermMonths = month,
            monthsSaved = monthsSaved,
            standardTotalInterest = standardTotalInterest,
            acceleratedTotalInterest = totalInterestAccrued,
            totalInterestSaved = interestSaved,
            finalTotalPayoff = principal + totalInterestAccrued,
            pmiDropOff = activeLoan.pmiDropOff,
            annualRows = annualRows,
            monthlyRows = monthlyRows,
            chartPoints = chartPoints
        )
    }

    fun calculateMonthlyPI(principal: Double, annualRatePct: Double, termMonths: Int): Double {
        if (principal <= 0.0 || termMonths <= 0) return 0.0
        val monthlyRate = (annualRatePct / 100.0) / 12.0
        if (monthlyRate <= 0.0) return principal / termMonths
        val factor = (1.0 + monthlyRate).pow(termMonths)
        return principal * (monthlyRate * factor) / (factor - 1.0)
    }

    fun remainingBalanceAfterMonths(
        principal: Double,
        annualRatePct: Double,
        termMonths: Int,
        elapsedMonths: Int
    ): Double {
        if (principal <= 0.0 || elapsedMonths >= termMonths) return 0.0
        val r = (annualRatePct / 100.0) / 12.0
        if (r <= 0.0) return principal * (1.0 - elapsedMonths.toDouble() / termMonths.toDouble())
        val factorN = (1.0 + r).pow(termMonths)
        val factorP = (1.0 + r).pow(elapsedMonths)
        return (principal * (factorN - factorP) / (factorN - 1.0)).coerceAtLeast(0.0)
    }

    fun solveEffectiveAnnualRate(
        principal: Double,
        targetMonthlyPi: Double,
        termMonths: Int,
        maxRatePct: Double
    ): Double {
        if (principal <= 0.0 || termMonths <= 0) return 0.0
        val zeroRatePi = principal / termMonths
        if (targetMonthlyPi <= zeroRatePi) return 0.0
        var low = 0.0
        var high = maxRatePct.coerceAtLeast(1.0)
        repeat(32) {
            val mid = (low + high) / 2.0
            val pi = calculateMonthlyPI(principal, mid, termMonths)
            if (abs(pi - targetMonthlyPi) < 0.01) return mid
            if (pi < targetMonthlyPi) low = mid else high = mid
        }
        return (low + high) / 2.0
    }
}
