package com.example.ui.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters
import com.example.engine.MortgageEngine
import com.example.model.CalculatorInputState
import com.example.model.DpaType
import com.example.model.FicoTier
import com.example.model.LoanComparisonResult
import com.example.model.LoanProgramType
import com.example.model.VaRegion
import com.example.ui.components.AllLoansComparisonMatrix
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.EligibilityStatusBanner
import com.example.ui.components.KpiTile
import com.example.ui.components.PercentTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun Section4LoanEngineCard(
    inputs: CalculatorInputState,
    loanResults: Map<LoanProgramType, LoanComparisonResult>,
    activeLoan: LoanComparisonResult,
    standardCashToClose: Double,
    usdaAdjustedAnnualIncome: Double,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit,
    onApplyFicoTier: (FicoTier) -> Unit,
    onCreditScoreChange: (String) -> Unit,
    onCoCreditScoreChange: (String) -> Unit,
    onSetHomePriceToMaxAffordable: () -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended
    var showMatrixView by rememberSaveable { mutableStateOf(false) }

    SectionCard(
        stepNumber = "04",
        title = "Multi-Loan Comparison Engine",
        subtitle = "FICO presets, all-8-loans matrix, PMI drop-off & full underwriting",
        icon = Icons.Default.AccountBalance
    ) {
        // Credit Score (FICO): exact score first, then the tier presets
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val enteredScore = inputs.creditScore.toIntOrNull()
            // The tier shown is the one the lower (effective) score maps to.
            val matchedTier = FicoTier.tierForScore(MortgageEngine.effectiveCreditScore(inputs))
            DecimalTextField(
                label = if (inputs.coBorrowerEnabled) "Primary Borrower Credit Score (FICO)" else "Your Credit Score (FICO)",
                value = inputs.creditScore,
                onValueChange = { v -> onCreditScoreChange(sanitize(v, 0)) },
                testTag = "credit_score_input",
                helperText = when {
                    inputs.creditScore.isBlank() -> "Enter your exact score (300–850) to auto-pick a tier, or tap a range below."
                    enteredScore == null -> "Enter a whole-number score, e.g. 720."
                    matchedTier != null -> "Matches the ${matchedTier.label} tier — rates & PMI updated."
                    else -> "Below 620 — no preset tier. Rates stay editable."
                }
            )
            if (inputs.coBorrowerEnabled) {
                DecimalTextField(
                    label = "Co-Borrower Credit Score (FICO)",
                    value = inputs.coCreditScore,
                    onValueChange = { v -> onCoCreditScoreChange(sanitize(v, 0)) },
                    testTag = "co_credit_score_input",
                    helperText = "The lower of the two scores drives the rate & PMI preset."
                )
            }
            Text(
                text = "Credit Score (FICO) Rate & PMI Preset",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FicoTier.entries.forEach { tier ->
                    val isSelected = tier == inputs.selectedFicoTier
                    FilterChip(
                        selected = isSelected,
                        onClick = { onApplyFicoTier(tier) },
                        label = {
                            Text(
                                text = tier.label,
                                fontFamily = MonoFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("fico_tier_${tier.name.lowercase()}")
                    )
                }
            }
        }

        // Toggle: Active Loan Detail vs All 8 Loans Matrix
        SegmentedOptionRow(
            options = listOf(false, true),
            selected = showMatrixView,
            labelProvider = { if (!it) "Selected Loan Detail" else "All 8 Loans Matrix" },
            onSelect = { showMatrixView = it },
            testTagPrefix = "loan_view_mode"
        )

        if (showMatrixView) {
            AllLoansComparisonMatrix(
                loanResults = loanResults,
                selectedProgram = inputs.selectedLoanProgram,
                standardCashToClose = standardCashToClose,
                hasTargetHomePrice = Formatters.parseDouble(inputs.homePurchasePrice) > 0.0,
                onSelectProgram = { prog ->
                    onUpdate { it.copy(selectedLoanProgram = prog) }
                    showMatrixView = false
                }
            )
        } else {
            // Horizontal Scrollable FilterChips for all 8 Loan Programs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoanProgramType.entries.forEach { program ->
                    val selected = program == inputs.selectedLoanProgram
                    val previewPiti = loanResults[program]?.totalMonthlyPitiMi ?: 0.0
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(selectedLoanProgram = program) } },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = {
                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(
                                    text = program.shortTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (previewPiti > 0.0) {
                                    Text(
                                        text = "${Formatters.wholeCurrency(previewPiti)}/mo",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily
                                    )
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("loan_tab_${program.name.lowercase()}")
                    )
                }
            }

            // Eligibility & DTI Status Banner
            EligibilityStatusBanner(
                status = activeLoan.eligibilityStatus,
                headline = activeLoan.statusHeadline,
                detail = activeLoan.statusDetail,
                modifier = Modifier.testTag("loan_eligibility_banner")
            )

            // Hero Monthly Payment (PITI + MI) Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeLoan.program.title} (${activeLoan.termYears}-Yr)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                        val displayRate = if (activeLoan.usdaSubsidyApplied) {
                            "${Formatters.percent(activeLoan.usdaEffectiveInterestRatePct, 2)} eff."
                        } else {
                            "${Formatters.percent(activeLoan.effectiveNoteRatePct, 3)} rate"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = displayRate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = Formatters.currency(activeLoan.totalMonthlyPitiMi),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("hero_monthly_piti")
                    )
                    Text(
                        text = "Estimated Monthly Payment (PITI + MI + HOA)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                    )

                    if (activeLoan.totalMonthlyPitiMi > 0.0) {
                        Spacer(Modifier.height(4.dp))
                        PaymentCompositionBar(activeLoan)
                    }
                }
            }

            // Program-Specific Editable Rate & Controls
            ProgramSpecificControls(
                inputs = inputs,
                activeLoan = activeLoan,
                usdaAdjustedAnnualIncome = usdaAdjustedAnnualIncome,
                sanitize = sanitize,
                onUpdate = onUpdate
            )

            // Itemized Monthly Breakdown
            SummaryBox(title = "Itemized Monthly Payment Breakdown") {
                SummaryMetricRow(
                    label = if (activeLoan.usdaSubsidyApplied) "Principal & Interest (Subsidized)" else "Principal & Interest (P&I)",
                    value = Formatters.currency(activeLoan.monthlyPrincipalAndInterest)
                )
                SummaryMetricRow(
                    label = "Property Taxes (Escrow)",
                    value = Formatters.currency(activeLoan.monthlyPropertyTax)
                )
                SummaryMetricRow(
                    label = "Homeowners Insurance (Escrow)",
                    value = Formatters.currency(activeLoan.monthlyHomeInsurance)
                )
                SummaryMetricRow(
                    label = "Monthly HOA Dues",
                    value = Formatters.currency(activeLoan.monthlyHoa)
                )
                SummaryMetricRow(
                    label = "Monthly MI / Guarantee Fee",
                    value = Formatters.currency(activeLoan.monthlyMortgageInsurance)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SummaryMetricRow(
                    label = "Total Monthly PITI + MI",
                    value = Formatters.currency(activeLoan.totalMonthlyPitiMi),
                    emphasize = true
                )
            }

            // Loan Totals & DTI Metrics
            SummaryBox(title = "Underwriting, Loan Size & Full-Term Cost") {
                SummaryMetricRow(
                    label = "Total Financed Loan",
                    value = Formatters.currency(activeLoan.financedLoanAmount),
                    sublabel = if (activeLoan.upfrontFeeAmount > 0.0) {
                        "Includes ${Formatters.currency(activeLoan.upfrontFeeAmount)} financed upfront fee"
                    } else null
                )
                SummaryMetricRow(
                    label = "5-Year Total Out-of-Pocket",
                    value = Formatters.wholeCurrency(activeLoan.fiveYearTotalOutOfPocket),
                    sublabel = "Cash to close + 60 monthly payments"
                )
                SummaryMetricRow(
                    label = "Full-Term Total Interest",
                    value = Formatters.currency(activeLoan.fullTermTotalInterest)
                )
                SummaryMetricRow(
                    label = "Total Payoff (Principal + Interest)",
                    value = Formatters.currency(activeLoan.fullTermTotalPayoff)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SummaryMetricRow(
                    label = "Front-End DTI (Housing)",
                    value = Formatters.percent(activeLoan.frontEndDtiPct, 1),
                    sublabel = activeLoan.frontEndLimitPct?.let { "Limit: ${Formatters.percent(it, 0)}" } ?: "No hard front-end cap"
                )
                SummaryMetricRow(
                    label = "Back-End DTI (Housing + Debts)",
                    value = Formatters.percent(activeLoan.backEndDtiPct, 1),
                    sublabel = if (activeLoan.grossUpPercentUsed > 0) {
                        "Includes +${activeLoan.grossUpPercentUsed}% SS gross-up • Limit ${Formatters.percent(activeLoan.backEndMaxPct, 0)}"
                    } else {
                        "Benchmark ${Formatters.percent(activeLoan.backEndBenchmarkPct, 0)} / Max ${Formatters.percent(activeLoan.backEndMaxPct, 0)}"
                    },
                    emphasize = true
                )
            }

            // Conventional Automatic PMI Drop-Off Tracker
            activeLoan.pmiDropOff?.let { pmi ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pmi_dropoff_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Automatic PMI Drop-Off Tracker",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SummaryMetricRow(
                            label = "Requestable Drop-Off (80% LTV)",
                            value = Formatters.monthsToYearsMonths(pmi.standardDropOffMonth80Ltv),
                            valueColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        SummaryMetricRow(
                            label = "Auto Termination (78% LTV)",
                            value = Formatters.monthsToYearsMonths(pmi.standardDropOffMonth78Ltv),
                            sublabel = "Est. total PMI: ${Formatters.wholeCurrency(pmi.standardTotalPmiPaid)}",
                            valueColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            emphasize = true
                        )
                        if (pmi.monthsFasterWithExtra > 0) {
                            SummaryMetricRow(
                                label = "With Extra Principal (Step 7)",
                                value = "${Formatters.monthsToYearsMonths(pmi.acceleratedDropOffMonth78Ltv)} (${pmi.monthsFasterWithExtra} mo sooner)",
                                sublabel = "Saves ${Formatters.wholeCurrency(pmi.pmiDollarsSaved)} in PMI",
                                valueColor = ext.positive,
                                emphasize = true
                            )
                        }
                    }
                }
            }

            // FHA 5/1 ARM Rate Reset Stress Test Card
            activeLoan.armStressTest?.let { stress ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ext.warningContainer,
                    border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = ext.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "FHA 5/1 ARM Rate Reset Stress Test",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.onWarningContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SummaryMetricRow(
                            label = "Years 1–5 Initial (${Formatters.percent(stress.initialRate, 2)})",
                            value = "${Formatters.currency(stress.initialYears1To5Piti)}/mo",
                            valueColor = ext.onWarningContainer
                        )
                        SummaryMetricRow(
                            label = "Year 6 Cap (+1% → ${Formatters.percent(stress.year6Rate, 2)})",
                            value = "${Formatters.currency(stress.year6CapPiti)}/mo",
                            valueColor = ext.onWarningContainer
                        )
                        SummaryMetricRow(
                            label = "Lifetime Cap (+5% → ${Formatters.percent(stress.lifetimeCapRate, 2)})",
                            value = "${Formatters.currency(stress.lifetimeCapPiti)}/mo",
                            valueColor = ext.negative,
                            emphasize = true
                        )
                    }
                }
            }

            // Discount Points Break-Even Callout
            if (activeLoan.pointsUpfrontCost > 0.0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Discount Points Break-Even Analysis",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        SummaryMetricRow(
                            label = "Upfront Points Cost",
                            value = Formatters.currency(activeLoan.pointsUpfrontCost),
                            valueColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        SummaryMetricRow(
                            label = "Monthly P&I Savings",
                            value = "${Formatters.currency(activeLoan.pointsMonthlyPiSavings)}/mo",
                            valueColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        SummaryMetricRow(
                            label = "Exact Break-Even Time",
                            value = if (activeLoan.pointsBreakEvenMonths > 0.0) {
                                "${String.format("%.1f", activeLoan.pointsBreakEvenMonths)} months (${Formatters.monthsToYearsMonths(activeLoan.pointsBreakEvenMonths.toInt())})"
                            } else "—",
                            valueColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            emphasize = true
                        )
                    }
                }
            }

            // Maximum Affordable Home Price + 1-Tap Action Button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Max Affordable Home Price",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (activeLoan.maxAffordableMonthlyPiti > 0.0) {
                                    "${activeLoan.program.shortTitle} DTI max • Est. ${Formatters.currency(activeLoan.maxAffordableMonthlyPiti)}/mo"
                                } else {
                                    "Based on ${activeLoan.program.shortTitle} DTI guidelines"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = Formatters.wholeCurrency(activeLoan.maxAffordableHomePrice),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.testTag("max_affordable_price_value")
                        )
                    }
                    Button(
                        onClick = onSetHomePriceToMaxAffordable,
                        enabled = activeLoan.maxAffordableHomePrice > 0.0,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("set_max_affordable_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Set Home Price to Max Affordable")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramSpecificControls(
    inputs: CalculatorInputState,
    activeLoan: LoanComparisonResult,
    usdaAdjustedAnnualIncome: Double,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended
    val program = activeLoan.program

    val currentRateValue = when (program) {
        LoanProgramType.USDA_502_DIRECT -> inputs.usdaDirectRate
        LoanProgramType.USDA_GUARANTEED -> inputs.usdaGuaranteedRate
        LoanProgramType.FHA_30_FIXED -> inputs.fha30Rate
        LoanProgramType.FHA_5_1_ARM -> inputs.fhaArmRate
        LoanProgramType.CONV_30_FIXED -> inputs.conv30Rate
        LoanProgramType.CONV_15_FIXED -> inputs.conv15Rate
        LoanProgramType.VA_VLB -> inputs.vaRate
        LoanProgramType.DPA_HFA -> inputs.dpaRate
    }

    PercentTextField(
        label = "${program.shortTitle} Interest Rate",
        value = currentRateValue,
        onValueChange = { raw ->
            val v = sanitize(raw, 3)
            onUpdate { state ->
                when (program) {
                    LoanProgramType.USDA_502_DIRECT -> state.copy(usdaDirectRate = v)
                    LoanProgramType.USDA_GUARANTEED -> state.copy(usdaGuaranteedRate = v)
                    LoanProgramType.FHA_30_FIXED -> state.copy(fha30Rate = v)
                    LoanProgramType.FHA_5_1_ARM -> state.copy(fhaArmRate = v)
                    LoanProgramType.CONV_30_FIXED -> state.copy(conv30Rate = v)
                    LoanProgramType.CONV_15_FIXED -> state.copy(conv15Rate = v)
                    LoanProgramType.VA_VLB -> state.copy(vaRate = v)
                    LoanProgramType.DPA_HFA -> state.copy(dpaRate = v)
                }
            }
        },
        testTag = "active_loan_interest_rate",
        helperText = if (Formatters.parseDouble(inputs.discountPoints) > 0.0) {
            "Note rate after points: ${Formatters.percent(activeLoan.effectiveNoteRatePct, 3)}"
        } else {
            val reqMinDown = MortgageEngine.requiredMinDownPct(program, MortgageEngine.effectiveCreditScore(inputs))
            if (reqMinDown != null) {
                "Editable market rate • Min down ${Formatters.percent(reqMinDown, 1)}"
            } else {
                "Editable market rate • Ineligible at this credit score"
            }
        }
    )

    when (program) {
        LoanProgramType.USDA_502_DIRECT -> {
            SegmentedOptionRow(
                options = listOf(33, 38),
                selected = inputs.usdaDirectTermYears,
                labelProvider = { if (it == 33) "33 Years (Standard)" else "38 Years (< 60% AMI)" },
                onSelect = { yrs -> onUpdate { it.copy(usdaDirectTermYears = yrs) } },
                testTagPrefix = "usda_direct_term"
            )

            // Prominent Material 3 Switch: 1% Interest Payment Assistance Subsidy
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (inputs.usdaDirectSubsidyEnabled) ext.positiveContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (inputs.usdaDirectSubsidyEnabled) ext.positive.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "1% Interest Payment Assistance Subsidy",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (inputs.usdaDirectSubsidyEnabled) ext.onPositiveContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Out-of-pocket PITI = max(24% USDA adj. income, 1% P&I + T&I)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (inputs.usdaDirectSubsidyEnabled) ext.onPositiveContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = inputs.usdaDirectSubsidyEnabled,
                            onCheckedChange = { enabled -> onUpdate { it.copy(usdaDirectSubsidyEnabled = enabled) } },
                            modifier = Modifier.testTag("usda_subsidy_switch")
                        )
                    }

                    if (inputs.usdaDirectSubsidyEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KpiTile(
                                label = "Monthly Subsidy Savings",
                                primaryValue = "${Formatters.currency(activeLoan.usdaMonthlySubsidySavings)}/mo",
                                secondaryValue = "Note PITI: ${Formatters.currency(activeLoan.unsubsidizedMonthlyPiti)}",
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                contentColor = ext.positive,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = "Effective Interest Rate",
                                primaryValue = Formatters.percent(activeLoan.usdaEffectiveInterestRatePct, 2),
                                secondaryValue = "Down from ${Formatters.percent(activeLoan.effectiveNoteRatePct, 2)}",
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                contentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = ext.onPositiveContainer,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(15.dp)
                            )
                            Text(
                                text = "Recapture Notice: USDA 502 Direct payment subsidy is subject to recapture when selling, transferring title, or refinancing—capped at the lesser of total subsidy received or 50% of net appreciation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.onPositiveContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Optional County USDA Direct Income Limit (80% AMI) input
            val limitNum = Formatters.parseDouble(inputs.usdaCountyIncomeLimit)
            CurrencyTextField(
                label = "County USDA Direct Limit — 80% AMI (Optional)",
                value = inputs.usdaCountyIncomeLimit,
                onValueChange = { v -> onUpdate { it.copy(usdaCountyIncomeLimit = sanitize(v, 0)) } },
                testTag = "usda_county_income_limit",
                suffixText = "/yr",
                helperText = when {
                    limitNum <= 0.0 -> "Enter the county 80% AMI limit manually"
                    usdaAdjustedAnnualIncome > limitNum -> "Adjusted income (${Formatters.wholeCurrency(usdaAdjustedAnnualIncome)}) exceeds limit"
                    else -> "PASS: ${Formatters.wholeCurrency(limitNum - usdaAdjustedAnnualIncome)} below county limit"
                }
            )

            if (inputs.usdaRuralEligibilityNote.isNotBlank()) {
                Text(
                    text = "USDA Rural Note: ${inputs.usdaRuralEligibilityNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Asset Threshold Toggle ($15,000 standard vs $20,000 elderly 62+)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Elderly / 62+ Household Asset Cap",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Raises USDA asset check limit from $15,000 to $20,000",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = inputs.usdaDirectElderlyHousehold,
                    onCheckedChange = { checked -> onUpdate { it.copy(usdaDirectElderlyHousehold = checked) } },
                    modifier = Modifier.testTag("usda_elderly_asset_toggle")
                )
            }
        }

        LoanProgramType.USDA_GUARANTEED -> {
            val limitNum = Formatters.parseDouble(inputs.usdaGuaranteedIncomeLimit)
            CurrencyTextField(
                label = "County USDA Guaranteed Limit — 115% AMI (Optional)",
                value = inputs.usdaGuaranteedIncomeLimit,
                onValueChange = { v -> onUpdate { it.copy(usdaGuaranteedIncomeLimit = sanitize(v, 0)) } },
                testTag = "usda_guaranteed_income_limit",
                suffixText = "/yr",
                helperText = when {
                    limitNum <= 0.0 -> "Enter the county 115% AMI limit manually"
                    usdaAdjustedAnnualIncome > limitNum -> "Adjusted income (${Formatters.wholeCurrency(usdaAdjustedAnnualIncome)}) exceeds limit"
                    else -> "PASS: ${Formatters.wholeCurrency(limitNum - usdaAdjustedAnnualIncome)} below county limit"
                }
            )
            if (inputs.usdaRuralEligibilityNote.isNotBlank()) {
                Text(
                    text = "USDA Rural Note: ${inputs.usdaRuralEligibilityNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Includes 1.00% upfront guarantee fee financed (${Formatters.currency(activeLoan.upfrontFeeAmount)}) and 0.35% annual fee (${Formatters.currency(activeLoan.monthlyMortgageInsurance)}/mo).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LoanProgramType.CONV_30_FIXED, LoanProgramType.CONV_15_FIXED -> {
            // PMI is auto-priced by LTV x effective FICO (see
            // MortgageEngine.pmiAnnualRatePctFor) — no longer an editable field.
            SummaryMetricRow(
                label = "Private Mortgage Insurance (PMI)",
                value = if (activeLoan.monthlyMortgageInsurance > 0.0) {
                    "PMI: ${Formatters.percent(activeLoan.mortgageInsuranceRatePctUsed, 2)} / ${Formatters.currency(activeLoan.monthlyMortgageInsurance)}/mo"
                } else {
                    "No PMI (≥ 20% down)"
                },
                sublabel = "Auto-priced by LTV & FICO (estimate)",
                emphasize = true
            )
            val confCap = Formatters.parseDouble(inputs.conformingCountyLoanLimit)
            CurrencyTextField(
                label = "County Conforming Loan Limit (Optional)",
                value = inputs.conformingCountyLoanLimit,
                onValueChange = { v -> onUpdate { it.copy(conformingCountyLoanLimit = sanitize(v, 0)) } },
                testTag = "conforming_county_loan_limit",
                helperText = when {
                    confCap <= 0.0 -> "2026 baseline $832,750 — enter your county limit"
                    activeLoan.countyLoanLimitExceeded -> "Base loan exceeds conforming cap — Jumbo rules apply"
                    else -> "Within county conforming limit (${Formatters.wholeCurrency(confCap)})"
                }
            )
        }

        LoanProgramType.VA_VLB -> {
            // Funding fee comes from the VA table (down payment + first vs
            // subsequent use) — no longer an editable % field.
            Text(
                text = "VA Funding Fee (Auto — First vs Subsequent Use)",
                style = MaterialTheme.typography.titleSmall
            )
            SegmentedOptionRow(
                options = listOf(false, true),
                selected = inputs.vaSubsequentUse,
                labelProvider = { if (!it) "First VA Use" else "Subsequent Use" },
                onSelect = { subsequent -> onUpdate { it.copy(vaSubsequentUse = subsequent) } },
                testTagPrefix = "va_use"
            )
            SummaryMetricRow(
                label = "VA Funding Fee (Financed)",
                value = if (inputs.vaFundingFeeExempt) {
                    "Exempt — $0"
                } else {
                    "${Formatters.percent(activeLoan.upfrontFeeRatePctUsed, 2)} • ${Formatters.currency(activeLoan.upfrontFeeAmount)}"
                },
                sublabel = "Financed into the loan • $0 monthly MI",
                emphasize = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Funding Fee Exempt",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Service-connected disability / surviving spouse",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = inputs.vaFundingFeeExempt,
                    onCheckedChange = { exempt -> onUpdate { it.copy(vaFundingFeeExempt = exempt) } },
                    modifier = Modifier.testTag("va_exempt_switch")
                )
            }

            // VA Regional Residual Income Selector & Check Card
            Text(
                text = "VA Residual Income Region (Household Size: ${inputs.householdSize})",
                style = MaterialTheme.typography.titleSmall
            )
            SegmentedOptionRow(
                options = VaRegion.entries,
                selected = inputs.vaRegion,
                labelProvider = { it.label },
                onSelect = { reg -> onUpdate { it.copy(vaRegion = reg) } },
                testTagPrefix = "va_region"
            )
            activeLoan.vaResidualCheck?.let { va ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("va_residual_check_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (va.passes) ext.positiveContainer else ext.warningContainer,
                    border = BorderStroke(
                        1.dp,
                        (if (va.passes) ext.positive else ext.warning).copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (va.passes) ext.positive else ext.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (va.passes) "VA Residual Income: PASS" else "VA Residual Income: SHORTFALL",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (va.passes) ext.onPositiveContainer else ext.onWarningContainer
                            )
                        }
                        SummaryMetricRow(
                            label = "${va.region.label} Region Requirement",
                            value = "${Formatters.currency(va.requiredResidualMonthly)}/mo",
                            valueColor = if (va.passes) ext.onPositiveContainer else ext.onWarningContainer
                        )
                        SummaryMetricRow(
                            label = "Estimated Household Residual",
                            value = "${Formatters.currency(va.estimatedResidualMonthly)}/mo",
                            valueColor = if (va.passes) ext.positive else ext.negative,
                            emphasize = true
                        )
                    }
                }
            }
        }

        LoanProgramType.DPA_HFA -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TDHCA / TSAHC / HFA Assistance Amount",
                    style = MaterialTheme.typography.titleSmall
                )
                SegmentedOptionRow(
                    options = listOf(2, 3, 4, 5),
                    selected = inputs.dpaPercent,
                    labelProvider = { "$it%" },
                    onSelect = { pct -> onUpdate { it.copy(dpaPercent = pct) } },
                    testTagPrefix = "dpa_percent"
                )
                SegmentedOptionRow(
                    options = DpaType.entries,
                    selected = inputs.dpaType,
                    labelProvider = { it.label },
                    onSelect = { type -> onUpdate { it.copy(dpaType = type) } },
                    testTagPrefix = "dpa_type"
                )
                SummaryBox(title = "DPA Assistance Applied") {
                    SummaryMetricRow(
                        label = "Total ${inputs.dpaPercent}% ${inputs.dpaType.label}",
                        value = Formatters.currency(activeLoan.dpaAssistanceAmount),
                        valueColor = ext.positive,
                        emphasize = true
                    )
                    SummaryMetricRow(
                        label = "Applied to Down Payment",
                        value = Formatters.currency(activeLoan.dpaAppliedToDown)
                    )
                    SummaryMetricRow(
                        label = "Applied to Closing Costs",
                        value = Formatters.currency(activeLoan.dpaAppliedToClosing)
                    )
                    SummaryMetricRow(
                        label = "DPA-Adjusted Cash to Close",
                        value = Formatters.currency(activeLoan.adjustedCashToClose),
                        emphasize = true
                    )
                }
            }
        }

        LoanProgramType.FHA_30_FIXED, LoanProgramType.FHA_5_1_ARM -> {
            val fhaCap = Formatters.parseDouble(inputs.fhaCountyLoanLimit)
            CurrencyTextField(
                label = "County FHA 1-Unit Loan Limit (Optional)",
                value = inputs.fhaCountyLoanLimit,
                onValueChange = { v -> onUpdate { it.copy(fhaCountyLoanLimit = sanitize(v, 0)) } },
                testTag = "fha_county_loan_limit",
                helperText = when {
                    fhaCap <= 0.0 -> "2026 floor $541,287, ceiling $1,249,125 — enter your county limit"
                    activeLoan.countyLoanLimitExceeded -> "Base loan exceeds county FHA cap (${Formatters.wholeCurrency(fhaCap)})"
                    else -> "PASS: Within county FHA cap (${Formatters.wholeCurrency(fhaCap)})"
                }
            )
            Text(
                text = "Includes 1.75% UFMIP financed (${Formatters.currency(activeLoan.upfrontFeeAmount)}) and annual MIP (0.55% under 5% down, 0.50% at ≥ 5% down). MIP ends after 11 years with 10%+ down.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentCompositionBar(loan: LoanComparisonResult) {
    val total = loan.totalMonthlyPitiMi.coerceAtLeast(1.0)
    val piFrac = (loan.monthlyPrincipalAndInterest / total).toFloat().coerceIn(0f, 1f)
    val taxFrac = (loan.monthlyPropertyTax / total).toFloat().coerceIn(0f, 1f)
    val insFrac = (loan.monthlyHomeInsurance / total).toFloat().coerceIn(0f, 1f)
    val otherFrac = ((loan.monthlyHoa + loan.monthlyMortgageInsurance) / total).toFloat().coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.2f)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (piFrac > 0.01f) {
                Box(Modifier.weight(piFrac).height(8.dp).background(Color(0xFFE9C46A)))
            }
            if (taxFrac > 0.01f) {
                Box(Modifier.weight(taxFrac).height(8.dp).background(Color(0xFF90E0C8)))
            }
            if (insFrac > 0.01f) {
                Box(Modifier.weight(insFrac).height(8.dp).background(Color(0xFFF4A261)))
            }
            if (otherFrac > 0.01f) {
                Box(Modifier.weight(otherFrac).height(8.dp).background(Color(0xFFDCEEE9)))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("■ P&I", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9C46A))
            Text("■ Tax", style = MaterialTheme.typography.labelSmall, color = Color(0xFF90E0C8))
            Text("■ Ins", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF4A261))
            Text("■ HOA/MI", style = MaterialTheme.typography.labelSmall, color = Color(0xFFDCEEE9))
        }
    }
}
