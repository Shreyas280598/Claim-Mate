package com.three.tech.claimmate.core.common

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun `parseMajorToMinor parses INR and USD using currency fraction digits`() {
        val inr = Money.parseMajorToMinor("4,999.00", "INR")
        assertEquals(AppResult.Success(Money(499_900L, "INR")), inr)

        val wholeInr = Money.parseMajorToMinor("2000", "inr")
        assertEquals(AppResult.Success(Money(200_000L, "INR")), wholeInr)

        val usd = Money.parseMajorToMinor("19.99", "USD")
        assertEquals(AppResult.Success(Money(1_999L, "USD")), usd)
    }

    @Test
    fun `parseMajorToMinor respects zero-decimal currencies like JPY`() {
        val valid = Money.parseMajorToMinor("500", "JPY")
        assertEquals(AppResult.Success(Money(500L, "JPY")), valid)

        val invalidDecimal = Money.parseMajorToMinor("500.5", "JPY")
        assertEquals(
            AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.INVALID_FORMAT))),
            invalidDecimal,
        )
    }

    @Test
    fun `parseMajorToMinor rejects invalid currency and empty input`() {
        assertEquals(
            AppResult.Error(DomainError.Validation(mapOf("currency" to ValidationReason.INVALID_CURRENCY))),
            Money.parseMajorToMinor("10", "ZZZ"),
        )
        assertEquals(
            AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.REQUIRED))),
            Money.parseMajorToMinor("   ", "INR"),
        )
    }

    @Test
    fun `addition and subtraction work in minor units for matching currency`() {
        val expected = Money(499_900L, "INR")
        val received = Money(200_000L, "INR")
        assertEquals(Money(299_900L, "INR"), expected - received)
        assertEquals(expected, (expected - received) + received)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `adding distinct currencies throws IllegalArgumentException`() {
        Money(100L, "INR") + Money(100L, "USD")
    }

    @Test
    fun `runCatchingDomain rethrows CancellationException`() = runTest {
        var threwCancellation = false
        try {
            runCatchingDomain<Unit> {
                throw CancellationException("cancelled")
            }
        } catch (_: CancellationException) {
            threwCancellation = true
        }
        assertTrue(threwCancellation)
    }
}
