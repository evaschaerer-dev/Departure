package com.eva.departure.domain

/**
 * Error cases when loading departures.
 *
 * Deliberately free of Retrofit: `IOException` and `HttpException` are
 * translated into these in the repository, so ViewModel and UI don't need to
 * know anything about the network stack.
 */
sealed interface DataError {

    /** No network, timeout or server unreachable. */
    data object Network : DataError

    /** Unknown stop or stop without a departure board. */
    data object NotFound : DataError

    /** Everything else: unexpected status code, unreadable response. */
    data object Unknown : DataError
}
