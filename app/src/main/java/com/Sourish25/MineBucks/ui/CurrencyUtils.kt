package com.Sourish25.MineBucks.ui

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object CurrencyUtils {
    private val usLocale = Locale("en", "US")

    fun format(amount: Double, currencyCode: String): String {
        return try {
            val format = NumberFormat.getCurrencyInstance(usLocale)
            format.currency = Currency.getInstance(currencyCode)
            format.format(amount)
        } catch (e: Exception) {
            "$amount $currencyCode"
        }
    }
}
