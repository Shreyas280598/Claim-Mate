package com.three.tech.claimmate.core.common

import kotlinx.coroutines.CancellationException

/**
 * Typed domain result wrapper that avoids leaking raw platform or database exceptions to the UI.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Error(val error: DomainError) : AppResult<Nothing>
}

sealed interface DomainError {
    data class Validation(val fieldErrors: Map<String, ValidationReason>) : DomainError
    data object NotFound : DomainError
    data class Conflict(val reason: ConflictReason) : DomainError
    data class Storage(val reason: StorageReason) : DomainError
    data object PermissionRequired : DomainError
    data object Unexpected : DomainError
}

enum class ValidationReason {
    REQUIRED,
    INVALID_FORMAT,
    MUST_BE_POSITIVE,
    MUST_BE_NON_NEGATIVE,
    AMOUNT_OVERFLOW,
    EXCEEDS_EXPECTED_AMOUNT,
    INVALID_CURRENCY,
    INVALID_DATE_RANGE,
    INVALID_STATE_TRANSITION,
}

enum class ConflictReason {
    DUPLICATE_RECORD,
    HAS_LINKED_RECORDS,
    STALE_STATE,
}

enum class StorageReason {
    INSUFFICIENT_SPACE,
    UNSUPPORTED_FILE_TYPE,
    FILE_TOO_LARGE,
    CORRUPTED_OR_MISSING,
    IO_FAILURE,
}

inline fun <T> AppResult<T>.onSuccess(action: (T) -> Unit): AppResult<T> {
    if (this is AppResult.Success) action(value)
    return this
}

inline fun <T> AppResult<T>.onError(action: (DomainError) -> Unit): AppResult<T> {
    if (this is AppResult.Error) action(error)
    return this
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(value))
    is AppResult.Error -> this
}

/**
 * Executes [block], rethrowing [CancellationException] so structured concurrency cancellation is preserved.
 */
suspend inline fun <T> runCatchingDomain(
    crossinline mapError: (Throwable) -> DomainError = { DomainError.Unexpected },
    crossinline block: suspend () -> T,
): AppResult<T> = try {
    AppResult.Success(block())
} catch (ce: CancellationException) {
    throw ce
} catch (t: Throwable) {
    AppResult.Error(mapError(t))
}
