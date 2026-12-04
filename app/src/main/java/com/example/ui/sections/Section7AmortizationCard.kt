package com.example.ui.sections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters
import com.example.model.AmortizationSummary
import com.example.model.AmortizationViewMode
import com.example.model.CalculatorInputState
import com.example.ui.components.AmortizationBalanceChart
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.KpiTile
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun Section7AmortizationCard(
    inputs: CalculatorInputState,
    amortization: AmortizationSummary,
    activeLoanLabel: String,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended
    val rows = if (inputs.amortizationViewMode == AmortizationViewMode.ANNUAL) {
        amortization.annualRows
    } else {
        amortization.monthlyRows
    }
    val hasExtraPrincipal = Formatters.parseDouble(inputs.extraMonthlyPrincipal) > 0.0

    SectionCard(
        stepNumber = "07",
        title = "Payoff Simulation & Amortization",
        subtitle = "Balance curve, PMI acceleration & full $activeLoanLabel schedule",
        icon = Icons.Default.Timeline
    ) {
        CurrencyTextField(
            label = "Extra Monthly Principal",
            value = inputs.extraMonthlyPrincipal,
            onValueChange = { v -> onUpdate { it.copy(extraMonthlyPrincipal = sanitize(v, 2)) } },
            testTag = "extra_monthly_principal",
            suffixText = "/mo",
            helperText = "Applied directly to principal balance each month"
        )

        SegmentedOptionRow(
            options = AmortizationViewMode.entries,
            selected = inputs.amortizationViewMode,
            labelProvider = { it.label },
            onSelect = { mode -> onUpdate { it.copy(amortizationViewMode = mode) } },
            testTagPrefix = "amortization_view_mode"
        )

        // Standard vs Accelerated Payoff Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTile(
                label = "Payoff Term",
                primaryValue = Formatters.monthsToYearsMonths(amortization.acceleratedTermMonths),
                secondaryValue = if (amortization.monthsSaved > 0) {
                    "${Formatters.monthsToYearsMonths(amortization.monthsSaved)} faster (vs ${Formatters.monthsToYearsMonths(amortization.standardTermMonths)})"
                } else {
                    "Standard ${Formatters.monthsToYearsMonths(amortization.standardTermMonths)}"
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                label = "Total Interest Saved",
                primaryValue = Formatters.wholeCurrency(amortization.totalInterestSaved),
                secondaryValue = "Standard: ${Formatters.wholeCurrency(amortization.standardTotalInterest)}",
                containerColor = ext.positiveContainer,
                contentColor = ext.onPositiveContainer,
                modifier = Modifier.weight(1f)
            )
        }

        // Visual Balance & Cumulative Interest Chart
        if (amortization.chartPoints.size >= 2) {
            AmortizationBalanceChart(
                points = amortization.chartPoints,
                hasExtraPrincipal = hasExtraPrincipal
            )
        }

        SummaryBox(title = "Final Payoff Summary") {
            SummaryMetricRow(
                label = "Total Interest Paid (Accelerated)",
                value = Formatters.currency(amortization.acceleratedTotalInterest)
            )
            SummaryMetricRow(
                label = "Final Total Payoff (Principal + Interest)",
                value = Formatters.currency(amortization.finalTotalPayoff),
                emphasize = true
            )
            amortization.pmiDropOff?.let { pmi ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SummaryMetricRow(
                    label = "PMI Auto Drop-Off (78% LTV)",
                    value = Formatters.monthsToYearsMonths(pmi.acceleratedDropOffMonth78Ltv),
                    sublabel = if (pmi.monthsFasterWithExtra > 0) {
                        "${pmi.monthsFasterWithExtra} mo earlier • Saves ${Formatters.wholeCurrency(pmi.pmiDollarsSaved)} in PMI"
                    } else {
                        "Est. total PMI paid: ${Formatters.wholeCurrency(pmi.standardTotalPmiPaid)}"
                    },
                    valueColor = if (pmi.monthsFasterWithExtra > 0) ext.positive else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Scrollable Amortization Table
        if (rows.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "Enter a target home purchase price in Step 3 to generate the payoff chart and amortization schedule.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
                            .padding(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        TableHeaderCell("Per.", Modifier.weight(0.75f), TextAlign.Start)
                        TableHeaderCell("P&I", Modifier.weight(1.05f), TextAlign.End)
                        TableHeaderCell("Extra", Modifier.weight(0.95f), TextAlign.End)
                        TableHeaderCell("Interest", Modifier.weight(1.05f), TextAlign.End)
                        TableHeaderCell("Balance", Modifier.weight(1.25f), TextAlign.End)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("amortization_schedule_table")
                        ) {
                            itemsIndexed(
                                items = rows,
                                key = { _, row -> "${inputs.amortizationViewMode.name}_${row.periodNumber}" }
                            ) { idx, row ->
                                val rowBg = if (idx % 2 == 1) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                ) {
                                    TableDataCell(row.periodLabel, Modifier.weight(0.75f), TextAlign.Start, bold = true)
                                    TableDataCell(Formatters.wholeCurrency(row.principalAndInterest), Modifier.weight(1.05f), TextAlign.End)
                                    TableDataCell(Formatters.wholeCurrency(row.extraPrincipal), Modifier.weight(0.95f), TextAlign.End)
                                    TableDataCell(Formatters.wholeCurrency(row.interestPaid), Modifier.weight(1.05f), TextAlign.End)
                                    TableDataCell(Formatters.wholeCurrency(row.endingBalance), Modifier.weight(1.25f), TextAlign.End, bold = true)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier, align: TextAlign) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        textAlign = align,
        modifier = modifier
    )
}

@Composable
private fun TableDataCell(
    text: String,
    modifier: Modifier,
    align: TextAlign,
    bold: Boolean = false
) {
    Text(
        text = text,
        fontFamily = MonoFontFamily,
        fontSize = 11.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 1,
        modifier = modifier
    )
}
