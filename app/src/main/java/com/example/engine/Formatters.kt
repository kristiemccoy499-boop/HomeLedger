package com.example.engine

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object Formatters {
    private val currencyFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    private val wholeCurrencyFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }

    fun currency(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return currencyFormat.format(safe)
    }

    fun signedCurrency(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return when {
            safe > 0.005 -> "+${currencyFormat.format(safe)}"
            safe < -0.005 -> "-${currencyFormat.format(abs(safe))}"
            else -> currencyFormat.format(0.0)
        }
    }

    fun wholeCurrency(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return wholeCurrencyFormat.format(safe)
    }

    fun percent(value: Double, decimals: Int = 2): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        return String.format(Locale.US, "%.${decimals}f%%", safe)
    }

    fun monthsToYearsMonths(totalMonths: Int): String {
        if (totalMonths <= 0) return "0 mo"
        val years = totalMonths / 12
        val months = totalMonths % 12
        return when {
            years > 0 && months > 0 -> "${years} yr ${months} mo"
            years > 0 -> "${years} yr"
            else -> "${months} mo"
        }
    }

    fun runwayMonths(months: Double): String {
        if (months.isNaN() || months.isInfinite()) return "—"
        return String.format(Locale.US, "%.1f mo", months.coerceAtLeast(0.0))
    }

    fun cleanInputNumber(value: Double, decimals: Int = 2): String {
        if (value <= 0.0 || value.isNaN() || value.isInfinite()) return ""
        val rounded = if (decimals == 0) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.${decimals}f", value)
                .trimEnd('0')
                .trimEnd('.')
        }
        return rounded
    }

    fun parseDouble(input: String): Double {
        return input.replace(",", "").replace("$", "").trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    }
}
