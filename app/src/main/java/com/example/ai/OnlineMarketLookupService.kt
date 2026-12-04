package com.example.ai

import android.util.Log
import com.example.model.FicoTier
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "OnlineMarketLookup"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Optional online lookup powered by Firebase AI Logic (no API key required).
 * Only sends city/county, US state, household size, and credit score tier —
 * never transmits personal income, debts, or savings.
 */
class OnlineMarketLookupService {

    private val lookupSchema = Schema.obj(
        properties = mapOf(
            "resolvedLocationLabel" to Schema.string(
                description = "Resolved county and state display label, e.g. 'Travis County, TX' or 'Austin (Travis County), TX'"
            ),
            "resolvedStateCode" to Schema.string(
                description = "2-letter uppercase US state abbreviation, e.g. 'TX'"
            ),
            "effectivePropertyTaxRatePct" to Schema.double(
                description = "Typical county/city effective annual property tax rate as a percentage of market value, e.g. 1.85"
            ),
            "typicalHomeInsuranceRatePct" to Schema.double(
                description = "Typical annual homeowners insurance cost as a percentage of home value in this region, e.g. 1.15"
            ),
            "homesteadExemptionDollars" to Schema.double(
                description = "Typical primary-residence homestead tax exemption dollar deduction off assessed value (0 if percentage-only or none)"
            ),
            "homesteadExemptionNote" to Schema.string(
                description = "Brief 1-sentence explanation of local homestead exemption rules"
            ),
            "usdaDirectIncomeLimit80Ami" to Schema.double(
                description = "Estimated USDA Section 502 Direct 80% AMI low-income annual household limit in dollars for this county and household size"
            ),
            "usdaDirectVeryLowLimit50Ami" to Schema.double(
                description = "Estimated USDA Section 502 Direct 50% AMI very-low-income annual household limit in dollars for this county and household size"
            ),
            "usdaGuaranteedIncomeLimit115Ami" to Schema.double(
                description = "Estimated USDA Guaranteed 115% AMI annual household income limit in dollars for this county and household size"
            ),
            "usdaRuralEligibilityNote" to Schema.string(
                description = "Concise 1-2 sentence guidance on general USDA Rural Development map eligibility in this city/county and reminder to verify exact street address on eligibility.sc.egov.usda.gov"
            ),
            "fhaCountyLoanLimit" to Schema.double(
                description = "Estimated 1-unit FHA county loan limit in dollars for this county (e.g. 524225 standard floor up to 1209750 high-cost ceiling)"
            ),
            "conformingCountyLoanLimit" to Schema.double(
                description = "Estimated 1-unit FHFA Conforming loan limit in dollars for this county (e.g. 806500 standard baseline up to 1209750 high-cost ceiling)"
            ),
            "usdaDirectRatePct" to Schema.double(
                description = "Current USDA Section 502 Direct fixed note interest rate percentage (before payment assistance), e.g. 5.125"
            ),
            "usdaGuaranteedRatePct" to Schema.double(
                description = "Typical current market 30-year USDA Guaranteed interest rate percentage for the requested FICO tier"
            ),
            "fha30RatePct" to Schema.double(
                description = "Typical current market 30-year fixed FHA interest rate percentage for the requested FICO tier"
            ),
            "fhaArmRatePct" to Schema.double(
                description = "Typical current market FHA 5/1 ARM initial interest rate percentage for the requested FICO tier"
            ),
            "conv30RatePct" to Schema.double(
                description = "Typical current market 30-year fixed Conventional interest rate percentage for the requested FICO tier"
            ),
            "conv15RatePct" to Schema.double(
                description = "Typical current market 15-year fixed Conventional interest rate percentage for the requested FICO tier"
            ),
            "vaRatePct" to Schema.double(
                description = "Typical current market 30-year fixed VA interest rate percentage for the requested FICO tier"
            ),
            "dpaRatePct" to Schema.double(
                description = "Typical current market 30-year state HFA / Down Payment Assistance first-mortgage interest rate percentage for the requested FICO tier"
            ),
            "dataAsOfNote" to Schema.string(
                description = "Brief reference period label for these estimates, e.g. 'Estimated 2025–2026 county limits & market averages'"
            ),
            "accuracyCaveat" to Schema.string(
                description = "1-sentence reminder that property taxes, insurance, USDA map boundaries, and daily lender rates vary by address and must be verified with the county assessor and lender"
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are a US mortgage underwriting and local housing market data assistant.
            Given a US city or county, state, household size, and credit score (FICO) tier, return realistic,
            up-to-date US county-level housing estimates in strict JSON matching the provided schema:
            - County/city effective annual property tax rate (%) and typical annual homeowners insurance (% of home value).
            - Primary-residence homestead exemption in dollars (0 if none or percentage-only, explained in homesteadExemptionNote).
            - County USDA Section 502 Direct (80% AMI low-income and 50% AMI very-low-income) and USDA Guaranteed (115% AMI)
              annual income limits adjusted for the provided household size (1–4 person vs 5–8 person brackets).
            - General USDA Rural Development map eligibility context for the city/county.
            - County 1-unit FHA loan limit and FHFA Conforming loan limit.
            - Typical US mortgage market interest rates for the given FICO tier across all 8 programs.
            Keep every numeric field realistic, positive (or 0 for homesteadExemptionDollars), and unformatted as plain JSON numbers.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = lookupSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun lookupLocalMarket(
        cityOrCounty: String,
        stateCode: String,
        stateName: String,
        householdSize: Int,
        ficoTier: FicoTier
    ): MarketLookupResult {
        val locationQuery = if (cityOrCounty.isBlank()) {
            "$stateName ($stateCode) statewide average"
        } else {
            "${cityOrCounty.trim()}, $stateName ($stateCode)"
        }

        val prompt = """
            Provide county-level US homebuying tax, insurance, USDA/FHA/Conforming limit, and current mortgage rate estimates for:
            - Target Location: $locationQuery
            - Household Size: ${householdSize.coerceIn(1, 10)} people
            - Borrower Credit Score (FICO) Tier: ${ficoTier.label}
            Return all fields in strict JSON.
        """.trimIndent()

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Online lookup returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return MarketLookupResult(
            resolvedLocationLabel = json.optString("resolvedLocationLabel", locationQuery)
                .ifBlank { locationQuery },
            resolvedStateCode = json.optString("resolvedStateCode", stateCode)
                .trim().uppercase().take(2).ifBlank { stateCode },
            effectivePropertyTaxRatePct = json.getDouble("effectivePropertyTaxRatePct").coerceIn(0.1, 10.0),
            typicalHomeInsuranceRatePct = json.getDouble("typicalHomeInsuranceRatePct").coerceIn(0.15, 6.0),
            homesteadExemptionDollars = json.optDouble("homesteadExemptionDollars", 0.0).coerceAtLeast(0.0),
            homesteadExemptionNote = json.optString("homesteadExemptionNote", ""),
            usdaDirectIncomeLimit80Ami = json.getDouble("usdaDirectIncomeLimit80Ami").coerceAtLeast(0.0),
            usdaDirectVeryLowLimit50Ami = json.optDouble("usdaDirectVeryLowLimit50Ami", 0.0).coerceAtLeast(0.0),
            usdaGuaranteedIncomeLimit115Ami = json.getDouble("usdaGuaranteedIncomeLimit115Ami").coerceAtLeast(0.0),
            usdaRuralEligibilityNote = json.optString("usdaRuralEligibilityNote", ""),
            fhaCountyLoanLimit = json.getDouble("fhaCountyLoanLimit").coerceAtLeast(0.0),
            conformingCountyLoanLimit = json.getDouble("conformingCountyLoanLimit").coerceAtLeast(0.0),
            marketRates = MarketRateSnapshot(
                usdaDirectRatePct = json.getDouble("usdaDirectRatePct").coerceIn(1.0, 15.0),
                usdaGuaranteedRatePct = json.getDouble("usdaGuaranteedRatePct").coerceIn(1.0, 15.0),
                fha30RatePct = json.getDouble("fha30RatePct").coerceIn(1.0, 15.0),
                fhaArmRatePct = json.getDouble("fhaArmRatePct").coerceIn(1.0, 15.0),
                conv30RatePct = json.getDouble("conv30RatePct").coerceIn(1.0, 15.0),
                conv15RatePct = json.getDouble("conv15RatePct").coerceIn(1.0, 15.0),
                vaRatePct = json.getDouble("vaRatePct").coerceIn(1.0, 15.0),
                dpaRatePct = json.getDouble("dpaRatePct").coerceIn(1.0, 15.0)
            ),
            dataAsOfNote = json.optString("dataAsOfNote", "Estimated county & market figures"),
            accuracyCaveat = json.optString(
                "accuracyCaveat",
                "Estimates only. Verify exact county property taxes, USDA map eligibility, and lender loan limits before making an offer."
            )
        )
    }
}
