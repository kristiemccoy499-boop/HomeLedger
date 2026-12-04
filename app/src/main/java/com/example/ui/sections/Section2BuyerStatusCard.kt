package com.example.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.RealEstateAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.Formatters
import com.example.model.BuyerStatus
import com.example.model.CalculatorInputState
import com.example.model.SaleProceedsSummary
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.PercentTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens

@Composable
fun Section2BuyerStatusCard(
    inputs: CalculatorInputState,
    summary: SaleProceedsSummary,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit,
    onApplyProceedsToDown: () -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended

    SectionCard(
        stepNumber = "02",
        title = "Buyer Status & Home Sale",
        subtitle = "First-time buyer or rolling net equity from a current home",
        icon = Icons.Default.RealEstateAgent
    ) {
        SegmentedOptionRow(
            options = BuyerStatus.entries,
            selected = inputs.buyerStatus,
            labelProvider = { it.label },
            onSelect = { status -> onUpdate { it.copy(buyerStatus = status) } },
            testTagPrefix = "buyer_status"
        )

        AnimatedVisibility(visible = inputs.buyerStatus == BuyerStatus.SELLING_CURRENT) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CurrencyTextField(
                    label = "Current Home Sale Price",
                    value = inputs.currentSalePrice,
                    onValueChange = { v -> onUpdate { it.copy(currentSalePrice = sanitize(v, 0)) } },
                    testTag = "current_sale_price"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CurrencyTextField(
                        label = "Mortgage Payoff",
                        value = inputs.remainingMortgagePayoff,
                        onValueChange = { v -> onUpdate { it.copy(remainingMortgagePayoff = sanitize(v, 0)) } },
                        testTag = "remaining_mortgage_payoff",
                        modifier = Modifier.weight(1f)
                    )
                    PercentTextField(
                        label = "Selling Costs",
                        value = inputs.realtorSellingCostsPct,
                        onValueChange = { v -> onUpdate { it.copy(realtorSellingCostsPct = sanitize(v, 2)) } },
                        testTag = "realtor_selling_costs_pct",
                        helperText = Formatters.wholeCurrency(summary.sellingFees),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CurrencyTextField(
                        label = "Back / Prorated Taxes",
                        value = inputs.backPropertyTaxes,
                        onValueChange = { v -> onUpdate { it.copy(backPropertyTaxes = sanitize(v, 0)) } },
                        testTag = "back_property_taxes",
                        modifier = Modifier.weight(1f)
                    )
                    CurrencyTextField(
                        label = "Capital Gains Reserve",
                        value = inputs.capitalGainsSetAside,
                        onValueChange = { v -> onUpdate { it.copy(capitalGainsSetAside = sanitize(v, 0)) } },
                        testTag = "capital_gains_set_aside",
                        modifier = Modifier.weight(1f)
                    )
                }

                SummaryBox(title = "Estimated Net Sale Proceeds") {
                    SummaryMetricRow(
                        label = "Realtor & Closing Fees",
                        value = "-${Formatters.currency(summary.sellingFees)}"
                    )
                    SummaryMetricRow(
                        label = "Payoff + Taxes + Cap Gains",
                        value = "-${Formatters.currency(summary.mortgagePayoff + summary.backTaxes + summary.capitalGains)}"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryMetricRow(
                        label = "Net Sale Proceeds",
                        value = Formatters.currency(summary.netSaleProceeds),
                        valueColor = if (summary.netSaleProceeds >= 0.0) ext.positive else ext.negative,
                        emphasize = true
                    )
                }

                Button(
                    onClick = onApplyProceedsToDown,
                    enabled = summary.netSaleProceeds > 0.0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("apply_net_proceeds_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Apply 100% of Net Proceeds to Down Payment")
                }
            }
        }
    }
}
