package com.three.tech.claimmate.core.common

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Injectable coroutine dispatchers for IO, CPU-bound work, and main-thread UI updates.
 */
interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
    val main: CoroutineDispatcher
}
