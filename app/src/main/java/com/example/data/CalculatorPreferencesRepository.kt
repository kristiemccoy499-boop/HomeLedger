package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmortizationViewMode
import com.example.model.BuyerStatus
import com.example.model.CalculatorInputState
import com.example.model.DpaType
import com.example.model.FicoTier
import com.example.model.IncomeMode
import com.example.model.LoanProgramType
import com.example.model.VaRegion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.calculatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "homeledger_calculator_prefs"
)

class CalculatorPreferencesRepository(private val context: Context) {

    private object Keys {
        val PRIMARY_INCOME_MODE = stringPreferencesKey("primary_income_mode")
        val PRIMARY_HOURLY_RATE = stringPreferencesKey("primary_hourly_rate")
        val PRIMARY_HOURS_PER_WEEK = stringPreferencesKey("primary_hours_per_week")
        val PRIMARY_MONTHLY_PAY = stringPreferencesKey("primary_monthly_pay")
        val PRIMARY_SOCIAL_SECURITY = stringPreferencesKey("primary_social_security")
        val CO_BORROWER_ENABLED = booleanPreferencesKey("co_borrower_enabled")
        val CO_INCOME_MODE = stringPreferencesKey("co_income_mode")
        val CO_HOURLY_RATE = stringPreferencesKey("co_hourly_rate")
        val CO_HOURS_PER_WEEK = stringPreferencesKey("co_hours_per_week")
        val CO_MONTHLY_PAY = stringPreferencesKey("co_monthly_pay")
        val CO_SOCIAL_SECURITY = stringPreferencesKey("co_social_security")
        val MEDICARE_DEDUCTIONS = stringPreferencesKey("medicare_deductions")
        val HOUSEHOLD_SIZE = intPreferencesKey("household_size")
        val DEPENDENTS_UNDER_18 = intPreferencesKey("dependents_under_18")
        val TAX_WITHHOLDING_PCT = stringPreferencesKey("tax_withholding_pct")
        val EXISTING_MONTHLY_DEBTS = stringPreferencesKey("existing_monthly_debts")
        val EXISTING_CASH_SAVINGS = stringPreferencesKey("existing_cash_savings")

        val BUYER_STATUS = stringPreferencesKey("buyer_status")
        val CURRENT_SALE_PRICE = stringPreferencesKey("current_sale_price")
        val REMAINING_MORTGAGE_PAYOFF = stringPreferencesKey("remaining_mortgage_payoff")
        val BACK_PROPERTY_TAXES = stringPreferencesKey("back_property_taxes")
        val CAPITAL_GAINS_SET_ASIDE = stringPreferencesKey("capital_gains_set_aside")
        val REALTOR_SELLING_COSTS_PCT = stringPreferencesKey("realtor_selling_costs_pct")

        val TARGET_CITY_OR_COUNTY = stringPreferencesKey("target_city_or_county")
        val SELECTED_STATE_CODE = stringPreferencesKey("selected_state_code")
        val HOME_PURCHASE_PRICE = stringPreferencesKey("home_purchase_price")
        val CASH_DOWN_PAYMENT = stringPreferencesKey("cash_down_payment")
        val ANNUAL_TAX_RATE_PCT = stringPreferencesKey("annual_tax_rate_pct")
        val HOMESTEAD_EXEMPTION = stringPreferencesKey("homestead_exemption")
        val ANNUAL_INS_RATE_PCT = stringPreferencesKey("annual_ins_rate_pct")
        val ITEMIZED_CLOSING_ENABLED = booleanPreferencesKey("itemized_closing_enabled")
        val BUYER_CLOSING_COSTS_PCT = stringPreferencesKey("buyer_closing_costs_pct")
        val CLOSING_LENDER_FEES = stringPreferencesKey("closing_lender_fees")
        val CLOSING_TITLE_APPRAISAL = stringPreferencesKey("closing_title_appraisal")
        val CLOSING_PREPAID_INTEREST = stringPreferencesKey("closing_prepaid_interest")
        val CLOSING_INITIAL_ESCROW = stringPreferencesKey("closing_initial_escrow")
        val SELLER_CONCESSIONS = stringPreferencesKey("seller_concessions")
        val DISCOUNT_POINTS = stringPreferencesKey("discount_points")
        val MONTHLY_HOA_DUES = stringPreferencesKey("monthly_hoa_dues")

        val CREDIT_SCORE = stringPreferencesKey("credit_score")
        val CO_CREDIT_SCORE = stringPreferencesKey("co_credit_score")
        val SELECTED_FICO_TIER = stringPreferencesKey("selected_fico_tier")
        val SELECTED_LOAN_PROGRAM = stringPreferencesKey("selected_loan_program")
        val USDA_DIRECT_RATE = stringPreferencesKey("usda_direct_rate")
        val USDA_DIRECT_TERM_YEARS = intPreferencesKey("usda_direct_term_years")
        val USDA_DIRECT_SUBSIDY_ENABLED = booleanPreferencesKey("usda_direct_subsidy_enabled")
        val USDA_DIRECT_ELDERLY = booleanPreferencesKey("usda_direct_elderly")
        val USDA_COUNTY_INCOME_LIMIT = stringPreferencesKey("usda_county_income_limit")
        val USDA_GUARANTEED_INCOME_LIMIT = stringPreferencesKey("usda_guaranteed_income_limit")
        val USDA_RURAL_ELIGIBILITY_NOTE = stringPreferencesKey("usda_rural_eligibility_note")
        val FHA_COUNTY_LOAN_LIMIT = stringPreferencesKey("fha_county_loan_limit")
        val CONFORMING_COUNTY_LOAN_LIMIT = stringPreferencesKey("conforming_county_loan_limit")
        val USDA_GUARANTEED_RATE = stringPreferencesKey("usda_guaranteed_rate")
        val FHA_30_RATE = stringPreferencesKey("fha_30_rate")
        val FHA_ARM_RATE = stringPreferencesKey("fha_arm_rate")
        val CONV_30_RATE = stringPreferencesKey("conv_30_rate")
        val CONV_15_RATE = stringPreferencesKey("conv_15_rate")
        val CONV_PMI_RATE = stringPreferencesKey("conv_pmi_rate")
        val VA_RATE = stringPreferencesKey("va_rate")
        val VA_FUNDING_FEE_PCT = stringPreferencesKey("va_funding_fee_pct")
        val VA_FUNDING_FEE_EXEMPT = booleanPreferencesKey("va_funding_fee_exempt")
        val VA_SUBSEQUENT_USE = booleanPreferencesKey("va_subsequent_use")
        val VA_REGION = stringPreferencesKey("va_region")
        val DPA_RATE = stringPreferencesKey("dpa_rate")
        val DPA_PERCENT = intPreferencesKey("dpa_percent")
        val DPA_TYPE = stringPreferencesKey("dpa_type")

        val CURRENT_MONTHLY_RENT = stringPreferencesKey("current_monthly_rent")
        val MAINTENANCE_RESERVE_PCT = stringPreferencesKey("maintenance_reserve_pct")
        val GROCERIES_HOUSEHOLD = stringPreferencesKey("groceries_household")
        val UTILITIES_INTERNET = stringPreferencesKey("utilities_internet")
        val GAS_AUTO_INSURANCE = stringPreferencesKey("gas_auto_insurance")
        val HEALTHCARE_PHONE_SUBS = stringPreferencesKey("healthcare_phone_subs")
        val OTHER_UNNAMED_EXPENSES = stringPreferencesKey("other_unnamed_expenses")
        val DEDUCT_EXTRA_PRINCIPAL = booleanPreferencesKey("deduct_extra_principal")

        val EXTRA_MONTHLY_PRINCIPAL = stringPreferencesKey("extra_monthly_principal")
        val AMORTIZATION_VIEW_MODE = stringPreferencesKey("amortization_view_mode")
    }

    val savedInputsFlow: Flow<CalculatorInputState> = context.calculatorDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e
        }
        .map { p ->
            val defaults = CalculatorInputState()
            CalculatorInputState(
                primaryIncomeMode = p[Keys.PRIMARY_INCOME_MODE]?.let { runCatching { IncomeMode.valueOf(it) }.getOrNull() } ?: defaults.primaryIncomeMode,
                primaryHourlyRate = p[Keys.PRIMARY_HOURLY_RATE] ?: defaults.primaryHourlyRate,
                primaryHoursPerWeek = p[Keys.PRIMARY_HOURS_PER_WEEK] ?: defaults.primaryHoursPerWeek,
                primaryMonthlyPay = p[Keys.PRIMARY_MONTHLY_PAY] ?: defaults.primaryMonthlyPay,
                primarySocialSecurity = p[Keys.PRIMARY_SOCIAL_SECURITY] ?: defaults.primarySocialSecurity,
                coBorrowerEnabled = p[Keys.CO_BORROWER_ENABLED] ?: defaults.coBorrowerEnabled,
                coIncomeMode = p[Keys.CO_INCOME_MODE]?.let { runCatching { IncomeMode.valueOf(it) }.getOrNull() } ?: defaults.coIncomeMode,
                coHourlyRate = p[Keys.CO_HOURLY_RATE] ?: defaults.coHourlyRate,
                coHoursPerWeek = p[Keys.CO_HOURS_PER_WEEK] ?: defaults.coHoursPerWeek,
                coMonthlyPay = p[Keys.CO_MONTHLY_PAY] ?: defaults.coMonthlyPay,
                coSocialSecurity = p[Keys.CO_SOCIAL_SECURITY] ?: defaults.coSocialSecurity,
                medicareBenefitDeductions = p[Keys.MEDICARE_DEDUCTIONS] ?: defaults.medicareBenefitDeductions,
                householdSize = p[Keys.HOUSEHOLD_SIZE] ?: defaults.householdSize,
                dependentsUnder18 = p[Keys.DEPENDENTS_UNDER_18] ?: defaults.dependentsUnder18,
                taxWithholdingPct = p[Keys.TAX_WITHHOLDING_PCT] ?: defaults.taxWithholdingPct,
                existingMonthlyDebts = p[Keys.EXISTING_MONTHLY_DEBTS] ?: defaults.existingMonthlyDebts,
                existingCashSavings = p[Keys.EXISTING_CASH_SAVINGS] ?: defaults.existingCashSavings,

                buyerStatus = p[Keys.BUYER_STATUS]?.let { runCatching { BuyerStatus.valueOf(it) }.getOrNull() } ?: defaults.buyerStatus,
                currentSalePrice = p[Keys.CURRENT_SALE_PRICE] ?: defaults.currentSalePrice,
                remainingMortgagePayoff = p[Keys.REMAINING_MORTGAGE_PAYOFF] ?: defaults.remainingMortgagePayoff,
                backPropertyTaxes = p[Keys.BACK_PROPERTY_TAXES] ?: defaults.backPropertyTaxes,
                capitalGainsSetAside = p[Keys.CAPITAL_GAINS_SET_ASIDE] ?: defaults.capitalGainsSetAside,
                realtorSellingCostsPct = p[Keys.REALTOR_SELLING_COSTS_PCT] ?: defaults.realtorSellingCostsPct,

                targetCityOrCounty = p[Keys.TARGET_CITY_OR_COUNTY] ?: defaults.targetCityOrCounty,
                selectedStateCode = p[Keys.SELECTED_STATE_CODE] ?: defaults.selectedStateCode,
                homePurchasePrice = p[Keys.HOME_PURCHASE_PRICE] ?: defaults.homePurchasePrice,
                cashDownPayment = p[Keys.CASH_DOWN_PAYMENT] ?: defaults.cashDownPayment,
                annualPropertyTaxRatePct = p[Keys.ANNUAL_TAX_RATE_PCT] ?: defaults.annualPropertyTaxRatePct,
                homesteadExemptionAmount = p[Keys.HOMESTEAD_EXEMPTION] ?: defaults.homesteadExemptionAmount,
                annualHomeInsuranceRatePct = p[Keys.ANNUAL_INS_RATE_PCT] ?: defaults.annualHomeInsuranceRatePct,
                itemizedClosingEnabled = p[Keys.ITEMIZED_CLOSING_ENABLED] ?: defaults.itemizedClosingEnabled,
                buyerClosingCostsPct = p[Keys.BUYER_CLOSING_COSTS_PCT] ?: defaults.buyerClosingCostsPct,
                closingLenderFees = p[Keys.CLOSING_LENDER_FEES] ?: defaults.closingLenderFees,
                closingTitleAppraisalFees = p[Keys.CLOSING_TITLE_APPRAISAL] ?: defaults.closingTitleAppraisalFees,
                closingPrepaidInterest = p[Keys.CLOSING_PREPAID_INTEREST] ?: defaults.closingPrepaidInterest,
                closingInitialEscrow = p[Keys.CLOSING_INITIAL_ESCROW] ?: defaults.closingInitialEscrow,
                sellerConcessions = p[Keys.SELLER_CONCESSIONS] ?: defaults.sellerConcessions,
                discountPoints = p[Keys.DISCOUNT_POINTS] ?: defaults.discountPoints,
                monthlyHoaDues = p[Keys.MONTHLY_HOA_DUES] ?: defaults.monthlyHoaDues,

                creditScore = p[Keys.CREDIT_SCORE] ?: defaults.creditScore,
                coCreditScore = p[Keys.CO_CREDIT_SCORE] ?: defaults.coCreditScore,
                selectedFicoTier = p[Keys.SELECTED_FICO_TIER]?.let { runCatching { FicoTier.valueOf(it) }.getOrNull() } ?: defaults.selectedFicoTier,
                selectedLoanProgram = p[Keys.SELECTED_LOAN_PROGRAM]?.let { runCatching { LoanProgramType.valueOf(it) }.getOrNull() } ?: defaults.selectedLoanProgram,
                usdaDirectRate = p[Keys.USDA_DIRECT_RATE] ?: defaults.usdaDirectRate,
                usdaDirectTermYears = p[Keys.USDA_DIRECT_TERM_YEARS] ?: defaults.usdaDirectTermYears,
                usdaDirectSubsidyEnabled = p[Keys.USDA_DIRECT_SUBSIDY_ENABLED] ?: defaults.usdaDirectSubsidyEnabled,
                usdaDirectElderlyHousehold = p[Keys.USDA_DIRECT_ELDERLY] ?: defaults.usdaDirectElderlyHousehold,
                usdaCountyIncomeLimit = p[Keys.USDA_COUNTY_INCOME_LIMIT] ?: defaults.usdaCountyIncomeLimit,
                usdaGuaranteedIncomeLimit = p[Keys.USDA_GUARANTEED_INCOME_LIMIT] ?: defaults.usdaGuaranteedIncomeLimit,
                usdaRuralEligibilityNote = p[Keys.USDA_RURAL_ELIGIBILITY_NOTE] ?: defaults.usdaRuralEligibilityNote,
                fhaCountyLoanLimit = p[Keys.FHA_COUNTY_LOAN_LIMIT] ?: defaults.fhaCountyLoanLimit,
                conformingCountyLoanLimit = p[Keys.CONFORMING_COUNTY_LOAN_LIMIT] ?: defaults.conformingCountyLoanLimit,
                usdaGuaranteedRate = p[Keys.USDA_GUARANTEED_RATE] ?: defaults.usdaGuaranteedRate,
                fha30Rate = p[Keys.FHA_30_RATE] ?: defaults.fha30Rate,
                fhaArmRate = p[Keys.FHA_ARM_RATE] ?: defaults.fhaArmRate,
                conv30Rate = p[Keys.CONV_30_RATE] ?: defaults.conv30Rate,
                conv15Rate = p[Keys.CONV_15_RATE] ?: defaults.conv15Rate,
                convPmiRatePct = p[Keys.CONV_PMI_RATE] ?: defaults.convPmiRatePct,
                vaRate = p[Keys.VA_RATE] ?: defaults.vaRate,
                vaFundingFeePct = p[Keys.VA_FUNDING_FEE_PCT] ?: defaults.vaFundingFeePct,
                vaFundingFeeExempt = p[Keys.VA_FUNDING_FEE_EXEMPT] ?: defaults.vaFundingFeeExempt,
                vaSubsequentUse = p[Keys.VA_SUBSEQUENT_USE] ?: defaults.vaSubsequentUse,
                vaRegion = p[Keys.VA_REGION]?.let { runCatching { VaRegion.valueOf(it) }.getOrNull() } ?: defaults.vaRegion,
                dpaRate = p[Keys.DPA_RATE] ?: defaults.dpaRate,
                dpaPercent = p[Keys.DPA_PERCENT] ?: defaults.dpaPercent,
                dpaType = p[Keys.DPA_TYPE]?.let { runCatching { DpaType.valueOf(it) }.getOrNull() } ?: defaults.dpaType,

                currentMonthlyRent = p[Keys.CURRENT_MONTHLY_RENT] ?: defaults.currentMonthlyRent,
                maintenanceReservePct = p[Keys.MAINTENANCE_RESERVE_PCT] ?: defaults.maintenanceReservePct,
                groceriesHousehold = p[Keys.GROCERIES_HOUSEHOLD] ?: defaults.groceriesHousehold,
                utilitiesInternet = p[Keys.UTILITIES_INTERNET] ?: defaults.utilitiesInternet,
                gasAutoInsurance = p[Keys.GAS_AUTO_INSURANCE] ?: defaults.gasAutoInsurance,
                healthcarePhoneSubs = p[Keys.HEALTHCARE_PHONE_SUBS] ?: defaults.healthcarePhoneSubs,
                otherUnnamedExpenses = p[Keys.OTHER_UNNAMED_EXPENSES] ?: defaults.otherUnnamedExpenses,
                deductExtraPrincipalFromBudget = p[Keys.DEDUCT_EXTRA_PRINCIPAL] ?: defaults.deductExtraPrincipalFromBudget,

                extraMonthlyPrincipal = p[Keys.EXTRA_MONTHLY_PRINCIPAL] ?: defaults.extraMonthlyPrincipal,
                amortizationViewMode = p[Keys.AMORTIZATION_VIEW_MODE]?.let { runCatching { AmortizationViewMode.valueOf(it) }.getOrNull() } ?: defaults.amortizationViewMode
            )
        }

    suspend fun saveInputs(state: CalculatorInputState) {
        context.calculatorDataStore.edit { p ->
            p[Keys.PRIMARY_INCOME_MODE] = state.primaryIncomeMode.name
            p[Keys.PRIMARY_HOURLY_RATE] = state.primaryHourlyRate
            p[Keys.PRIMARY_HOURS_PER_WEEK] = state.primaryHoursPerWeek
            p[Keys.PRIMARY_MONTHLY_PAY] = state.primaryMonthlyPay
            p[Keys.PRIMARY_SOCIAL_SECURITY] = state.primarySocialSecurity
            p[Keys.CO_BORROWER_ENABLED] = state.coBorrowerEnabled
            p[Keys.CO_INCOME_MODE] = state.coIncomeMode.name
            p[Keys.CO_HOURLY_RATE] = state.coHourlyRate
            p[Keys.CO_HOURS_PER_WEEK] = state.coHoursPerWeek
            p[Keys.CO_MONTHLY_PAY] = state.coMonthlyPay
            p[Keys.CO_SOCIAL_SECURITY] = state.coSocialSecurity
            p[Keys.MEDICARE_DEDUCTIONS] = state.medicareBenefitDeductions
            p[Keys.HOUSEHOLD_SIZE] = state.householdSize
            p[Keys.DEPENDENTS_UNDER_18] = state.dependentsUnder18
            p[Keys.TAX_WITHHOLDING_PCT] = state.taxWithholdingPct
            p[Keys.EXISTING_MONTHLY_DEBTS] = state.existingMonthlyDebts
            p[Keys.EXISTING_CASH_SAVINGS] = state.existingCashSavings

            p[Keys.BUYER_STATUS] = state.buyerStatus.name
            p[Keys.CURRENT_SALE_PRICE] = state.currentSalePrice
            p[Keys.REMAINING_MORTGAGE_PAYOFF] = state.remainingMortgagePayoff
            p[Keys.BACK_PROPERTY_TAXES] = state.backPropertyTaxes
            p[Keys.CAPITAL_GAINS_SET_ASIDE] = state.capitalGainsSetAside
            p[Keys.REALTOR_SELLING_COSTS_PCT] = state.realtorSellingCostsPct

            p[Keys.TARGET_CITY_OR_COUNTY] = state.targetCityOrCounty
            p[Keys.SELECTED_STATE_CODE] = state.selectedStateCode
            p[Keys.HOME_PURCHASE_PRICE] = state.homePurchasePrice
            p[Keys.CASH_DOWN_PAYMENT] = state.cashDownPayment
            p[Keys.ANNUAL_TAX_RATE_PCT] = state.annualPropertyTaxRatePct
            p[Keys.HOMESTEAD_EXEMPTION] = state.homesteadExemptionAmount
            p[Keys.ANNUAL_INS_RATE_PCT] = state.annualHomeInsuranceRatePct
            p[Keys.ITEMIZED_CLOSING_ENABLED] = state.itemizedClosingEnabled
            p[Keys.BUYER_CLOSING_COSTS_PCT] = state.buyerClosingCostsPct
            p[Keys.CLOSING_LENDER_FEES] = state.closingLenderFees
            p[Keys.CLOSING_TITLE_APPRAISAL] = state.closingTitleAppraisalFees
            p[Keys.CLOSING_PREPAID_INTEREST] = state.closingPrepaidInterest
            p[Keys.CLOSING_INITIAL_ESCROW] = state.closingInitialEscrow
            p[Keys.SELLER_CONCESSIONS] = state.sellerConcessions
            p[Keys.DISCOUNT_POINTS] = state.discountPoints
            p[Keys.MONTHLY_HOA_DUES] = state.monthlyHoaDues

            p[Keys.CREDIT_SCORE] = state.creditScore
            p[Keys.CO_CREDIT_SCORE] = state.coCreditScore
            p[Keys.SELECTED_FICO_TIER] = state.selectedFicoTier.name
            p[Keys.SELECTED_LOAN_PROGRAM] = state.selectedLoanProgram.name
            p[Keys.USDA_DIRECT_RATE] = state.usdaDirectRate
            p[Keys.USDA_DIRECT_TERM_YEARS] = state.usdaDirectTermYears
            p[Keys.USDA_DIRECT_SUBSIDY_ENABLED] = state.usdaDirectSubsidyEnabled
            p[Keys.USDA_DIRECT_ELDERLY] = state.usdaDirectElderlyHousehold
            p[Keys.USDA_COUNTY_INCOME_LIMIT] = state.usdaCountyIncomeLimit
            p[Keys.USDA_GUARANTEED_INCOME_LIMIT] = state.usdaGuaranteedIncomeLimit
            p[Keys.USDA_RURAL_ELIGIBILITY_NOTE] = state.usdaRuralEligibilityNote
            p[Keys.FHA_COUNTY_LOAN_LIMIT] = state.fhaCountyLoanLimit
            p[Keys.CONFORMING_COUNTY_LOAN_LIMIT] = state.conformingCountyLoanLimit
            p[Keys.USDA_GUARANTEED_RATE] = state.usdaGuaranteedRate
            p[Keys.FHA_30_RATE] = state.fha30Rate
            p[Keys.FHA_ARM_RATE] = state.fhaArmRate
            p[Keys.CONV_30_RATE] = state.conv30Rate
            p[Keys.CONV_15_RATE] = state.conv15Rate
            p[Keys.CONV_PMI_RATE] = state.convPmiRatePct
            p[Keys.VA_RATE] = state.vaRate
            p[Keys.VA_FUNDING_FEE_PCT] = state.vaFundingFeePct
            p[Keys.VA_FUNDING_FEE_EXEMPT] = state.vaFundingFeeExempt
            p[Keys.VA_SUBSEQUENT_USE] = state.vaSubsequentUse
            p[Keys.VA_REGION] = state.vaRegion.name
            p[Keys.DPA_RATE] = state.dpaRate
            p[Keys.DPA_PERCENT] = state.dpaPercent
            p[Keys.DPA_TYPE] = state.dpaType.name

            p[Keys.CURRENT_MONTHLY_RENT] = state.currentMonthlyRent
            p[Keys.MAINTENANCE_RESERVE_PCT] = state.maintenanceReservePct
            p[Keys.GROCERIES_HOUSEHOLD] = state.groceriesHousehold
            p[Keys.UTILITIES_INTERNET] = state.utilitiesInternet
            p[Keys.GAS_AUTO_INSURANCE] = state.gasAutoInsurance
            p[Keys.HEALTHCARE_PHONE_SUBS] = state.healthcarePhoneSubs
            p[Keys.OTHER_UNNAMED_EXPENSES] = state.otherUnnamedExpenses
            p[Keys.DEDUCT_EXTRA_PRINCIPAL] = state.deductExtraPrincipalFromBudget

            p[Keys.EXTRA_MONTHLY_PRINCIPAL] = state.extraMonthlyPrincipal
            p[Keys.AMORTIZATION_VIEW_MODE] = state.amortizationViewMode.name
        }
    }

    suspend fun clearAll() {
        context.calculatorDataStore.edit { it.clear() }
    }
}
