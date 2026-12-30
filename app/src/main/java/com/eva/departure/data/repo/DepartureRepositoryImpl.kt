package com.eva.departure.data.repo

import com.eva.departure.data.local.BoardCacheDao
import com.eva.departure.data.local.CachedBoardEntity
import com.eva.departure.data.local.toCachedEntity
import com.eva.departure.data.local.toDeparture
import com.eva.departure.data.local.toStation
import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.mapper.toDepartures
import com.eva.departure.data.remote.mapper.toStation
import com.eva.departure.domain.DataError
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.coroutines.cancellation.CancellationException

/**
 * Loads departures from the API and keeps the last board of every stop in
 * Room. If the API can't be reached, the cache answers.
 */
class DepartureRepositoryImpl(
    private val api: TransportApi,
    private val cache: BoardCacheDao,
    /** Injected so that tests can fix "now". */
    private val clock: Clock = Clock.systemUTC(),
) : DepartureRepository {

    override suspend fun getDepartures(station: String): DepartureResult {
        val result = fetch(station)

        return when (result) {
            is DepartureResult.Success -> {
                store(result)
                result
            }

            // The API answered: the stop doesn't exist. An old board under
            // this name would be misleading here.
            is DepartureResult.Failure if result.error == DataError.NotFound -> result

            // No network or server error: old data is better than none.
            is DepartureResult.Failure -> fromCache(station) ?: result
        }
    }

    private suspend fun fetch(station: String): DepartureResult =
        try {
            val response = api.getStationboard(station)

            // The API answers with HTTP 200 even for an unknown stop, but then
            // sets `station` to null. A known stop without departures (at
            // night), on the other hand, returns an object and an empty list –
            // that is a valid result, not an error.
            when (val resolved = response.station?.toStation()) {
                null -> DepartureResult.Failure(DataError.NotFound)
                else -> DepartureResult.Success(resolved, response.toDepartures())
            }
        } catch (e: CancellationException) {
            // Not an error but a cancelled screen: must be rethrown, otherwise
            // the coroutine cancellation goes nowhere.
            throw e
        } catch (e: IOException) {
            DepartureResult.Failure(DataError.Network)
        } catch (e: Exception) {
            // HttpException (status code outside 2xx) and SerializationException.
            DepartureResult.Failure(DataError.Unknown)
        }

    private suspend fun store(result: DepartureResult.Success) {
        val now = clock.instant()
        cache.replaceBoard(
            board = CachedBoardEntity(
                stationId = result.station.id,
                stationName = result.station.name,
                fetchedAt = now.toEpochMilli(),
            ),
            departures = result.departures.map { it.toCachedEntity(result.station.id) },
            deleteOlderThan = now.minus(MAX_CACHE_AGE).toEpochMilli(),
        )
    }

    /** `null` if nothing is stored for this input. */
    private suspend fun fromCache(station: String): DepartureResult.Success? {
        val board = cache.findBoard(station.trim()) ?: return null
        val now = clock.instant()

        val departures = cache.departuresOf(board.stationId)
            .map { it.toDeparture() }
            // What has already left helps nobody. What counts is the
            // expected time including delay, not the timetable.
            .filter { !it.actualDeparture.isBefore(now) }

        return DepartureResult.Success(
            station = board.toStation(),
            departures = departures,
            cachedAt = Instant.ofEpochMilli(board.fetchedAt),
        )
    }

    private companion object {
        /** Older boards have no upcoming departures left anyway. */
        val MAX_CACHE_AGE: Duration = Duration.ofDays(1)
    }
}
