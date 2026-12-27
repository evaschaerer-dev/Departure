package com.eva.abfahrt.data.repo

import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.remote.mapper.toDeparture
import com.eva.abfahrt.data.remote.mapper.toJourney
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.JourneyRepository
import com.eva.abfahrt.domain.JourneyResult
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.coroutines.cancellation.CancellationException

/**
 * Lädt die Tafel der Haltestelle ab der Abfahrtszeit der Fahrt und sucht die
 * Fahrt darin. Die Halte stehen schon in der Tafel (`passList`), ein eigener
 * Endpunkt ist nicht nötig.
 *
 * Kein Offline-Cache: Der speichert keine Zwischenhalte.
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
            // Über dieselbe id wie auf der Tafel suchen, inklusive deren
            // Ersatz-id, falls die API keine Fahrtnummer liefert.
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
         * Schweizer Ortszeit, nicht die des Geräts: Die API rechnet in
         * Europe/Zurich, egal wo das Telefon gerade ist.
         */
        val DATETIME_FORMAT: DateTimeFormatter = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Europe/Zurich"))
    }
}
