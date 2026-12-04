package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.MarketLookupResult
import com.example.ai.OnlineLookupUiState
import com.example.engine.Formatters
import com.example.model.FicoTier
import com.example.ui.theme.HomeLedgerThemeTokens

@Composable
fun OnlineMarketLookupCard(
    cityOrCounty: String,
    stateCode: String,
    householdSize: Int,
    ficoTier: FicoTier,
    lookupState: OnlineLookupUiState,
    onCityOrCountyChange: (String) -> Unit,
    onRunLookup: () -> Unit,
    onApplyAll: (MarketLookupResult) -> Unit,
    onApplyLocalOnly: (MarketLookupResult) -> Unit,
    onApplyRatesOnly: (MarketLookupResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HomeLedgerThemeTokens.extended

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Optional Online County & Market Lookup",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pull local property tax %, insurance %, USDA/FHA/Conforming county limits & current rates for $stateCode (${ficoTier.label} FICO, household of $householdSize).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = cityOrCounty,
                onValueChange = onCityOrCountyChange,
                label = { Text("Target City or County in $stateCode (Optional)") },
                placeholder = { Text("e.g. Travis County, Boise, Wake County") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LocationCity,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                supportingText = {
                    Text("Privacy: Only sends city/county, state, household size & FICO tier. Your income & debts stay on-device.")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_city_county_input")
            )

            Button(
                onClick = onRunLookup,
                enabled = lookupState !is OnlineLookupUiState.Loading,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("online_market_lookup_button")
            ) {
                if (lookupState is OnlineLookupUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Looking Up County & Market Data...")
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Lookup County Taxes, Limits & Live Rates")
                }
            }

            when (lookupState) {
                OnlineLookupUiState.Idle -> Unit

                OnlineLookupUiState.Loading -> {
                    Text(
                        text = "Fetching local tax rate, homestead rules, USDA/FHA/Conforming limits, and market rates...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is OnlineLookupUiState.Error -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_lookup_error_banner"),
                        shape = RoundedCornerShape(10.dp),
                        color = ext.negativeContainer,
                        border = BorderStroke(1.dp, ext.negative.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = ext.negative,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Online Lookup Unavailable",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.onNegativeContainer
                                )
                                Text(
                                    text = lookupState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onNegativeContainer
                                )
                                Text(
                                    text = "All calculator features continue working offline with your state preset and editable rates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.onNegativeContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                is OnlineLookupUiState.Success -> {
                    val r = lookupState.result
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_lookup_result_card"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.positive.copy(alpha = 0.45f))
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
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = ext.positive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = r.resolvedLocationLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = r.dataAsOfNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            SummaryMetricRow(
                                label = "Est. Effective Property Tax Rate",
                                value = Formatters.percent(r.effectivePropertyTaxRatePct, 2),
                                emphasize = true
                            )
                            SummaryMetricRow(
                                label = "Est. Home Insurance Rate",
                                value = Formatters.percent(r.typicalHomeInsuranceRatePct, 2)
                            )
                            SummaryMetricRow(
                                label = "Homestead Exemption",
                                value = Formatters.wholeCurrency(r.homesteadExemptionDollars),
                                sublabel = r.homesteadExemptionNote.ifBlank { null }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            SummaryMetricRow(
                                label = "USDA Direct Limit (80% AMI)",
                                value = "${Formatters.wholeCurrency(r.usdaDirectIncomeLimit80Ami)}/yr",
                                sublabel = if (r.usdaDirectVeryLowLimit50Ami > 0.0) {
                                    "50% Very-Low AMI: ${Formatters.wholeCurrency(r.usdaDirectVeryLowLimit50Ami)}/yr"
                                } else null
                            )
                            SummaryMetricRow(
                                label = "USDA Guaranteed Limit (115% AMI)",
                                value = "${Formatters.wholeCurrency(r.usdaGuaranteedIncomeLimit115Ami)}/yr"
                            )
                            SummaryMetricRow(
                                label = "FHA County 1-Unit Loan Cap",
                                value = Formatters.wholeCurrency(r.fhaCountyLoanLimit)
                            )
                            SummaryMetricRow(
                                label = "Conforming 1-Unit Loan Cap",
                                value = Formatters.wholeCurrency(r.conformingCountyLoanLimit)
                            )

                            if (r.usdaRuralEligibilityNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier
                                                .padding(top = 1.dp)
                                                .size(14.dp)
                                        )
                                        Text(
                                            text = "USDA Map Note: ${r.usdaRuralEligibilityNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = "Current Market Rate Estimates (${ficoTier.label} FICO)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SummaryMetricRow(
                                label = "USDA Direct / Guaranteed",
                                value = "${Formatters.percent(r.marketRates.usdaDirectRatePct, 3)} / ${Formatters.percent(r.marketRates.usdaGuaranteedRatePct, 3)}"
                            )
                            SummaryMetricRow(
                                label = "FHA 30-Yr / 5/1 ARM",
                                value = "${Formatters.percent(r.marketRates.fha30RatePct, 3)} / ${Formatters.percent(r.marketRates.fhaArmRatePct, 3)}"
                            )
                            SummaryMetricRow(
                                label = "Conv 30-Yr / 15-Yr",
                                value = "${Formatters.percent(r.marketRates.conv30RatePct, 3)} / ${Formatters.percent(r.marketRates.conv15RatePct, 3)}"
                            )
                            SummaryMetricRow(
                                label = "VA / DPA-HFA",
                                value = "${Formatters.percent(r.marketRates.vaRatePct, 3)} / ${Formatters.percent(r.marketRates.dpaRatePct, 3)}"
                            )

                            Spacer(Modifier.size(2.dp))

                            Button(
                                onClick = { onApplyAll(r) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_all_lookup_button")
                            ) {
                                Text("Apply Local Taxes, Limits & Live Rates")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onApplyLocalOnly(r) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("apply_local_only_button")
                                ) {
                                    Text("Taxes & Limits Only")
                                }
                                OutlinedButton(
                                    onClick = { onApplyRatesOnly(r) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("apply_rates_only_button")
                                ) {
                                    Text("Live Rates Only")
                                }
                            }

                            Text(
                                text = r.accuracyCaveat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
