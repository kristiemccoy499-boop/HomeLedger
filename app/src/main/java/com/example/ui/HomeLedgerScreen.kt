package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.PersistentBottomSummaryBar
import com.example.ui.sections.Section1IncomeCard
import com.example.ui.sections.Section2BuyerStatusCard
import com.example.ui.sections.Section3TargetHomeCard
import com.example.ui.sections.Section4LoanEngineCard
import com.example.ui.sections.Section5BudgetCashflowCard
import com.example.ui.sections.Section6SavedScenariosCard
import com.example.ui.sections.Section7AmortizationCard
import com.example.viewmodel.HomeLedgerViewModel
import kotlinx.coroutines.launch

private val SectionTabs = listOf(
    "1. Income",
    "2. Sale",
    "3. Home",
    "4. Loans",
    "5. Budget",
    "6. Compare",
    "7. Payoff"
)

@Composable
fun HomeLedgerScreen(viewModel: HomeLedgerViewModel) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val savedScenarios by viewModel.savedScenarios.collectAsStateWithLifecycle()
    val onlineLookupState by viewModel.onlineLookupState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }

    val activeSectionIndex by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, SectionTabs.lastIndex)
        }
    }

    LaunchedEffect(feedback) {
        feedback?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearFeedback()
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset All Calculator Inputs?") },
            text = {
                Text("This clears all dollar amounts back to $0 and restores standard default market rates and rules. Your pinned comparison scenarios will remain saved.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetAllInputs()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset Inputs", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val activeLoan = snapshot.activeLoan

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HomeLedgerTopHeader(
                activeSectionIndex = activeSectionIndex,
                onSelectSection = { idx ->
                    coroutineScope.launch {
                        listState.animateScrollToItem(idx)
                    }
                },
                onResetClick = { showResetDialog = true }
            )
        },
        bottomBar = {
            PersistentBottomSummaryBar(
                activeLoanLabel = activeLoan?.program?.shortTitle ?: "Loan",
                monthlyPitiMi = activeLoan?.totalMonthlyPitiMi ?: 0.0,
                moneyLeftOverMonthly = snapshot.budget.moneyLeftOverMonthly
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("main_calculator_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Income, Co-Borrower, SS & Dependents
                item(key = "section_1") {
                    Section1IncomeCard(
                        inputs = snapshot.inputs,
                        summary = snapshot.income,
                        sanitize = viewModel::sanitizeDecimal,
                        onUpdate = viewModel::updateInputs
                    )
                }

                // Section 2: Buyer Status (First-Time vs Selling Current Home)
                item(key = "section_2") {
                    Section2BuyerStatusCard(
                        inputs = snapshot.inputs,
                        summary = snapshot.saleProceeds,
                        sanitize = viewModel::sanitizeDecimal,
                        onUpdate = viewModel::updateInputs,
                        onApplyProceedsToDown = viewModel::applyNetProceedsToDownPayment
                    )
                }

                // Section 3: Target Home, State Tax Picker, Online County Lookup, Homestead, Closing & Points
                item(key = "section_3") {
                    Section3TargetHomeCard(
                        inputs = snapshot.inputs,
                        summary = snapshot.homeClosing,
                        onlineLookupState = onlineLookupState,
                        sanitize = viewModel::sanitizeDecimal,
                        onUpdate = viewModel::updateInputs,
                        onSelectStateTaxRate = viewModel::selectStateTaxRate,
                        onRunOnlineLookup = viewModel::lookupLocalMarketOnline,
                        onApplyAllLookup = viewModel::applyAllLookupData,
                        onApplyLocalOnlyLookup = viewModel::applyLookupLocalTaxesAndLimits,
                        onApplyRatesOnlyLookup = viewModel::applyLookupMarketRates,
                        onAutoEstimateClosing = viewModel::autoEstimateItemizedClosingCosts,
                        onApplyParsedListingText = viewModel::applyParsedListingText
                    )
                }

                // Section 4: Multi-Loan Comparison Engine (All 8 Programs + FICO + Matrix)
                item(key = "section_4") {
                    if (activeLoan != null) {
                        Section4LoanEngineCard(
                            inputs = snapshot.inputs,
                            loanResults = snapshot.loanResults,
                            activeLoan = activeLoan,
                            standardCashToClose = snapshot.homeClosing.totalCashNeeded,
                            usdaAdjustedAnnualIncome = snapshot.income.usdaAdjustedAnnualIncome,
                            sanitize = viewModel::sanitizeDecimal,
                            onUpdate = viewModel::updateInputs,
                            onApplyFicoTier = viewModel::applyFicoTier,
                            onSetHomePriceToMaxAffordable = viewModel::applyMaxAffordableHomePrice
                        )
                    }
                }

                // Section 5: Rent vs Buy, Cost of Living, Maintenance & Cashflow Runway
                item(key = "section_5") {
                    Section5BudgetCashflowCard(
                        inputs = snapshot.inputs,
                        summary = snapshot.budget,
                        activePitiMi = activeLoan?.totalMonthlyPitiMi ?: 0.0,
                        sanitize = viewModel::sanitizeDecimal,
                        onUpdate = viewModel::updateInputs
                    )
                }

                // Section 6: Saved Scenarios Comparison (Room) + Text & PDF Export
                item(key = "section_6") {
                    Section6SavedScenariosCard(
                        inputs = snapshot.inputs,
                        savedScenarios = savedScenarios,
                        onLabelChange = { lbl -> viewModel.updateInputs { it.copy(scenarioLabelInput = lbl) } },
                        onPinCurrentScenario = viewModel::pinCurrentScenario,
                        onDeleteScenario = viewModel::deleteScenario,
                        onBuildShareText = viewModel::buildShareSummaryText,
                        onExportPdfUri = viewModel::exportPdfReportUri
                    )
                }

                // Section 7: Extra Principal Payoff Simulation & Amortization Schedule
                item(key = "section_7") {
                    Section7AmortizationCard(
                        inputs = snapshot.inputs,
                        amortization = snapshot.amortization,
                        activeLoanLabel = activeLoan?.program?.shortTitle ?: "Loan",
                        sanitize = viewModel::sanitizeDecimal,
                        onUpdate = viewModel::updateInputs
                    )
                }

                // Planning disclaimer footer
                item(key = "footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.disclaimer_footer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeLedgerTopHeader(
    activeSectionIndex: Int,
    onSelectSection: (Int) -> Unit,
    onResetClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HomeWork,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.offline_badge) + " • " + stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reset_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.reset_inputs),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Top-level scrollable Step Jump Navigation Pills
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(SectionTabs) { index, title ->
                    val selected = index == activeSectionIndex
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelectSection(index) }
                            .testTag("step_pill_${index + 1}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
