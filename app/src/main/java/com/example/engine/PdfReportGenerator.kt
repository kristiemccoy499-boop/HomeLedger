package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.SavedScenarioEntity
import com.example.model.CalculatorSnapshot
import com.example.model.FicoTier
import com.example.model.LoanProgramType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a crisp 2-page offline PDF report using Android's native PdfDocument API
 * and exposes it via FileProvider with zero storage permissions required.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 612  // 8.5 in at 72 dpi
    private const val PAGE_HEIGHT = 792 // 11 in at 72 dpi
    private const val MARGIN = 36f

    fun generatePdfUri(
        context: Context,
        snapshot: CalculatorSnapshot,
        savedScenarios: List<SavedScenarioEntity>
    ): Uri {
        val doc = PdfDocument()
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

        val tealColor = Color.rgb(14, 77, 69)
        val inkColor = Color.rgb(19, 29, 27)
        val mutedColor = Color.rgb(75, 91, 88)
        val cardBgColor = Color.rgb(244, 246, 245)
        val lineColor = Color.rgb(207, 218, 215)
        val positiveColor = Color.rgb(20, 116, 70)
        val negativeColor = Color.rgb(185, 41, 41)

        val headerBgPaint = Paint().apply { color = tealColor; style = Paint.Style.FILL }
        val cardBgPaint = Paint().apply { color = cardBgColor; style = Paint.Style.FILL }
        val dividerPaint = Paint().apply { color = lineColor; strokeWidth = 1f }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealColor
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tealColor
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8.5f
        }

        // ---------------- PAGE 1: Executive Summary ----------------
        val page1 = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val c1 = page1.canvas
        var y = 0f

        // Header banner
        c1.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, headerBgPaint)
        c1.drawText("HomeLedger — Mortgage & Budget Summary", MARGIN, 36f, titlePaint)
        c1.drawText("Generated offline on $dateStr • Planning Estimates Only", MARGIN, 56f, subtitlePaint)
        y = 98f

        val activeLoan = snapshot.activeLoan
        val cashToClose = if (activeLoan?.program == LoanProgramType.DPA_HFA) {
            activeLoan.adjustedCashToClose
        } else {
            snapshot.homeClosing.totalCashNeeded
        }

        // Section 1: Income Summary
        y = drawKeyValueBlock(
            canvas = c1,
            startY = y,
            title = "1. HOUSEHOLD INCOME & QUALIFYING",
            rows = listOf(
                "Combined Actual Monthly / Annual" to "${Formatters.currency(snapshot.income.combinedActualMonthly)}/mo (${Formatters.wholeCurrency(snapshot.income.combinedActualAnnual)}/yr)",
                "Qualifying Income (USDA / Conv / VA)" to "${Formatters.currency(snapshot.income.qualifyingMonthlyUsdaConvVa)}/mo",
                "Qualifying Income (FHA / DPA)" to "${Formatters.currency(snapshot.income.qualifyingMonthlyFhaDpa)}/mo",
                "USDA Adjusted Annual Income" to Formatters.wholeCurrency(snapshot.income.usdaAdjustedAnnualIncome),
                "Net Take-Home Cashflow" to "${Formatters.currency(snapshot.income.netTakeHomeMonthly)}/mo",
                "USDA Effective Max PITI (29%/41%)" to "${Formatters.currency(snapshot.income.usdaEffectiveMaxPiti)}/mo"
            ),
            cardBgPaint = cardBgPaint,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            dividerPaint = dividerPaint
        )

        // Section 2: Target Home & Closing
        val locationLabel = listOf(snapshot.inputs.targetCityOrCounty.trim(), snapshot.inputs.selectedStateCode)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        y = drawKeyValueBlock(
            canvas = c1,
            startY = y + 12f,
            title = "2. TARGET HOME, ESCROW & CLOSING CASH",
            rows = listOf(
                "Target Location" to locationLabel.ifBlank { "US Default" },
                "Home Purchase Price" to Formatters.currency(snapshot.homeClosing.homePrice),
                "Cash Down Payment" to "${Formatters.currency(snapshot.homeClosing.cashDownPayment)} (${Formatters.percent(snapshot.homeClosing.downPaymentPct, 1)})",
                "Homestead Tax Exemption" to Formatters.wholeCurrency(snapshot.homeClosing.homesteadExemption),
                "Net Closing Costs (incl. Points − Credits)" to Formatters.currency(snapshot.homeClosing.netClosingCosts),
                "Total Cash Needed at Closing" to Formatters.currency(cashToClose),
                "Remaining Post-Closing Cash Reserve" to Formatters.currency(snapshot.budget.effectivePostClosingReserve)
            ),
            cardBgPaint = cardBgPaint,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            dividerPaint = dividerPaint
        )

        // Section 3: Active Loan Breakdown
        if (activeLoan != null) {
            y = drawKeyValueBlock(
                canvas = c1,
                startY = y + 12f,
                title = "3. ACTIVE LOAN — ${activeLoan.program.title.uppercase(Locale.US)} (${activeLoan.termYears}-YR)",
                rows = listOf(
                    "Credit Score (FICO)" to run {
                        // Tier label follows the effective (lower) score, not the
                        // stored preset — they can differ below 620 or with a
                        // lower co-borrower score.
                        val effective = MortgageEngine.effectiveCreditScore(snapshot.inputs)
                        val tierLabel = FicoTier.tierForScore(effective)?.label ?: "below 620 — no preset"
                        val primary = if (snapshot.inputs.creditScore.isNotBlank()) "${snapshot.inputs.creditScore} ($tierLabel)" else tierLabel
                        if (snapshot.inputs.coBorrowerEnabled && snapshot.inputs.coCreditScore.isNotBlank()) "$primary • Co-borrower: ${snapshot.inputs.coCreditScore}" else primary
                    },
                    "Eligibility Status" to "${activeLoan.eligibilityStatus.label} (${Formatters.percent(activeLoan.backEndDtiPct, 1)} Back DTI)",
                    "Principal & Interest (P&I)" to "${Formatters.currency(activeLoan.monthlyPrincipalAndInterest)}/mo",
                    "Taxes + Insurance + HOA + MI" to "${Formatters.currency(activeLoan.monthlyPropertyTax + activeLoan.monthlyHomeInsurance + activeLoan.monthlyHoa + activeLoan.monthlyMortgageInsurance)}/mo",
                    "Total Monthly Payment (PITI + MI)" to "${Formatters.currency(activeLoan.totalMonthlyPitiMi)}/mo",
                    "Total Financed Loan Amount" to Formatters.currency(activeLoan.financedLoanAmount),
                    "Max Affordable Home Price" to Formatters.wholeCurrency(activeLoan.maxAffordableHomePrice)
                ),
                cardBgPaint = cardBgPaint,
                sectionTitlePaint = sectionTitlePaint,
                labelPaint = labelPaint,
                valuePaint = valuePaint,
                dividerPaint = dividerPaint
            )
        }

        // Section 4: Monthly Cashflow & Runway
        val leftColor = if (snapshot.budget.moneyLeftOverMonthly < 0.0) negativeColor else positiveColor
        val leftPaint = Paint(valuePaint).apply { color = leftColor }
        y = drawKeyValueBlock(
            canvas = c1,
            startY = y + 12f,
            title = "4. HOUSEHOLD CASHFLOW, SAVINGS RATE & RUNWAY",
            rows = listOf(
                "Rent vs. Buy Difference" to "${Formatters.signedCurrency(snapshot.budget.rentVsBuyDiff)}/mo",
                "Total Monthly Baseline Expenses" to "${Formatters.currency(snapshot.budget.totalMonthlyBaselineExpenses)}/mo",
                "Estimated Money Left Over / Month" to "${Formatters.currency(snapshot.budget.moneyLeftOverMonthly)}/mo",
                "Savings Rate (% Net / % Gross)" to "${Formatters.percent(snapshot.budget.savingsRateOfNetPct, 1)} / ${Formatters.percent(snapshot.budget.savingsRateOfGrossPct, 1)}",
                "Emergency Fund Runway" to Formatters.runwayMonths(snapshot.budget.emergencyFundRunwayMonths)
            ),
            cardBgPaint = cardBgPaint,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            dividerPaint = dividerPaint,
            overrideRowPaint = mapOf(2 to leftPaint)
        )

        c1.drawText("Page 1 of 2 • HomeLedger Offline Mortgage & Household Budget Calculator", MARGIN, PAGE_HEIGHT - 22f, footerPaint)
        doc.finishPage(page1)

        // ---------------- PAGE 2: All 8 Loans Matrix, Pinned Scenarios & Payoff ----------------
        val page2 = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
        val c2 = page2.canvas
        var y2 = 42f

        c2.drawText("5. ALL 8 LOAN PROGRAMS COMPARISON MATRIX", MARGIN, y2, sectionTitlePaint)
        y2 += 16f

        val cols = floatArrayOf(MARGIN, MARGIN + 120f, MARGIN + 210f, MARGIN + 300f, MARGIN + 382f, MARGIN + 465f)
        c2.drawText("Loan Program", cols[0], y2, tableHeaderPaint)
        c2.drawText("Max Approval", cols[1], y2, tableHeaderPaint)
        c2.drawText("PITI / Mo", cols[2], y2, tableHeaderPaint)
        c2.drawText("Cash Close", cols[3], y2, tableHeaderPaint)
        c2.drawText("Back DTI", cols[4], y2, tableHeaderPaint)
        c2.drawText("Status", cols[5], y2, tableHeaderPaint)
        y2 += 6f
        c2.drawLine(MARGIN, y2, PAGE_WIDTH - MARGIN, y2, dividerPaint)
        y2 += 15f

        LoanProgramType.entries.forEach { prog ->
            val res = snapshot.loanResults[prog] ?: return@forEach
            val rowCash = if (prog == LoanProgramType.DPA_HFA) res.adjustedCashToClose else snapshot.homeClosing.totalCashNeeded
            c2.drawText(prog.shortTitle, cols[0], y2, tableCellPaint)
            c2.drawText(Formatters.wholeCurrency(res.maxAffordableHomePrice), cols[1], y2, tableCellPaint)
            c2.drawText(Formatters.currency(res.totalMonthlyPitiMi), cols[2], y2, tableCellPaint)
            c2.drawText(Formatters.wholeCurrency(rowCash), cols[3], y2, tableCellPaint)
            c2.drawText(Formatters.percent(res.backEndDtiPct, 1), cols[4], y2, tableCellPaint)
            c2.drawText(res.eligibilityStatus.name.replace("_", " "), cols[5], y2, tableCellPaint)
            y2 += 18f
            c2.drawLine(MARGIN, y2 - 12f, PAGE_WIDTH - MARGIN, y2 - 12f, dividerPaint)
        }

        // Pinned Scenarios Table
        y2 += 16f
        c2.drawText("6. PINNED SCENARIOS COMPARISON (${savedScenarios.size}/3)", MARGIN, y2, sectionTitlePaint)
        y2 += 16f
        if (savedScenarios.isEmpty()) {
            c2.drawText("No scenarios pinned yet.", MARGIN, y2, labelPaint)
            y2 += 20f
        } else {
            c2.drawText("Label", cols[0], y2, tableHeaderPaint)
            c2.drawText("Home Price", cols[1], y2, tableHeaderPaint)
            c2.drawText("Loan", cols[2], y2, tableHeaderPaint)
            c2.drawText("PITI / Mo", cols[3], y2, tableHeaderPaint)
            c2.drawText("Left Over", cols[4], y2, tableHeaderPaint)
            c2.drawText("Back DTI", cols[5], y2, tableHeaderPaint)
            y2 += 6f
            c2.drawLine(MARGIN, y2, PAGE_WIDTH - MARGIN, y2, dividerPaint)
            y2 += 15f

            savedScenarios.forEach { sc ->
                c2.drawText(sc.label.take(18), cols[0], y2, tableCellPaint)
                c2.drawText(Formatters.wholeCurrency(sc.homePrice), cols[1], y2, tableCellPaint)
                c2.drawText(sc.loanTypeName.take(11), cols[2], y2, tableCellPaint)
                c2.drawText(Formatters.currency(sc.monthlyPiti), cols[3], y2, tableCellPaint)
                c2.drawText(Formatters.currency(sc.moneyLeftOverMonthly), cols[4], y2, tableCellPaint)
                c2.drawText(Formatters.percent(sc.backEndDtiPct, 1), cols[5], y2, tableCellPaint)
                y2 += 18f
            }
        }

        // Payoff & Amortization Summary
        y2 += 14f
        val amort = snapshot.amortization
        val payoffRows = buildList {
            add("Standard Term vs. Accelerated Term" to "${Formatters.monthsToYearsMonths(amort.standardTermMonths)} → ${Formatters.monthsToYearsMonths(amort.acceleratedTermMonths)}")
            add("Time Saved with Extra Principal" to Formatters.monthsToYearsMonths(amort.monthsSaved))
            add("Total Interest Saved" to Formatters.currency(amort.totalInterestSaved))
            add("Final Total Payoff (Principal + Interest)" to Formatters.currency(amort.finalTotalPayoff))
            amort.pmiDropOff?.let { pmi ->
                add("PMI Auto Drop-Off (78% LTV)" to "Mo ${pmi.standardDropOffMonth78Ltv} std → Mo ${pmi.acceleratedDropOffMonth78Ltv} accel (Saves ${Formatters.wholeCurrency(pmi.pmiDollarsSaved)})")
            }
        }
        drawKeyValueBlock(
            canvas = c2,
            startY = y2,
            title = "7. PAYOFF SIMULATION & PMI DROP-OFF SUMMARY",
            rows = payoffRows,
            cardBgPaint = cardBgPaint,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            dividerPaint = dividerPaint
        )

        c2.drawText("Page 2 of 2 • Estimates for personal planning only. Verify exact figures with a licensed lender.", MARGIN, PAGE_HEIGHT - 22f, footerPaint)
        doc.finishPage(page2)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val outFile = File(reportsDir, "HomeLedger_Summary.pdf")
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    private fun drawKeyValueBlock(
        canvas: Canvas,
        startY: Float,
        title: String,
        rows: List<Pair<String, String>>,
        cardBgPaint: Paint,
        sectionTitlePaint: Paint,
        labelPaint: Paint,
        valuePaint: Paint,
        dividerPaint: Paint,
        overrideRowPaint: Map<Int, Paint> = emptyMap()
    ): Float {
        val rowHeight = 19f
        val blockHeight = 28f + rows.size * rowHeight + 8f
        val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + blockHeight)
        canvas.drawRoundRect(rect, 8f, 8f, cardBgPaint)

        var y = startY + 18f
        canvas.drawText(title, MARGIN + 12f, y, sectionTitlePaint)
        y += 8f
        canvas.drawLine(MARGIN + 10f, y, PAGE_WIDTH - MARGIN - 10f, y, dividerPaint)
        y += 14f

        rows.forEachIndexed { idx, (k, v) ->
            canvas.drawText(k, MARGIN + 12f, y, labelPaint)
            canvas.drawText(v, PAGE_WIDTH - MARGIN - 12f, y, overrideRowPaint[idx] ?: valuePaint)
            y += rowHeight
        }

        return startY + blockHeight
    }
}
