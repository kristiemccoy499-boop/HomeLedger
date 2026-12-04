package com.example.ui.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters
import com.example.model.BudgetCashflowSummary
import com.example.model.CalculatorInputState
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.KpiTile
import com.example.ui.components.PercentTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun Section5BudgetCashflowCard(
    inputs: CalculatorInputState,
    summary: BudgetCashflowSummary,
    activePitiMi: Double,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended

    SectionCard(
        stepNumber = "05",
        title = "Rent vs. Buy & Household Budget",
        subtitle = "Monthly living costs, maintenance reserve, savings rate & runway",
        icon = Icons.Default.PieChart
    ) {
        CurrencyTextField(
            label = "Current Monthly Rent / Housing",
            value = inputs.currentMonthlyRent,
            onValueChange = { v -> onUpdate { it.copy(currentMonthlyRent = sanitize(v, 2)) } },
            testTag = "current_monthly_rent",
            suffixText = "/mo"
        )

        // Maintenance Reserve % with 0.5%-1.0% rule helper
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PercentTextField(
                label = "Home Maintenance Reserve (Annual %)",
                value = inputs.maintenanceReservePct,
                onValueChange = { v -> onUpdate { it.copy(maintenanceReservePct = sanitize(v, 2)) } },
                testTag = "maintenance_reserve_pct",
                helperText = "Rule of thumb: 0.5%–1.0%/yr • Current reserve: ${Formatters.currency(summary.monthlyMaintenanceReserve)}/mo"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0.0" to "0%", "0.5" to "0.5%", "1.0" to "1.0%").forEach { (valStr, label) ->
                    val selected = Formatters.parseDouble(inputs.maintenanceReservePct) == valStr.toDouble()
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(maintenanceReservePct = valStr) } },
                        label = { Text(label) },
                        modifier = Modifier.testTag("maint_chip_$valStr")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyTextField(
                label = "Groceries & Household",
                value = inputs.groceriesHousehold,
                onValueChange = { v -> onUpdate { it.copy(groceriesHousehold = sanitize(v, 2)) } },
                testTag = "groceries_household",
                suffixText = "/mo",
                modifier = Modifier.weight(1f)
            )
            CurrencyTextField(
                label = "Utilities & Internet",
                value = inputs.utilitiesInternet,
                onValueChange = { v -> onUpdate { it.copy(utilitiesInternet = sanitize(v, 2)) } },
                testTag = "utilities_internet",
                suffixText = "/mo",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyTextField(
                label = "Gas & Auto Insurance",
                value = inputs.gasAutoInsurance,
                onValueChange = { v -> onUpdate { it.copy(gasAutoInsurance = sanitize(v, 2)) } },
                testTag = "gas_auto_insurance",
                suffixText = "/mo",
                modifier = Modifier.weight(1f)
            )
            CurrencyTextField(
                label = "Healthcare / Phone / Subs",
                value = inputs.healthcarePhoneSubs,
                onValueChange = { v -> onUpdate { it.copy(healthcarePhoneSubs = sanitize(v, 2)) } },
                testTag = "healthcare_phone_subs",
                suffixText = "/mo",
                modifier = Modifier.weight(1f)
            )
        }

        CurrencyTextField(
            label = "\"Other\" Unnamed Expenses",
            value = inputs.otherUnnamedExpenses,
            onValueChange = { v -> onUpdate { it.copy(otherUnnamedExpenses = sanitize(v, 2)) } },
            testTag = "other_unnamed_expenses",
            suffixText = "/mo",
            helperText = "Dining out, personal care, pets, gifts & unplanned items"
        )

        // Toggle: Deduct Extra Monthly Principal from Monthly Budget
        val extraPrincipalAmt = Formatters.parseDouble(inputs.extraMonthlyPrincipal)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Deduct Extra Monthly Principal from Budget",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (extraPrincipalAmt > 0.0) {
                            "Includes ${Formatters.currency(extraPrincipalAmt)}/mo from Section 7 in monthly outflow"
                        } else {
                            "Optional — applies when Extra Monthly Principal > $0 in Step 7"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = inputs.deductExtraPrincipalFromBudget,
                    onCheckedChange = { checked -> onUpdate { it.copy(deductExtraPrincipalFromBudget = checked) } },
                    modifier = Modifier.testTag("deduct_extra_principal_switch")
                )
            }
        }

        // Rent vs. Buy Monthly Difference
        SummaryBox(title = "Rent vs. Buy Comparison") {
            SummaryMetricRow(
                label = "Active New PITI + MI",
                value = "${Formatters.currency(activePitiMi)}/mo"
            )
            SummaryMetricRow(
                label = "Current Monthly Rent",
                value = "${Formatters.currency(summary.currentMonthlyRent)}/mo"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SummaryMetricRow(
                label = "Rent vs. Buy Monthly Difference",
                value = "${Formatters.signedCurrency(summary.rentVsBuyDiff)}/mo",
                valueColor = if (summary.rentVsBuyDiff <= 0.0) ext.positive else MaterialTheme.colorScheme.onSurface,
                sublabel = if (summary.rentVsBuyDiff > 0.0) "New PITI is higher than current rent"
                else if (summary.rentVsBuyDiff < 0.0) "New PITI saves vs. current rent"
                else "Matches current housing cost",
                emphasize = true
            )
        }

        // Money Left Over Each Month Banner
        val (bannerBg, bannerFg, bannerAccent, cushionLabel) = when {
            summary.moneyLeftOverMonthly < 0.0 -> Quadruple(
                ext.negativeContainer, ext.onNegativeContainer, ext.negative,
                "Negative monthly cashflow — reduce housing or living costs"
            )
            summary.moneyLeftOverMonthly < 400.0 -> Quadruple(
                ext.warningContainer, ext.onWarningContainer, ext.warning,
                "Tight monthly cushion (under $400/mo buffer)"
            )
            else -> Quadruple(
                ext.positiveContainer, ext.onPositiveContainer, ext.positive,
                "Healthy positive monthly surplus after all baseline expenses"
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("money_left_over_banner"),
            shape = RoundedCornerShape(14.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "ESTIMATED MONEY LEFT OVER EACH MONTH",
                    style = MaterialTheme.typography.labelSmall,
                    color = bannerAccent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.currency(summary.moneyLeftOverMonthly),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = bannerFg
                )
                Text(
                    text = cushionLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = bannerFg.copy(alpha = 0.88f)
                )
                Text(
                    text = "Total Baseline Outflow: ${Formatters.currency(summary.totalMonthlyBaselineExpenses)}/mo",
                    style = MaterialTheme.typography.labelSmall,
                    color = bannerFg.copy(alpha = 0.75f)
                )
            }
        }

        // Two KPI Cards: Savings Rate & Emergency Fund Runway
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTile(
                label = "Savings Rate",
                primaryValue = "${Formatters.percent(summary.savingsRateOfNetPct, 1)} net",
                secondaryValue = "${Formatters.percent(summary.savingsRateOfGrossPct, 1)} of gross income",
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_savings_rate")
            )
            KpiTile(
                label = "Emergency Runway",
                primaryValue = Formatters.runwayMonths(summary.emergencyFundRunwayMonths),
                secondaryValue = "Reserves: ${Formatters.wholeCurrency(summary.effectivePostClosingReserve)}",
                containerColor = if (summary.emergencyFundRunwayMonths >= 3.0) ext.positiveContainer else ext.warningContainer,
                contentColor = if (summary.emergencyFundRunwayMonths >= 3.0) ext.onPositiveContainer else ext.onWarningContainer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_emergency_runway")
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
