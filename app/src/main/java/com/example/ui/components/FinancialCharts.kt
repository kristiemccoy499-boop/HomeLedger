package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.Formatters
import com.example.model.AmortizationChartPoint
import com.example.model.EligibilityStatus
import com.example.model.LoanComparisonResult
import com.example.model.LoanProgramType
import com.example.ui.theme.HomeLedgerThemeTokens
import com.example.ui.theme.MonoFontFamily

/**
 * Glanceable side-by-side matrix comparing all 8 loan programs at once.
 * Tapping any row selects that loan program immediately.
 */
@Composable
fun AllLoansComparisonMatrix(
    loanResults: Map<LoanProgramType, LoanComparisonResult>,
    selectedProgram: LoanProgramType,
    standardCashToClose: Double,
    hasTargetHomePrice: Boolean,
    onSelectProgram: (LoanProgramType) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HomeLedgerThemeTokens.extended
    val maxPiti = loanResults.values.maxOfOrNull {
        if (hasTargetHomePrice) it.totalMonthlyPitiMi else it.maxAffordableMonthlyPiti
    }?.coerceAtLeast(1.0) ?: 1.0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("all_loans_comparison_matrix"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = if (hasTargetHomePrice) {
                        "ALL 8 LOANS AT A GLANCE — MAX APPROVAL & TARGET PITI (TAP ROW)"
                    } else {
                        "ALL 8 LOANS AT A GLANCE — LIKELY MAX APPROVAL & EST. PITI (TAP ROW)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                // Column Headers
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MatrixHeader("Program", 112.dp, TextAlign.Start)
                    MatrixHeader("Max Approval", 92.dp, TextAlign.End)
                    MatrixHeader(if (hasTargetHomePrice) "PITI / Mo" else "PITI @ Max", 92.dp, TextAlign.End)
                    MatrixHeader("Cash Close", 84.dp, TextAlign.End)
                    MatrixHeader("Back DTI", 70.dp, TextAlign.End)
                    MatrixHeader("5-Yr Cost", 86.dp, TextAlign.End)
                    MatrixHeader("Full Interest", 90.dp, TextAlign.End)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LoanProgramType.entries.forEach { prog ->
                    val res = loanResults[prog] ?: return@forEach
                    val isSelected = prog == selectedProgram
                    val rowCash = if (prog == LoanProgramType.DPA_HFA) res.adjustedCashToClose else standardCashToClose
                    val statusColor = when (res.eligibilityStatus) {
                        EligibilityStatus.PASS -> ext.positive
                        EligibilityStatus.BORDERLINE -> ext.warning
                        EligibilityStatus.OVER_LIMIT -> ext.negative
                    }
                    val displayedPiti = if (hasTargetHomePrice) res.totalMonthlyPitiMi else res.maxAffordableMonthlyPiti
                    val pitiFraction = (displayedPiti / maxPiti).toFloat().coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { onSelectProgram(prog) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("matrix_row_${prog.name.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier.width(112.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = prog.shortTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            MatrixCell(
                                text = Formatters.wholeCurrency(res.maxAffordableHomePrice),
                                width = 92.dp,
                                color = MaterialTheme.colorScheme.primary,
                                bold = true
                            )
                            MatrixCell(Formatters.currency(displayedPiti), 92.dp, bold = true)
                            MatrixCell(Formatters.wholeCurrency(rowCash), 84.dp)
                            MatrixCell(Formatters.percent(res.backEndDtiPct, 1), 70.dp, color = statusColor, bold = true)
                            MatrixCell(Formatters.wholeCurrency(res.fiveYearTotalOutOfPocket), 86.dp)
                            MatrixCell(Formatters.wholeCurrency(res.fullTermTotalInterest), 90.dp)
                        }
                        if (displayedPiti > 0.0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(626.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pitiFraction)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else statusColor.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun MatrixHeader(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun MatrixCell(
    text: String,
    width: androidx.compose.ui.unit.Dp,
    bold: Boolean = false,
    color: Color = Color.Unspecified
) {
    Text(
        text = text,
        fontFamily = MonoFontFamily,
        fontSize = 11.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = if (color != Color.Unspecified) color else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

/**
 * Dual-curve Compose Canvas chart visualizing Standard vs Accelerated Loan Balance
 * alongside Cumulative Interest Paid over the life of the mortgage.
 */
@Composable
fun AmortizationBalanceChart(
    points: List<AmortizationChartPoint>,
    hasExtraPrincipal: Boolean,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxDollar = points.maxOf {
        maxOf(it.standardBalance, it.acceleratedBalance, it.cumulativeInterest)
    }.coerceAtLeast(1.0)
    val maxYear = points.last().year.coerceAtLeast(1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("amortization_balance_chart"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "BALANCE & CUMULATIVE INTEREST CURVE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(
                    color = primaryColor,
                    label = if (hasExtraPrincipal) "Accelerated Bal." else "Loan Balance"
                )
                if (hasExtraPrincipal) {
                    ChartLegendItem(color = mutedColor, label = "Standard Bal. (dashed)")
                }
                ChartLegendItem(color = secondaryColor, label = "Cumul. Interest")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Y-axis labels
                Column(
                    modifier = Modifier
                        .width(50.dp)
                        .height(155.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(shortCompactCurrency(maxDollar), style = MaterialTheme.typography.labelSmall, color = mutedColor)
                    Text(shortCompactCurrency(maxDollar * 0.5), style = MaterialTheme.typography.labelSmall, color = mutedColor)
                    Text("$0", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(155.dp)
                        .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 6.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Horizontal grid lines (0%, 50%, 100%)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = h * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    fun xFor(year: Int): Float = (year.toFloat() / maxYear.toFloat()) * w
                    fun yFor(amount: Double): Float = h - ((amount / maxDollar).toFloat().coerceIn(0f, 1f) * h)

                    // Standard Balance dashed curve (shown when extra principal is active)
                    if (hasExtraPrincipal) {
                        val stdPath = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = xFor(pt.year)
                            val y = yFor(pt.standardBalance)
                            if (idx == 0) stdPath.moveTo(x, y) else stdPath.lineTo(x, y)
                        }
                        drawPath(
                            path = stdPath,
                            color = mutedColor.copy(alpha = 0.65f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    // Cumulative Interest Paid curve (Warm Brass)
                    val intPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(pt.year)
                        val y = yFor(pt.cumulativeInterest)
                        if (idx == 0) intPath.moveTo(x, y) else intPath.lineTo(x, y)
                    }
                    drawPath(
                        path = intPath,
                        color = secondaryColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Active / Accelerated Loan Balance curve (Forest Teal)
                    val accPath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(pt.year)
                        val y = yFor(pt.acceleratedBalance)
                        if (idx == 0) accPath.moveTo(x, y) else accPath.lineTo(x, y)
                    }
                    drawPath(
                        path = accPath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // X-axis year markers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Yr 0", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                Text("Yr ${maxYear / 2}", style = MaterialTheme.typography.labelSmall, color = mutedColor)
                Text("Yr $maxYear", style = MaterialTheme.typography.labelSmall, color = mutedColor)
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun shortCompactCurrency(amount: Double): String {
    return when {
        amount >= 1_000_000.0 -> String.format("$%.1fM", amount / 1_000_000.0)
        amount >= 1_000.0 -> String.format("$%.0fk", amount / 1_000.0)
        else -> Formatters.wholeCurrency(amount)
    }
}
