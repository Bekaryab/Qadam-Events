package com.bekaryab.qadamevents.data.util

import kotlinx.coroutines.CancellationException

/**
 * Wraps a suspending data-layer call into [Result], preserving structured
 * concurrency by rethrowing [CancellationException] and optionally mapping
 * caught exceptions via [onError].
 */
internal suspend inline fun <T> safeCall(
    onError: (Exception) -> Exception = { it },
    block: suspend () -> T
): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    Result.failure(onError(error))
}
