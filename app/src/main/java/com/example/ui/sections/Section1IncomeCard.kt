package com.example.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.Formatters
import com.example.model.CalculatorInputState
import com.example.model.IncomeMode
import com.example.model.IncomeSummary
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.KpiTile
import com.example.ui.components.PercentTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.StepperRow
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens

@Composable
fun Section1IncomeCard(
    inputs: CalculatorInputState,
    summary: IncomeSummary,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended

    SectionCard(
        stepNumber = "01",
        title = "Household Income & Dependents",
        subtitle = "Wages, non-taxable Social Security gross-up, taxes & debts",
        icon = Icons.Default.AccountBalanceWallet
    ) {
        // Primary Borrower Mode
        Text(
            text = "Primary Borrower Income Mode",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        SegmentedOptionRow(
            options = IncomeMode.entries,
            selected = inputs.primaryIncomeMode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdate { it.copy(primaryIncomeMode = mode) } },
            testTagPrefix = "primary_income_mode"
        )

        when (inputs.primaryIncomeMode) {
            IncomeMode.HOURLY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CurrencyTextField(
                        label = "Hourly Rate",
                        value = inputs.primaryHourlyRate,
                        onValueChange = { v -> onUpdate { it.copy(primaryHourlyRate = sanitize(v, 2)) } },
                        testTag = "primary_hourly_rate",
                        suffixText = "/hr",
                        modifier = Modifier.weight(1.1f)
                    )
                    DecimalTextField(
                        label = "Hours / Wk",
                        value = inputs.primaryHoursPerWeek,
                        onValueChange = { v -> onUpdate { it.copy(primaryHoursPerWeek = sanitize(v, 1)) } },
                        testTag = "primary_hours_week",
                        suffixText = "hrs",
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            IncomeMode.MONTHLY -> {
                CurrencyTextField(
                    label = "Primary Gross Monthly Pay",
                    value = inputs.primaryMonthlyPay,
                    onValueChange = { v -> onUpdate { it.copy(primaryMonthlyPay = sanitize(v, 2)) } },
                    testTag = "primary_monthly_pay",
                    suffixText = "/mo"
                )
            }
            IncomeMode.SOCIAL_SECURITY -> {
                CurrencyTextField(
                    label = "Primary Non-Taxable Social Security",
                    value = inputs.primarySocialSecurity,
                    onValueChange = { v -> onUpdate { it.copy(primarySocialSecurity = sanitize(v, 2)) } },
                    testTag = "primary_ss_benefit",
                    suffixText = "/mo",
                    helperText = "0% tax withheld; +25% USDA/Conv/VA & +15% FHA/DPA DTI gross-up"
                )
            }
        }

        // Co-Borrower Toggle
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Add Co-Borrower / Dual Income",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mix taxed wages and untaxed Social Security independently",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = inputs.coBorrowerEnabled,
                        onCheckedChange = { checked -> onUpdate { it.copy(coBorrowerEnabled = checked) } },
                        modifier = Modifier.testTag("co_borrower_toggle")
                    )
                }

                AnimatedVisibility(visible = inputs.coBorrowerEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SegmentedOptionRow(
                            options = IncomeMode.entries,
                            selected = inputs.coIncomeMode,
                            labelProvider = { it.label },
                            onSelect = { mode -> onUpdate { it.copy(coIncomeMode = mode) } },
                            testTagPrefix = "co_income_mode"
                        )
                        when (inputs.coIncomeMode) {
                            IncomeMode.HOURLY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CurrencyTextField(
                                        label = "Co-Borrower Rate",
                                        value = inputs.coHourlyRate,
                                        onValueChange = { v -> onUpdate { it.copy(coHourlyRate = sanitize(v, 2)) } },
                                        testTag = "co_hourly_rate",
                                        suffixText = "/hr",
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    DecimalTextField(
                                        label = "Hours / Wk",
                                        value = inputs.coHoursPerWeek,
                                        onValueChange = { v -> onUpdate { it.copy(coHoursPerWeek = sanitize(v, 1)) } },
                                        testTag = "co_hours_week",
                                        suffixText = "hrs",
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            }
                            IncomeMode.MONTHLY -> {
                                CurrencyTextField(
                                    label = "Co-Borrower Gross Monthly Pay",
                                    value = inputs.coMonthlyPay,
                                    onValueChange = { v -> onUpdate { it.copy(coMonthlyPay = sanitize(v, 2)) } },
                                    testTag = "co_monthly_pay",
                                    suffixText = "/mo"
                                )
                            }
                            IncomeMode.SOCIAL_SECURITY -> {
                                CurrencyTextField(
                                    label = "Co-Borrower Non-Taxable SS",
                                    value = inputs.coSocialSecurity,
                                    onValueChange = { v -> onUpdate { it.copy(coSocialSecurity = sanitize(v, 2)) } },
                                    testTag = "co_ss_benefit",
                                    suffixText = "/mo",
                                    helperText = "0% tax withheld; lender gross-up applies for DTI only"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Household Size & Dependents
        StepperRow(
            label = "Household Size",
            subtitle = "Total people living in the home",
            value = inputs.householdSize,
            minValue = 1,
            maxValue = 12,
            onValueChange = { sz ->
                onUpdate {
                    it.copy(
                        householdSize = sz,
                        dependentsUnder18 = it.dependentsUnder18.coerceAtMost((sz - 1).coerceAtLeast(0))
                    )
                }
            },
            testTagPrefix = "household_size"
        )
        StepperRow(
            label = "Dependents Under 18",
            subtitle = "Auto-deducts $480/yr ($40/mo) each for USDA Adjusted Income",
            value = inputs.dependentsUnder18,
            minValue = 0,
            maxValue = 10,
            onValueChange = { dep ->
                onUpdate {
                    it.copy(
                        dependentsUnder18 = dep,
                        householdSize = maxOf(it.householdSize, dep + 1)
                    )
                }
            },
            testTagPrefix = "dependents_under_18"
        )

        // Taxes, Deductions, Debts, Savings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PercentTextField(
                label = "Wage Tax Withholding",
                value = inputs.taxWithholdingPct,
                onValueChange = { v -> onUpdate { it.copy(taxWithholdingPct = sanitize(v, 2)) } },
                testTag = "tax_withholding_pct",
                helperText = "0% on SS portion",
                modifier = Modifier.weight(1f)
            )
            CurrencyTextField(
                label = "Medicare / Benefits",
                value = inputs.medicareBenefitDeductions,
                onValueChange = { v -> onUpdate { it.copy(medicareBenefitDeductions = sanitize(v, 2)) } },
                testTag = "medicare_deductions",
                suffixText = "/mo",
                helperText = "Net cashflow only",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyTextField(
                label = "Existing Monthly Debts",
                value = inputs.existingMonthlyDebts,
                onValueChange = { v -> onUpdate { it.copy(existingMonthlyDebts = sanitize(v, 2)) } },
                testTag = "existing_monthly_debts",
                suffixText = "/mo",
                helperText = "Auto, cards, student",
                modifier = Modifier.weight(1f)
            )
            CurrencyTextField(
                label = "Existing Cash Savings",
                value = inputs.existingCashSavings,
                onValueChange = { v -> onUpdate { it.copy(existingCashSavings = sanitize(v, 0)) } },
                testTag = "existing_cash_savings",
                helperText = "Available funds",
                modifier = Modifier.weight(1f)
            )
        }

        // Live Income Summary
        SummaryBox(title = "Live Income & Qualifying Summary") {
            SummaryMetricRow(
                label = "Combined Actual Income",
                value = "${Formatters.currency(summary.combinedActualMonthly)}/mo",
                sublabel = "${Formatters.wholeCurrency(summary.combinedActualAnnual)} / year actual",
                emphasize = true
            )
            SummaryMetricRow(
                label = "Qualifying Income (+25% SS)",
                value = "${Formatters.currency(summary.qualifyingMonthlyUsdaConvVa)}/mo",
                sublabel = "Used for USDA, Conventional & VA DTI"
            )
            if (summary.nonTaxableMonthlySs > 0.0) {
                SummaryMetricRow(
                    label = "Qualifying Income (+15% SS)",
                    value = "${Formatters.currency(summary.qualifyingMonthlyFhaDpa)}/mo",
                    sublabel = "Used for FHA & DPA DTI ratios"
                )
            }
            SummaryMetricRow(
                label = "USDA Adjusted Annual Income",
                value = Formatters.wholeCurrency(summary.usdaAdjustedAnnualIncome),
                sublabel = if (inputs.dependentsUnder18 > 0) {
                    "Actual less ${Formatters.wholeCurrency(summary.dependentDeductionAnnual)} (${inputs.dependentsUnder18} dep.)"
                } else {
                    "Non-grossed-up basis for 24% USDA subsidy floor"
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile(
                    label = "Net Take-Home Cashflow",
                    primaryValue = "${Formatters.currency(summary.netTakeHomeMonthly)}/mo",
                    secondaryValue = "After ${Formatters.currency(summary.monthlyTaxWithheld)} tax",
                    containerColor = ext.positiveContainer,
                    contentColor = ext.onPositiveContainer,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "USDA Effective Max PITI",
                    primaryValue = "${Formatters.currency(summary.usdaEffectiveMaxPiti)}/mo",
                    secondaryValue = "min(29% FE, 41% BE−debts)",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
