package com.marble098.marbledo

import com.marbledo.domain.model.NumeralMode
import com.marbledo.domain.util.TextNormalizer
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

/** How money is written on the finance page and in the shade, in one place so the two agree. */
internal fun formatFinanceAmount(amount: BigDecimal, currency: String, languageTag: String, numeralMode: NumeralMode): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag(languageTag)).apply {
        // Banking style: every three digits get a grouping mark, from the left of the number.
        isGroupingUsed = true
        minimumFractionDigits = 0
        maximumFractionDigits = financeDecimals(currency)
    }
    return TextNormalizer.formatDigits(formatter.format(amount), numeralMode)
}

internal fun formatFinanceAmount(amount: Double, currency: String, languageTag: String, numeralMode: NumeralMode): String =
    formatFinanceAmount(BigDecimal.valueOf(amount), currency, languageTag, numeralMode)

/** Toman is spent in whole numbers; the other currencies have cents. */
internal fun financeDecimals(currency: String): Int = if (currency == "IRT") 0 else 2

/** The localized name of a currency the app knows, or null for one that is shown by its code. */
internal fun financeCurrencyRes(currency: String): Int? = when (currency) {
    "IRT" -> R.string.finance_currency_irt
    "USD" -> R.string.finance_currency_usd
    "EUR" -> R.string.finance_currency_eur
    else -> null
}
