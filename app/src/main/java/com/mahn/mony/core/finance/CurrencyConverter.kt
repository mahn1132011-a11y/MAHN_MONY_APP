package com.mahn.mony.core.finance

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class AppCurrency(
    val code: String,
    val arabicName: String,
    val symbol: String
) {
    SYP("SYP", "الليرة السورية", "ل.س"),
    USD("USD", "الدولار الأمريكي", "$"),
    EUR("EUR", "اليورو", "€");

    companion object {
        fun fromCode(code: String): AppCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYP
    }
}

object CurrencyConverter {

    fun toSyp(amount: Double, currency: AppCurrency, usdToSyp: Double, eurToSyp: Double): Double {
        return when (currency) {
            AppCurrency.SYP -> amount
            AppCurrency.USD -> if (usdToSyp > 0.0) amount * usdToSyp else 0.0
            AppCurrency.EUR -> if (eurToSyp > 0.0) amount * eurToSyp else 0.0
        }
    }

    fun fromSyp(amountInSyp: Double, target: AppCurrency, usdToSyp: Double, eurToSyp: Double): Double {
        return when (target) {
            AppCurrency.SYP -> amountInSyp
            AppCurrency.USD -> if (usdToSyp > 0.0) amountInSyp / usdToSyp else 0.0
            AppCurrency.EUR -> if (eurToSyp > 0.0) amountInSyp / eurToSyp else 0.0
        }
    }

    fun convert(
        amount: Double,
        from: AppCurrency,
        to: AppCurrency,
        usdToSyp: Double,
        eurToSyp: Double
    ): Double {
        if (from == to) return amount
        val inSyp = toSyp(amount, from, usdToSyp, eurToSyp)
        return fromSyp(inSyp, to, usdToSyp, eurToSyp)
    }

    fun format(amount: Double, currency: AppCurrency, compact: Boolean = false): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = if (currency == AppCurrency.SYP) "#,##0" else "#,##0.00"
        val formatted = if (compact && kotlin.math.abs(amount) >= 1_000_000.0) {
            DecimalFormat("#,##0.##", symbols).format(amount / 1_000_000.0) + "M"
        } else {
            DecimalFormat(pattern, symbols).format(amount)
        }
        return when (currency) {
            AppCurrency.SYP -> "$formatted ل.س"
            AppCurrency.USD -> "$$formatted"
            AppCurrency.EUR -> "€$formatted"
        }
    }
}
