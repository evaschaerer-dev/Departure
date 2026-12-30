package com.eva.departure.data.repo

import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.mapper.toDeparture
import com.eva.departure.data.remote.mapper.toJourney
import com.eva.departure.domain.DataError
import com.eva.departure.domain.JourneyRepository
import com.eva.departure.domain.JourneyResult
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.coroutines.cancellation.CancellationException

/**
 * Loads the stop's board from the trip's departure time and looks for the
 * trip in it. The stops are already part of the board (`passList`), so no
 * separate endpoint is needed.
 *
 * No offline cache: it doesn't store intermediate stops.
 */
class JourneyRepositoryImpl(
    private val api: TransportApi,
) : JourneyRepository {

    override suspend fun getJourney(
        stationId: String,
        departureId: String,
        scheduledDeparture: Instant,
    ): JourneyResult =
        try {
            val response = api.getStationboardAt(
                stationId = stationId,
                datetime = DATETIME_FORMAT.format(scheduledDeparture),
            )
            // Search by the same id as on the board, including its fallback
            // id in case the API provides no trip number.
            val journey = response.stationboard
                .firstOrNull { it.toDeparture()?.id == departureId }
                ?.toJourney()

            when (journey) {
                null -> JourneyResult.Failure(DataError.NotFound)
                else -> JourneyResult.Success(journey)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            JourneyResult.Failure(DataError.Network)
        } catch (e: Exception) {
            JourneyResult.Failure(DataError.Unknown)
        }

    private companion object {
        /**
         * Swiss local time, not the device's: the API works in
         * Europe/Zurich, wherever the phone happens to be.
         */
        val DATETIME_FORMAT: DateTimeFormatter = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Europe/Zurich"))
    }
}
