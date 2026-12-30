package com.three.tech.claimmate.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Monetary value represented strictly in integer minor units (e.g., paise or cents)
 * paired with an ISO-4217 currency code. Avoids floating-point arithmetic errors.
 */
data class Money(
    val amountMinor: Long,
    val currencyCode: String,
) {
    init {
        require(currencyCode.length == 3 && currencyCode == currencyCode.uppercase(Locale.ROOT)) {
            "Currency code must be a 3-letter uppercase ISO-4217 code"
        }
        require(isSupportedCurrency(currencyCode)) {
            "Unsupported ISO-4217 currency code: $currencyCode"
        }
    }

    operator fun plus(other: Money): Money {
        require(currencyCode == other.currencyCode) {
            "Cannot aggregate amounts across distinct currencies: $currencyCode vs ${other.currencyCode}"
        }
        return Money(
            amountMinor = Math.addExact(amountMinor, other.amountMinor),
            currencyCode = currencyCode,
        )
    }

    operator fun minus(other: Money): Money {
        require(currencyCode == other.currencyCode) {
            "Cannot subtract amounts across distinct currencies: $currencyCode vs ${other.currencyCode}"
        }
        return Money(
            amountMinor = Math.subtractExact(amountMinor, other.amountMinor),
            currencyCode = currencyCode,
        )
    }

    fun format(locale: Locale = Locale.getDefault()): String {
        val currency = Currency.getInstance(currencyCode)
        val fractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
        val majorValue = BigDecimal.valueOf(amountMinor).movePointLeft(fractionDigits)
        val formatter = NumberFormat.getCurrencyInstance(locale).apply {
            this.currency = currency
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }
        return formatter.format(majorValue)
    }

    companion object {
        fun isSupportedCurrency(code: String): Boolean = try {
            Currency.getInstance(code)
            true
        } catch (_: IllegalArgumentException) {
            false
        }

        fun defaultCurrencyCode(locale: Locale = Locale.getDefault()): String = try {
            Currency.getInstance(locale)?.currencyCode ?: "USD"
        } catch (_: IllegalArgumentException) {
            "USD"
        }

        fun fractionDigits(currencyCode: String): Int =
            Currency.getInstance(currencyCode).defaultFractionDigits.coerceAtLeast(0)

        /**
         * Parses a user-entered decimal string (e.g., "4999.00" or "4999") into minor units
         * using the exact currency fraction digits without floating-point rounding.
         */
        fun parseMajorToMinor(rawAmount: String, currencyCode: String): AppResult<Money> {
            val normalizedCode = currencyCode.trim().uppercase(Locale.ROOT)
            if (!isSupportedCurrency(normalizedCode)) {
                return AppResult.Error(DomainError.Validation(mapOf("currency" to ValidationReason.INVALID_CURRENCY)))
            }
            val trimmed = rawAmount.trim().replace(",", "")
            if (trimmed.isEmpty()) {
                return AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.REQUIRED)))
            }
            val decimal = try {
                BigDecimal(trimmed)
            } catch (_: NumberFormatException) {
                return AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.INVALID_FORMAT)))
            }
            val fractionDigits = fractionDigits(normalizedCode)
            if (decimal.scale() > fractionDigits && decimal.stripTrailingZeros().scale() > fractionDigits) {
                return AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.INVALID_FORMAT)))
            }
            return try {
                val minor = decimal
                    .setScale(fractionDigits, RoundingMode.UNNECESSARY)
                    .movePointRight(fractionDigits)
                    .longValueExact()
                AppResult.Success(Money(amountMinor = minor, currencyCode = normalizedCode))
            } catch (_: ArithmeticException) {
                AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.AMOUNT_OVERFLOW)))
            }
        }
    }
}
