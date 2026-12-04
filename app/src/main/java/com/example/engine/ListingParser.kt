package com.example.engine

import com.example.model.ParsedListingText
import java.util.Locale

object ListingParser {

    /**
     * Parses pasted listing copy via regex to extract Home Purchase Price,
     * Monthly HOA Dues, and Annual Property Taxes (converting monthly/quarterly/annual rates).
     */
    fun parseListingText(rawText: String): ParsedListingText {
        if (rawText.isBlank()) return ParsedListingText()
        val text = rawText.replace("\u00A0", " ")

        // 1. Purchase Price: prefer labeled price or largest plausible home price ($25,000 - $20,000,000)
        val labeledPriceRegex = Regex(
            pattern = "(?:list(?:ing)?\\s*price|price|asking|offered\\s*at|for\\s*sale)\\s*[:\\-]?\\s*\\$\\s*([0-9,]+(?:\\.\\d{1,2})?)([kKmM])?",
            option = RegexOption.IGNORE_CASE
        )
        var price = labeledPriceRegex.find(text)?.let { parseDollarMatch(it.groupValues[1], it.groupValues[2]) }

        if (price == null) {
            val anyPriceRegex = Regex("\\$\\s*([0-9]{2,3}(?:,[0-9]{3})+(?:\\.\\d{1,2})?|[0-9]{5,8})")
            val candidates = anyPriceRegex.findAll(text)
                .mapNotNull { parseDollarMatch(it.groupValues[1], "") }
                .filter { it in 25_000.0..20_000_000.0 }
                .toList()
            price = candidates.maxOrNull()
        }

        // 2. Monthly HOA Dues
        val hoaRegex = Regex(
            pattern = "(?:hoa(?:\\s*fee|\\s*dues)?|association\\s*fee)\\s*[:\\-]?\\s*\\$\\s*([0-9,]+(?:\\.\\d{1,2})?)\\s*(?:/|\\s*per\\s*|\\s+)?(mo(?:nth(?:ly)?)?|yr|year(?:ly)?|annual(?:ly)?|quarter(?:ly)?|qtr)?",
            option = RegexOption.IGNORE_CASE
        )
        val hoaReverseRegex = Regex(
            pattern = "\\$\\s*([0-9,]+(?:\\.\\d{1,2})?)\\s*(?:/|\\s*per\\s*|\\s+)?(mo(?:nth(?:ly)?)?|yr|year(?:ly)?|annual(?:ly)?|quarter(?:ly)?|qtr)?\\s*hoa",
            option = RegexOption.IGNORE_CASE
        )
        val hoaMatch = hoaRegex.find(text) ?: hoaReverseRegex.find(text)
        val monthlyHoa = hoaMatch?.let { match ->
            val rawAmt = parseDollarMatch(match.groupValues[1], "") ?: return@let null
            val period = match.groupValues[2].lowercase(Locale.US)
            when {
                period.startsWith("yr") || period.startsWith("year") || period.startsWith("ann") -> rawAmt / 12.0
                period.startsWith("q") -> rawAmt / 3.0
                else -> rawAmt
            }
        }

        // 3. Annual Property Taxes
        val taxRegex = Regex(
            pattern = "(?:annual\\s*tax(?:es)?|property\\s*tax(?:es)?|tax(?:es)?\\s*(?:\\(\\d{4}\\))?|est\\.?\\s*tax(?:es)?)\\s*[:\\-]?\\s*\\$\\s*([0-9,]+(?:\\.\\d{1,2})?)\\s*(?:/|\\s*per\\s*|\\s+)?(mo(?:nth(?:ly)?)?|yr|year(?:ly)?|annual(?:ly)?)?",
            option = RegexOption.IGNORE_CASE
        )
        val taxMatch = taxRegex.find(text)
        val annualTax = taxMatch?.let { match ->
            val rawAmt = parseDollarMatch(match.groupValues[1], "") ?: return@let null
            val period = match.groupValues[2].lowercase(Locale.US)
            if (period.startsWith("mo")) rawAmt * 12.0 else rawAmt
        }

        return ParsedListingText(
            purchasePrice = price,
            monthlyHoa = monthlyHoa,
            annualPropertyTaxDollars = annualTax
        )
    }

    private fun parseDollarMatch(numberPart: String, suffix: String): Double? {
        val base = numberPart.replace(",", "").toDoubleOrNull() ?: return null
        return when (suffix.lowercase(Locale.US)) {
            "k" -> base * 1_000.0
            "m" -> base * 1_000_000.0
            else -> base
        }
    }
}
