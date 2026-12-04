package com.example.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.MarketLookupResult
import com.example.ai.OnlineLookupUiState
import com.example.engine.Formatters
import com.example.engine.StateTaxRates
import com.example.model.CalculatorInputState
import com.example.model.HomeClosingSummary
import com.example.ui.components.CurrencyTextField
import com.example.ui.components.DecimalTextField
import com.example.ui.components.OnlineMarketLookupCard
import com.example.ui.components.PercentTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SummaryBox
import com.example.ui.components.SummaryMetricRow
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun Section3TargetHomeCard(
    inputs: CalculatorInputState,
    summary: HomeClosingSummary,
    onlineLookupState: OnlineLookupUiState,
    sanitize: (String, Int) -> String,
    onUpdate: ((CalculatorInputState) -> CalculatorInputState) -> Unit,
    onSelectStateTaxRate: (String) -> Unit,
    onRunOnlineLookup: () -> Unit,
    onApplyAllLookup: (MarketLookupResult) -> Unit,
    onApplyLocalOnlyLookup: (MarketLookupResult) -> Unit,
    onApplyRatesOnlyLookup: (MarketLookupResult) -> Unit,
    onAutoEstimateClosing: () -> Unit,
    onApplyParsedListingText: () -> Unit
) {
    val ext = HomeLedgerThemeTokens.extended
    var pasteBoxExpanded by rememberSaveable { mutableStateOf(false) }
    var showStateDialog by rememberSaveable { mutableStateOf(false) }

    if (showStateDialog) {
        StateTaxPickerDialog(
            selectedCode = inputs.selectedStateCode,
            onDismiss = { showStateDialog = false },
            onSelectState = { code ->
                onSelectStateTaxRate(code)
                showStateDialog = false
            }
        )
    }

    SectionCard(
        stepNumber = "03",
        title = "Target Home, Escrow & Closing",
        subtitle = "State tax picker, homestead exemption, itemized closing & points",
        icon = Icons.Default.Home
    ) {
        // Listing Text Parser Sub-Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Listing Text Importer",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = { pasteBoxExpanded = !pasteBoxExpanded },
                    modifier = Modifier.testTag("toggle_paste_listing_text")
                ) {
                    Icon(
                        imageVector = if (pasteBoxExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (pasteBoxExpanded) "Hide Paste Listing Text" else "Paste Listing Text (Auto-Fill Price, HOA & Tax)")
                }

                AnimatedVisibility(visible = pasteBoxExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inputs.listingPasteText,
                            onValueChange = { txt -> onUpdate { it.copy(listingPasteText = txt) } },
                            label = { Text("Paste listing description or facts") },
                            placeholder = { Text("e.g. List Price: $285,000 • HOA: $45/mo • Annual taxes: $4,950") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("listing_paste_text_input")
                        )
                        Button(
                            onClick = onApplyParsedListingText,
                            enabled = inputs.listingPasteText.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("parse_listing_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Extract Price, HOA & Effective Tax %")
                        }
                    }
                }
            }
        }

        // Core Target Home Inputs
        CurrencyTextField(
            label = "Home Purchase Price",
            value = inputs.homePurchasePrice,
            onValueChange = { v -> onUpdate { it.copy(homePurchasePrice = sanitize(v, 0)) } },
            testTag = "home_purchase_price"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CurrencyTextField(
                label = "Cash Down Payment",
                value = inputs.cashDownPayment,
                onValueChange = { v -> onUpdate { it.copy(cashDownPayment = sanitize(v, 0)) } },
                testTag = "cash_down_payment",
                helperText = "${Formatters.percent(summary.downPaymentPct, 1)} down",
                modifier = Modifier.weight(1f)
            )
            CurrencyTextField(
                label = "Monthly HOA Dues",
                value = inputs.monthlyHoaDues,
                onValueChange = { v -> onUpdate { it.copy(monthlyHoaDues = sanitize(v, 2)) } },
                testTag = "monthly_hoa_dues",
                suffixText = "/mo",
                helperText = "Included in PITI",
                modifier = Modifier.weight(1f)
            )
        }

        // State Property Tax Picker + Homestead Exemption
        val stateEntry = StateTaxRates.entryForState(inputs.selectedStateCode)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showStateDialog = true }
                .testTag("state_tax_picker_button"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "State Tax Rate Preset",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (stateEntry != null) {
                                "${stateEntry.name} (${stateEntry.code}) — Avg ${Formatters.percent(stateEntry.effectiveRatePct, 2)}"
                            } else {
                                "Select US State"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Choose state tax preset"
                )
            }
        }

        // Optional Online County, Loan Limits & Live Market Rate Lookup
        OnlineMarketLookupCard(
            cityOrCounty = inputs.targetCityOrCounty,
            stateCode = inputs.selectedStateCode,
            householdSize = inputs.householdSize,
            ficoTier = inputs.selectedFicoTier,
            lookupState = onlineLookupState,
            onCityOrCountyChange = { txt -> onUpdate { it.copy(targetCityOrCounty = txt) } },
            onRunLookup = onRunOnlineLookup,
            onApplyAll = onApplyAllLookup,
            onApplyLocalOnly = onApplyLocalOnlyLookup,
            onApplyRatesOnly = onApplyRatesOnlyLookup
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PercentTextField(
                label = "Property Tax Rate",
                value = inputs.annualPropertyTaxRatePct,
                onValueChange = { v -> onUpdate { it.copy(annualPropertyTaxRatePct = sanitize(v, 2)) } },
                testTag = "annual_property_tax_rate",
                helperText = "${Formatters.currency(summary.monthlyPropertyTax)}/mo (${Formatters.wholeCurrency(summary.annualPropertyTax)}/yr)",
                modifier = Modifier.weight(1f)
            )
            PercentTextField(
                label = "Home Insurance Rate",
                value = inputs.annualHomeInsuranceRatePct,
                onValueChange = { v -> onUpdate { it.copy(annualHomeInsuranceRatePct = sanitize(v, 2)) } },
                testTag = "annual_home_insurance_rate",
                helperText = "${Formatters.currency(summary.monthlyHomeInsurance)}/mo (${Formatters.wholeCurrency(summary.annualHomeInsurance)}/yr)",
                modifier = Modifier.weight(1f)
            )
        }

        CurrencyTextField(
            label = "Homestead Tax Exemption (Optional)",
            value = inputs.homesteadExemptionAmount,
            onValueChange = { v -> onUpdate { it.copy(homesteadExemptionAmount = sanitize(v, 0)) } },
            testTag = "homestead_exemption_input",
            helperText = if (summary.homesteadExemption > 0.0) {
                "Taxable assessed value reduced to ${Formatters.wholeCurrency(summary.taxableHomeValue)}"
            } else {
                "Subtracted from home value before applying property tax rate (e.g., TX school exemption)"
            }
        )

        // Closing Costs Mode: Simple % vs Itemized Worksheet
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Buyer Closing Costs Mode",
                style = MaterialTheme.typography.titleSmall
            )
            SegmentedOptionRow(
                options = listOf(false, true),
                selected = inputs.itemizedClosingEnabled,
                labelProvider = { if (!it) "Simple %" else "Itemized Worksheet" },
                onSelect = { itemized -> onUpdate { it.copy(itemizedClosingEnabled = itemized) } },
                testTagPrefix = "closing_cost_mode"
            )

            if (!inputs.itemizedClosingEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PercentTextField(
                        label = "Buyer Closing Costs",
                        value = inputs.buyerClosingCostsPct,
                        onValueChange = { v -> onUpdate { it.copy(buyerClosingCostsPct = sanitize(v, 2)) } },
                        testTag = "buyer_closing_costs_pct",
                        helperText = Formatters.wholeCurrency(summary.grossClosingCosts),
                        modifier = Modifier.weight(1f)
                    )
                    CurrencyTextField(
                        label = "Seller Concessions",
                        value = inputs.sellerConcessions,
                        onValueChange = { v -> onUpdate { it.copy(sellerConcessions = sanitize(v, 0)) } },
                        testTag = "seller_concessions",
                        helperText = "Closing credit",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Loan Estimate Worksheet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = onAutoEstimateClosing,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("auto_estimate_closing_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Auto-Estimate")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CurrencyTextField(
                                label = "Lender / Origination",
                                value = inputs.closingLenderFees,
                                onValueChange = { v -> onUpdate { it.copy(closingLenderFees = sanitize(v, 0)) } },
                                testTag = "closing_lender_fees",
                                modifier = Modifier.weight(1f)
                            )
                            CurrencyTextField(
                                label = "Title & Appraisal",
                                value = inputs.closingTitleAppraisalFees,
                                onValueChange = { v -> onUpdate { it.copy(closingTitleAppraisalFees = sanitize(v, 0)) } },
                                testTag = "closing_title_appraisal",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CurrencyTextField(
                                label = "Prepaid Interest",
                                value = inputs.closingPrepaidInterest,
                                onValueChange = { v -> onUpdate { it.copy(closingPrepaidInterest = sanitize(v, 0)) } },
                                testTag = "closing_prepaid_interest",
                                modifier = Modifier.weight(1f)
                            )
                            CurrencyTextField(
                                label = "Initial Escrow Deposit",
                                value = inputs.closingInitialEscrow,
                                onValueChange = { v -> onUpdate { it.copy(closingInitialEscrow = sanitize(v, 0)) } },
                                testTag = "closing_initial_escrow",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CurrencyTextField(
                            label = "Seller Concessions / Closing Credits",
                            value = inputs.sellerConcessions,
                            onValueChange = { v -> onUpdate { it.copy(sellerConcessions = sanitize(v, 0)) } },
                            testTag = "seller_concessions",
                            helperText = "Itemized gross: ${Formatters.currency(summary.grossClosingCosts)} (${Formatters.percent(summary.effectiveClosingCostsPct, 2)})"
                        )
                    }
                }
            }
        }

        // Discount Points (0 to 3)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DecimalTextField(
                label = "Discount Points (0 to 3)",
                value = inputs.discountPoints,
                onValueChange = { v ->
                    val clean = sanitize(v, 2)
                    val num = clean.toDoubleOrNull()
                    val clamped = if (num != null && num > 3.0) "3" else clean
                    onUpdate { it.copy(discountPoints = clamped) }
                },
                testTag = "discount_points_input",
                suffixText = "pts",
                helperText = "1 pt = 1% base loan (${Formatters.currency(summary.discountPointsCost)}) • Lowers rate by ${Formatters.percent(summary.discountPointsRateReduction, 2)}"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("0", "0.5", "1", "2", "3").forEach { pt ->
                    val selected = Formatters.parseDouble(inputs.discountPoints) == pt.toDouble()
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(discountPoints = pt) } },
                        label = { Text("$pt pt") },
                        modifier = Modifier.testTag("points_chip_$pt")
                    )
                }
            }
        }

        // Live Escrow & Closing Cash Summary
        SummaryBox(title = "Closing Cash & Post-Closing Reserve") {
            SummaryMetricRow(
                label = "Down Payment",
                value = "${Formatters.currency(summary.cashDownPayment)} (${Formatters.percent(summary.downPaymentPct, 1)})"
            )
            SummaryMetricRow(
                label = "Base Loan Amount",
                value = Formatters.currency(summary.baseLoanAmount)
            )
            SummaryMetricRow(
                label = "Net Closing Costs",
                value = Formatters.currency(summary.netClosingCosts),
                sublabel = if (summary.itemizedClosingUsed) {
                    "Itemized worksheet + points − concessions (min $0)"
                } else {
                    "Gross closing + points − concessions (min $0)"
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SummaryMetricRow(
                label = "Total Cash Needed at Closing",
                value = Formatters.currency(summary.totalCashNeeded),
                emphasize = true
            )
            SummaryMetricRow(
                label = "Post-Closing Cash Reserve",
                value = Formatters.currency(summary.postClosingCashReserve),
                valueColor = if (summary.postClosingCashReserve >= 0.0) ext.positive else ext.negative,
                sublabel = "Existing savings + net proceeds − cash needed",
                emphasize = true
            )
        }
    }
}

@Composable
private fun StateTaxPickerDialog(
    selectedCode: String,
    onDismiss: () -> Unit,
    onSelectState: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = StateTaxRates.allStates.filter {
        query.isBlank() ||
            it.name.contains(query, ignoreCase = true) ||
            it.code.contains(query, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select State Tax Rate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search state (e.g. TX, Florida)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { it.code }) { entry ->
                        val isSelected = entry.code.equals(selectedCode, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectState(entry.code) }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${entry.code} — ${entry.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Formatters.percent(entry.effectiveRatePct, 2),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
