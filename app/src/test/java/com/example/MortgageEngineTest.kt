package com.example

import com.example.engine.ListingParser
import com.example.engine.MortgageEngine
import com.example.model.BuyerStatus
import com.example.model.CalculatorInputState
import com.example.model.EligibilityStatus
import com.example.model.IncomeMode
import com.example.model.LoanProgramType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MortgageEngineTest {

    @Test
    fun defaultsInitializeAllDollarFieldsToZero() {
        val snap = MortgageEngine.calculateAll(CalculatorInputState())
        assertEquals(0.0, snap.income.combinedActualMonthly, 0.01)
        assertEquals(0.0, snap.homeClosing.homePrice, 0.01)
        assertEquals(0.0, snap.homeClosing.cashDownPayment, 0.01)
        assertEquals(0.0, snap.activeLoan!!.totalMonthlyPitiMi, 0.01)
    }

    @Test
    fun dualIncomeGrossUpAndUsdaDependentDeductionAreExact() {
        val inputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "3000",
            coBorrowerEnabled = true,
            coIncomeMode = IncomeMode.SOCIAL_SECURITY,
            coSocialSecurity = "1600",
            dependentsUnder18 = 2,
            householdSize = 4,
            taxWithholdingPct = "18.0",
            medicareBenefitDeductions = "175"
        )
        val income = MortgageEngine.calculateIncome(inputs)
        // Actual = 3000 + 1600 = 4600/mo -> 55200/yr
        assertEquals(4600.0, income.combinedActualMonthly, 0.01)
        // +25% on SS: 3000 + 2000 = 5000
        assertEquals(5000.0, income.qualifyingMonthlyUsdaConvVa, 0.01)
        // +15% on SS: 3000 + 1840 = 4840
        assertEquals(4840.0, income.qualifyingMonthlyFhaDpa, 0.01)
        // USDA Adjusted Annual = 55200 - (2 * 480) = 54240
        assertEquals(54240.0, income.usdaAdjustedAnnualIncome, 0.01)
        // Tax 18% applies ONLY to 3000 wages = 540; Net = 4600 - 540 - 175 = 3885
        assertEquals(540.0, income.monthlyTaxWithheld, 0.01)
        assertEquals(3885.0, income.netTakeHomeMonthly, 0.01)
    }

    @Test
    fun usda502DirectSubsidyAndAssetCheckWorkCorrectly() {
        val inputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "4000",
            dependentsUnder18 = 1,
            existingCashSavings = "28000",
            homePurchasePrice = "220000",
            cashDownPayment = "0",
            annualPropertyTaxRatePct = "1.74",
            annualHomeInsuranceRatePct = "0.85",
            buyerClosingCostsPct = "3.0",
            selectedLoanProgram = LoanProgramType.USDA_502_DIRECT,
            usdaDirectRate = "5.125",
            usdaDirectTermYears = 33,
            usdaDirectSubsidyEnabled = true
        )
        val snap = MortgageEngine.calculateAll(inputs)
        val direct = snap.loanResults[LoanProgramType.USDA_502_DIRECT]!!
        assertTrue(direct.usdaSubsidyApplied)
        assertTrue(direct.usdaMonthlySubsidySavings > 100.0)
        assertTrue(direct.usdaEffectiveInterestRatePct < 5.125)
        // Post-closing reserve = 28000 - 6600 = 21400 > 15000 -> Asset Check warning
        assertTrue(direct.usdaAssetCheckWarning)
        assertEquals(EligibilityStatus.BORDERLINE, direct.eligibilityStatus)
    }

    @Test
    fun conventionalPmiDropsAt20PercentDownAndArmStressTestComputes() {
        val inputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "7000",
            homePurchasePrice = "300000",
            cashDownPayment = "60000", // 20%
            discountPoints = "1",
            selectedLoanProgram = LoanProgramType.CONV_30_FIXED
        )
        val snap = MortgageEngine.calculateAll(inputs)
        val conv30 = snap.loanResults[LoanProgramType.CONV_30_FIXED]!!
        assertEquals(0.0, conv30.monthlyMortgageInsurance, 0.01)
        assertTrue(conv30.pointsBreakEvenMonths > 0.0)

        val fhaArm = snap.loanResults[LoanProgramType.FHA_5_1_ARM]!!
        val stress = fhaArm.armStressTest
        assertNotNull(stress)
        assertTrue(stress!!.year6CapPiti > stress.initialYears1To5Piti)
        assertTrue(stress.lifetimeCapPiti > stress.year6CapPiti)
    }

    @Test
    fun saleProceedsAndExtraPrincipalAmortizationSaveInterest() {
        val inputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "6500",
            buyerStatus = BuyerStatus.SELLING_CURRENT,
            currentSalePrice = "300000",
            remainingMortgagePayoff = "180000",
            realtorSellingCostsPct = "7.0",
            homePurchasePrice = "280000",
            cashDownPayment = "40000",
            selectedLoanProgram = LoanProgramType.CONV_30_FIXED,
            extraMonthlyPrincipal = "250"
        )
        val snap = MortgageEngine.calculateAll(inputs)
        // 300k - 21k fees - 180k payoff = 99k
        assertEquals(99_000.0, snap.saleProceeds.netSaleProceeds, 0.01)
        assertTrue(snap.amortization.monthsSaved > 50)
        assertTrue(snap.amortization.totalInterestSaved > 25_000.0)
    }

    @Test
    fun listingTextParserExtractsPriceHoaAndAnnualTaxes() {
        val textParsed = ListingParser.parseListingText(
            "List Price: $285,000 • 3 bed 2 bath • HOA Fee: $60/mo • Annual taxes: $4,560"
        )
        assertEquals(285_000.0, textParsed.purchasePrice!!, 0.01)
        assertEquals(60.0, textParsed.monthlyHoa!!, 0.01)
        assertEquals(4_560.0, textParsed.annualPropertyTaxDollars!!, 0.01)
    }

    @Test
    fun homesteadExemptionAndItemizedClosingCostsCalculateAccurately() {
        val inputs = CalculatorInputState(
            homePurchasePrice = "300000",
            homesteadExemptionAmount = "100000",
            annualPropertyTaxRatePct = "2.0",
            itemizedClosingEnabled = true,
            closingLenderFees = "1800",
            closingTitleAppraisalFees = "2700",
            closingPrepaidInterest = "500",
            closingInitialEscrow = "1500",
            sellerConcessions = "1000"
        )
        val snap = MortgageEngine.calculateAll(inputs)
        // Taxable = 200,000 * 2% = $4,000/yr
        assertEquals(200_000.0, snap.homeClosing.taxableHomeValue, 0.01)
        assertEquals(4_000.0, snap.homeClosing.annualPropertyTax, 0.01)
        // Itemized gross = 1800 + 2700 + 500 + 1500 = 6500; net = 6500 - 1000 = 5500
        assertEquals(6_500.0, snap.homeClosing.grossClosingCosts, 0.01)
        assertEquals(5_500.0, snap.homeClosing.netClosingCosts, 0.01)
    }

    @Test
    fun pmiDropOffVaResidualAndUsdaCountyLimitWorkCorrectly() {
        // 1. Conventional PMI drop-off & extra principal acceleration
        val convInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "7000",
            homePurchasePrice = "300000",
            cashDownPayment = "15000", // 5% down -> 95% LTV
            selectedLoanProgram = LoanProgramType.CONV_30_FIXED,
            convPmiRatePct = "0.65",
            extraMonthlyPrincipal = "300"
        )
        val convSnap = MortgageEngine.calculateAll(convInputs)
        val pmi = convSnap.activeLoan!!.pmiDropOff
        assertNotNull(pmi)
        assertTrue(pmi!!.standardDropOffMonth78Ltv > pmi.standardDropOffMonth80Ltv)
        assertTrue(pmi.acceleratedDropOffMonth78Ltv < pmi.standardDropOffMonth78Ltv)
        assertTrue(pmi.pmiDollarsSaved > 1000.0)
        assertTrue(convSnap.amortization.chartPoints.size == 31)

        // 2. VA regional residual income check
        val vaInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "6500",
            householdSize = 3,
            homePurchasePrice = "280000",
            selectedLoanProgram = LoanProgramType.VA_VLB
        )
        val vaSnap = MortgageEngine.calculateAll(vaInputs)
        val vaCheck = vaSnap.activeLoan!!.vaResidualCheck
        assertNotNull(vaCheck)
        assertEquals(889.0, vaCheck!!.requiredResidualMonthly, 0.01)
        assertTrue(vaCheck.passes)

        // 3. USDA county AMI limit exceeded triggers OVER_LIMIT
        val usdaInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "6000", // 72k/yr
            homePurchasePrice = "220000",
            usdaCountyIncomeLimit = "65000",
            selectedLoanProgram = LoanProgramType.USDA_502_DIRECT
        )
        val usdaSnap = MortgageEngine.calculateAll(usdaInputs)
        val usdaActive = usdaSnap.activeLoan!!
        assertTrue(usdaActive.usdaCountyLimitExceeded)
        assertEquals(EligibilityStatus.OVER_LIMIT, usdaActive.eligibilityStatus)
    }

    @Test
    fun countyLoanLimitsAndMaxApprovalPitiWorkCorrectly() {
        // 1. FHA county loan limit caps approval and flags OVER_LIMIT when exceeded
        val fhaInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "14000",
            homePurchasePrice = "600000",
            cashDownPayment = "25000", // base loan 575,000 > 524,225 cap
            fhaCountyLoanLimit = "524225",
            selectedLoanProgram = LoanProgramType.FHA_30_FIXED
        )
        val fhaSnap = MortgageEngine.calculateAll(fhaInputs)
        val fhaLoan = fhaSnap.activeLoan!!
        assertTrue(fhaLoan.countyLoanLimitExceeded)
        assertEquals(EligibilityStatus.OVER_LIMIT, fhaLoan.eligibilityStatus)
        assertTrue(fhaLoan.maxAffordableHomePrice <= 524_225.0 + 25_000.0)
        assertTrue(fhaLoan.maxAffordableMonthlyPiti > 0.0)

        // 2. Conventional above county conforming cap flags BORDERLINE (Jumbo)
        val convInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "20000",
            homePurchasePrice = "950000",
            cashDownPayment = "100000", // base loan 850,000 > 806,500 conforming cap
            conformingCountyLoanLimit = "806500",
            selectedLoanProgram = LoanProgramType.CONV_30_FIXED
        )
        val convSnap = MortgageEngine.calculateAll(convInputs)
        val convLoan = convSnap.activeLoan!!
        assertTrue(convLoan.countyLoanLimitExceeded)
        assertEquals(EligibilityStatus.BORDERLINE, convLoan.eligibilityStatus)
        assertTrue(convLoan.maxAffordableMonthlyPiti > 0.0)

        // 3. USDA Guaranteed uses its distinct 115% AMI limit independently from Direct 80% AMI
        val usdaDualInputs = CalculatorInputState(
            primaryIncomeMode = IncomeMode.MONTHLY,
            primaryMonthlyPay = "7000", // $84,000/yr
            homePurchasePrice = "260000",
            usdaCountyIncomeLimit = "72000", // Direct 80% AMI exceeded
            usdaGuaranteedIncomeLimit = "112000", // Guaranteed 115% AMI passes
            selectedLoanProgram = LoanProgramType.USDA_GUARANTEED
        )
        val usdaDualSnap = MortgageEngine.calculateAll(usdaDualInputs)
        assertTrue(usdaDualSnap.loanResults[LoanProgramType.USDA_502_DIRECT]!!.usdaCountyLimitExceeded)
        assertTrue(!usdaDualSnap.loanResults[LoanProgramType.USDA_GUARANTEED]!!.usdaCountyLimitExceeded)
    }
}
