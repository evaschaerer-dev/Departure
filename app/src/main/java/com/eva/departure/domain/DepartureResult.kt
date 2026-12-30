package com.eva.departure.domain

import java.time.Instant

/**
 * Result of a departure query – either data or a [DataError].
 *
 * Replaces `kotlin.Result`, because that can only carry a `Throwable` in the
 * failure case. This way the error stays a value and not an exception.
 */
sealed interface DepartureResult {

    /**
     * [station] is the stop the API resolved the input to – with id and
     * canonical name. Searching for "bern" yields "Bern".
     *
     * [cachedAt] is `null` for freshly loaded data. Otherwise the API could
     * not be reached, and [departures] come from the cache – from that point
     * in time, without the connections that have left since.
     */
    data class Success(
        val station: Station,
        val departures: List<Departure>,
        val cachedAt: Instant? = null,
    ) : DepartureResult

    data class Failure(val error: DataError) : DepartureResult
}
