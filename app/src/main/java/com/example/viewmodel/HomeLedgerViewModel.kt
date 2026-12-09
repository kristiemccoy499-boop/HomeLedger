package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculatorPreferencesRepository
import com.example.data.HomeLedgerDatabase
import com.example.data.SavedScenarioEntity
import com.example.data.ScenarioRepository
import com.example.engine.Formatters
import com.example.engine.ListingParser
import com.example.engine.MortgageEngine
import com.example.engine.PdfReportGenerator
import com.example.engine.StateTaxRates
import com.example.model.CalculatorInputState
import com.example.model.CalculatorSnapshot
import com.example.model.FicoTier
import com.example.model.LoanProgramType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeLedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = CalculatorPreferencesRepository(application)
    private val scenarioRepo = ScenarioRepository(
        HomeLedgerDatabase.getInstance(application).scenarioDao()
    )

    private val _snapshot = MutableStateFlow(MortgageEngine.calculateAll(CalculatorInputState()))
    val snapshot: StateFlow<CalculatorSnapshot> = _snapshot.asStateFlow()

    val savedScenarios: StateFlow<List<SavedScenarioEntity>> = scenarioRepo.scenarios
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var persistJob: Job? = null

    init {
        viewModelScope.launch {
            val restored = prefsRepo.savedInputsFlow.first()
            _snapshot.value = MortgageEngine.calculateAll(restored)
        }
    }

    fun updateInputs(transform: (CalculatorInputState) -> CalculatorInputState) {
        val updated = transform(_snapshot.value.inputs)
        _snapshot.value = MortgageEngine.calculateAll(updated)
        schedulePersist(updated)
    }

    fun sanitizeDecimal(raw: String, maxDecimals: Int = 3): String {
        return buildString {
            var dotSeen = false
            var decimals = 0
            for (ch in raw) {
                when {
                    ch.isDigit() -> {
                        if (!dotSeen || decimals < maxDecimals) {
                            append(ch)
                            if (dotSeen) decimals++
                        }
                    }
                    ch == '.' && !dotSeen -> {
                        dotSeen = true
                        append(ch)
                    }
                }
            }
        }
    }

    fun selectStateTaxRate(stateCode: String) {
        val entry = StateTaxRates.entryForState(stateCode) ?: return
        updateInputs { state ->
            state.copy(
                selectedStateCode = entry.code,
                annualPropertyTaxRatePct = Formatters.cleanInputNumber(entry.effectiveRatePct, 2)
            )
        }
        postMessage("${entry.name} (${entry.code}): tax rate set to ${Formatters.percent(entry.effectiveRatePct, 2)}")
    }

    fun autoEstimateItemizedClosingCosts() {
        val snap = _snapshot.value
        val homePrice = snap.homeClosing.homePrice
        val baseLoan = snap.homeClosing.baseLoanAmount
        if (homePrice <= 0.0) {
            postMessage("Enter a Home Purchase Price first to estimate itemized closing costs.")
            return
        }
        val activeRate = snap.activeLoan?.effectiveNoteRatePct ?: 6.25
        val lenderFees = (baseLoan * 0.0075).coerceAtLeast(1200.0)
        val titleAppraisal = (homePrice * 0.010).coerceAtLeast(1800.0)
        val prepaidInterest = (baseLoan * (activeRate / 100.0) / 365.0) * 15.0
        val initialEscrow = (snap.homeClosing.monthlyPropertyTax * 3.0) + (snap.homeClosing.monthlyHomeInsurance * 3.0)

        updateInputs { state ->
            state.copy(
                itemizedClosingEnabled = true,
                closingLenderFees = Formatters.cleanInputNumber(lenderFees, 0),
                closingTitleAppraisalFees = Formatters.cleanInputNumber(titleAppraisal, 0),
                closingPrepaidInterest = Formatters.cleanInputNumber(prepaidInterest, 0),
                closingInitialEscrow = Formatters.cleanInputNumber(initialEscrow, 0)
            )
        }
        postMessage("Pre-filled estimated Loan Estimate closing fees (all editable).")
    }

    // Digits only, max 3 characters, clamped to the 300-850 FICO range.
    private fun cleanScore(raw: String): String {
        val clean = raw.filter { it.isDigit() }.take(3)
        val score = clean.toIntOrNull() ?: return ""
        return score.coerceIn(300, 850).toString()
    }

    // Re-derive the rate tier from the effective score (the lower of the
    // two borrowers' scores when both are entered) and apply that tier's
    // rates. Below 620 there is no preset, so the rates stay as they are.
    // PMI is no longer set here — the engine prices it by LTV x FICO.
    private fun applyEffectiveTier(state: CalculatorInputState): CalculatorInputState {
        val tier = FicoTier.tierForScore(MortgageEngine.effectiveCreditScore(state)) ?: return state
        return state.copy(
            selectedFicoTier = tier,
            conv30Rate = tier.conv30,
            conv15Rate = tier.conv15,
            fha30Rate = tier.fha30,
            fhaArmRate = tier.fhaArm,
            usdaGuaranteedRate = tier.usdaGuar,
            vaRate = tier.vaRate,
            dpaRate = tier.dpaRate
        )
    }

    fun updateCreditScore(raw: String) {
        val clean = cleanScore(raw)
        updateInputs { state -> applyEffectiveTier(state.copy(creditScore = clean)) }
        // Only announce once a full 3-digit score is entered, so typing
        // "7", "72", "720" does not spam a message for the partial scores.
        if (clean.length == 3) {
            val effective = MortgageEngine.effectiveCreditScore(_snapshot.value.inputs)
            val tier = FicoTier.tierForScore(effective)
            if (tier != null) {
                postMessage("Credit score $effective: ${tier.label} preset applied (market rate spreads).")
            } else {
                postMessage("Credit score $effective is below 620: no preset tier, rates stay editable.")
            }
        }
    }

    fun updateCoCreditScore(raw: String) {
        // No announcement: changing the co-borrower score re-derives the
        // tier from the lower (effective) score, silently.
        val clean = cleanScore(raw)
        updateInputs { state -> applyEffectiveTier(state.copy(coCreditScore = clean)) }
    }

    fun applyFicoTier(tier: FicoTier) {
        // Route through the effective-score logic so a lower co-borrower
        // score still drives pricing, even when a tier chip is tapped.
        updateInputs { state ->
            applyEffectiveTier(state.copy(creditScore = tier.representativeScore.toString()))
        }
        val appliedTier = FicoTier.tierForScore(MortgageEngine.effectiveCreditScore(_snapshot.value.inputs))
        if (appliedTier != null && appliedTier != tier) {
            postMessage("Applied ${tier.label} preset, but the lower co-borrower score drives pricing: ${appliedTier.label} rates applied.")
        } else {
            postMessage("Applied ${tier.label} FICO preset (market rate spreads).")
        }
    }

    fun applyParsedListingText() {
        val current = _snapshot.value.inputs
        val parsed = ListingParser.parseListingText(current.listingPasteText)
        if (parsed.purchasePrice == null && parsed.monthlyHoa == null && parsed.annualPropertyTaxDollars == null) {
            postMessage("No price, HOA, or tax amounts detected in pasted text.")
            return
        }

        val resolvedPrice = parsed.purchasePrice ?: Formatters.parseDouble(current.homePurchasePrice)
        val newTaxRateStr = if (parsed.annualPropertyTaxDollars != null && resolvedPrice > 0.0) {
            val pct = (parsed.annualPropertyTaxDollars / resolvedPrice) * 100.0
            Formatters.cleanInputNumber(pct, 2)
        } else {
            current.annualPropertyTaxRatePct
        }

        updateInputs { state ->
            state.copy(
                homePurchasePrice = parsed.purchasePrice?.let { Formatters.cleanInputNumber(it, 0) }
                    ?: state.homePurchasePrice,
                monthlyHoaDues = parsed.monthlyHoa?.let { Formatters.cleanInputNumber(it, 2) }
                    ?: state.monthlyHoaDues,
                annualPropertyTaxRatePct = newTaxRateStr
            )
        }

        val filled = buildList {
            if (parsed.purchasePrice != null) add("Price ${Formatters.wholeCurrency(parsed.purchasePrice)}")
            if (parsed.monthlyHoa != null) add("HOA ${Formatters.currency(parsed.monthlyHoa)}/mo")
            if (parsed.annualPropertyTaxDollars != null && resolvedPrice > 0.0) {
                add("Tax $newTaxRateStr%")
            }
        }.joinToString(" • ")
        postMessage("Imported: $filled")
    }

    fun applyNetProceedsToDownPayment() {
        val net = _snapshot.value.saleProceeds.netSaleProceeds
        if (net <= 0.0) {
            postMessage("Net sale proceeds must be positive to apply toward down payment.")
            return
        }
        updateInputs { it.copy(cashDownPayment = Formatters.cleanInputNumber(net, 0)) }
        postMessage("Applied ${Formatters.wholeCurrency(net)} net sale proceeds to down payment.")
    }

    fun applyMaxAffordableHomePrice() {
        val active = _snapshot.value.activeLoan ?: return
        if (active.maxAffordableHomePrice <= 0.0) {
            postMessage("Enter household income first to calculate max affordable price.")
            return
        }
        updateInputs {
            it.copy(homePurchasePrice = Formatters.cleanInputNumber(active.maxAffordableHomePrice, 0))
        }
        postMessage("Home price set to ${Formatters.wholeCurrency(active.maxAffordableHomePrice)} (${active.program.shortTitle} max).")
    }

    fun pinCurrentScenario() {
        val snap = _snapshot.value
        val active = snap.activeLoan ?: return
        val labelText = snap.inputs.scenarioLabelInput.trim().ifEmpty {
            "${active.program.shortTitle} #${savedScenarios.value.size + 1}"
        }

        viewModelScope.launch {
            val cashToClose = if (active.program == LoanProgramType.DPA_HFA) {
                active.adjustedCashToClose
            } else {
                snap.homeClosing.totalCashNeeded
            }
            val entity = SavedScenarioEntity(
                label = labelText,
                homePrice = snap.homeClosing.homePrice,
                loanTypeName = active.program.shortTitle,
                cashToClose = cashToClose,
                monthlyPiti = active.totalMonthlyPitiMi,
                moneyLeftOverMonthly = snap.budget.moneyLeftOverMonthly,
                backEndDtiPct = active.backEndDtiPct,
                interestRatePct = if (active.usdaSubsidyApplied) active.usdaEffectiveInterestRatePct else active.effectiveNoteRatePct
            )
            val inserted = scenarioRepo.pinScenario(entity)
            if (inserted) {
                updateInputs { it.copy(scenarioLabelInput = "") }
                postMessage("Pinned \"$labelText\" to comparison table.")
            } else {
                postMessage("Maximum 3 scenarios pinned. Delete one to pin another.")
            }
        }
    }

    fun deleteScenario(id: Long) {
        viewModelScope.launch {
            scenarioRepo.deleteScenario(id)
        }
    }

    fun exportPdfReportUri(context: Context): Uri? {
        return runCatching {
            PdfReportGenerator.generatePdfUri(
                context = context,
                snapshot = _snapshot.value,
                savedScenarios = savedScenarios.value
            )
        }.onFailure {
            postMessage("Unable to generate PDF report.")
        }.getOrNull()
    }

    fun buildShareSummaryText(): String {
        val snap = _snapshot.value
        val active = snap.activeLoan
        val pinned = savedScenarios.value

        return buildString {
            appendLine("HomeLedger — Mortgage & Household Budget Summary")
            appendLine("================================================")
            if (active != null) {
                val cashToClose = if (active.program == LoanProgramType.DPA_HFA) active.adjustedCashToClose else snap.homeClosing.totalCashNeeded
                appendLine("Active Scenario: ${active.program.title} (${active.termYears}-Yr)")
                appendLine("Home Price: ${Formatters.currency(snap.homeClosing.homePrice)}")
                appendLine("Cash to Close: ${Formatters.currency(cashToClose)}")
                appendLine("Monthly PITI + MI: ${Formatters.currency(active.totalMonthlyPitiMi)}")
                appendLine("Back-End DTI: ${Formatters.percent(active.backEndDtiPct, 1)} (${active.eligibilityStatus.label})")
                appendLine("Est. Left Over / Mo: ${Formatters.currency(snap.budget.moneyLeftOverMonthly)}")
                appendLine("Emergency Runway: ${Formatters.runwayMonths(snap.budget.emergencyFundRunwayMonths)}")
            }
            if (pinned.isNotEmpty()) {
                appendLine()
                appendLine("Pinned Scenario Comparison (${pinned.size}/3):")
                appendLine("------------------------------------------------")
                pinned.forEachIndexed { idx, s ->
                    appendLine("${idx + 1}. ${s.label} [${s.loanTypeName}]")
                    appendLine("   Price: ${Formatters.wholeCurrency(s.homePrice)} | Cash to Close: ${Formatters.wholeCurrency(s.cashToClose)}")
                    appendLine("   PITI/Mo: ${Formatters.currency(s.monthlyPiti)} | Left Over/Mo: ${Formatters.currency(s.moneyLeftOverMonthly)} | Back DTI: ${Formatters.percent(s.backEndDtiPct, 1)}")
                }
            }
            appendLine()
            append("Generated offline with HomeLedger (planning estimate only).")
        }
    }

    fun resetAllInputs() {
        val fresh = CalculatorInputState()
        _snapshot.value = MortgageEngine.calculateAll(fresh)
        viewModelScope.launch {
            prefsRepo.clearAll()
        }
        postMessage("Reset all inputs to clean defaults.")
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun postMessage(msg: String) {
        _feedbackMessage.value = msg
    }

    private fun schedulePersist(state: CalculatorInputState) {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(250)
            prefsRepo.saveInputs(state)
        }
    }
}
