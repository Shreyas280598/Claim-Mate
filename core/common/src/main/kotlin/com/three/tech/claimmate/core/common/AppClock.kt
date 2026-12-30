package com.three.tech.claimmate.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Abstraction over system time and calendar zone so domain rules and tests
 * can inject deterministic clocks without depending on static system time.
 */
interface AppClock {
    fun now(): Instant
    fun today(): LocalDate
    fun zoneId(): ZoneId
}

class SystemAppClock @Inject constructor() : AppClock {
    override fun now(): Instant = Instant.now()

    override fun today(): LocalDate = LocalDate.now(zoneId())

    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
