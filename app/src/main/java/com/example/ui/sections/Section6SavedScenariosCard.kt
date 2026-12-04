package com.example.ui.sections

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SavedScenarioEntity
import com.example.data.ScenarioRepository
import com.example.engine.Formatters
import com.example.model.CalculatorInputState
import com.example.ui.components.SectionCard
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

@Composable
fun Section6SavedScenariosCard(
    inputs: CalculatorInputState,
    savedScenarios: List<SavedScenarioEntity>,
    onLabelChange: (String) -> Unit,
    onPinCurrentScenario: () -> Unit,
    onDeleteScenario: (Long) -> Unit,
    onBuildShareText: () -> String,
    onExportPdfUri: (Context) -> Uri?
) {
    val context = LocalContext.current
    val ext = HomeLedgerThemeTokens.extended
    val canPinMore = savedScenarios.size < ScenarioRepository.MAX_PINNED_SCENARIOS

    SectionCard(
        stepNumber = "06",
        title = "Saved Scenarios Comparison",
        subtitle = "Pin up to 3 scenarios offline, share text, or export a formatted PDF",
        icon = Icons.Default.CompareArrows
    ) {
        OutlinedTextField(
            value = inputs.scenarioLabelInput,
            onValueChange = onLabelChange,
            label = { Text("Scenario Label (Optional)") },
            placeholder = { Text("e.g. Oak St — USDA Direct 1%") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scenario_label_input")
        )

        Button(
            onClick = onPinCurrentScenario,
            enabled = canPinMore,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pin_scenario_button")
        ) {
            Icon(
                imageVector = Icons.Default.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (canPinMore) "Pin Current Scenario (${savedScenarios.size}/3)" else "Max 3 Scenarios Pinned",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val shareText = onBuildShareText()
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "HomeLedger Mortgage Comparison")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Summary"))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("share_summary_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Share Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    val pdfUri = onExportPdfUri(context)
                    if (pdfUri != null) {
                        val pdfIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_SUBJECT, "HomeLedger Mortgage & Budget Report")
                            putExtra(Intent.EXTRA_STREAM, pdfUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(pdfIntent, "Export PDF Report"))
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("export_pdf_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Export PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (savedScenarios.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No Pinned Scenarios Yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Configure your home and loan above, then tap Pin Current Scenario to compare up to 3 options side-by-side offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .width(124.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    ) {
                        ComparisonHeaderCell("Metric", showDelete = false, onDelete = {})
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ComparisonMetricCell("Home Price", isLabel = true)
                        ComparisonMetricCell("Loan Type", isLabel = true)
                        ComparisonMetricCell("Cash to Close", isLabel = true)
                        ComparisonMetricCell("Monthly PITI", isLabel = true)
                        ComparisonMetricCell("Left Over / Mo", isLabel = true)
                        ComparisonMetricCell("Back-End DTI", isLabel = true)
                    }

                    savedScenarios.forEach { scenario ->
                        val leftColor = when {
                            scenario.moneyLeftOverMonthly < 0.0 -> ext.negative
                            scenario.moneyLeftOverMonthly < 400.0 -> ext.warning
                            else -> ext.positive
                        }
                        Column(modifier = Modifier.width(134.dp)) {
                            ComparisonHeaderCell(
                                title = scenario.label,
                                showDelete = true,
                                deleteTag = "delete_scenario_${scenario.id}",
                                onDelete = { onDeleteScenario(scenario.id) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ComparisonMetricCell(Formatters.wholeCurrency(scenario.homePrice))
                            ComparisonMetricCell(scenario.loanTypeName, mono = false)
                            ComparisonMetricCell(Formatters.wholeCurrency(scenario.cashToClose))
                            ComparisonMetricCell(Formatters.currency(scenario.monthlyPiti), bold = true)
                            ComparisonMetricCell(
                                Formatters.currency(scenario.moneyLeftOverMonthly),
                                color = leftColor,
                                bold = true
                            )
                            ComparisonMetricCell(Formatters.percent(scenario.backEndDtiPct, 1))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonHeaderCell(
    title: String,
    showDelete: Boolean,
    deleteTag: String = "",
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .testTag(deleteTag)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete scenario $title",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ComparisonMetricCell(
    text: String,
    isLabel: Boolean = false,
    mono: Boolean = true,
    bold: Boolean = false,
    color: Color = Color.Unspecified
) {
    val resolvedColor = if (color != Color.Unspecified) color
    else if (isLabel) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.onSurface

    Column {
        Text(
            text = text,
            style = if (isLabel) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            fontFamily = if (!isLabel && mono) MonoFontFamily else null,
            fontWeight = if (bold || isLabel) FontWeight.SemiBold else FontWeight.Normal,
            color = resolvedColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}
