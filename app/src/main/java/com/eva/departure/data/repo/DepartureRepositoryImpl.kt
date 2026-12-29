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
 * Lädt Abfahrten von der API und hält die letzte Tafel jeder Haltestelle in
 * Room vor. Kommt die API nicht durch, antwortet der Zwischenspeicher.
 */
class DepartureRepositoryImpl(
    private val api: TransportApi,
    private val cache: BoardCacheDao,
    /** Injiziert, damit Tests "jetzt" festlegen können. */
    private val clock: Clock = Clock.systemUTC(),
) : DepartureRepository {

    override suspend fun getDepartures(station: String): DepartureResult {
        val result = fetch(station)

        return when (result) {
            is DepartureResult.Success -> {
                store(result)
                result
            }

            // Die API hat geantwortet: Die Haltestelle gibt es nicht. Eine alte
            // Tafel unter diesem Namen wäre hier irreführend.
            is DepartureResult.Failure if result.error == DataError.NotFound -> result

            // Kein Netz oder Serverfehler: lieber alte Daten als gar keine.
            is DepartureResult.Failure -> fromCache(station) ?: result
        }
    }

    private suspend fun fetch(station: String): DepartureResult =
        try {
            val response = api.getStationboard(station)

            // Die API antwortet auch bei unbekannter Haltestelle mit HTTP 200,
            // setzt dann aber `station` auf null. Eine bekannte Haltestelle ohne
            // Abfahrten (nachts) liefert dagegen ein Objekt und eine leere Liste –
            // das ist ein gültiges Ergebnis, kein Fehler.
            when (val resolved = response.station?.toStation()) {
                null -> DepartureResult.Failure(DataError.NotFound)
                else -> DepartureResult.Success(resolved, response.toDepartures())
            }
        } catch (e: CancellationException) {
            // Kein Fehler, sondern ein abgebrochener Screen: muss weitergereicht
            // werden, sonst läuft die Coroutine-Absage ins Leere.
            throw e
        } catch (e: IOException) {
            DepartureResult.Failure(DataError.Network)
        } catch (e: Exception) {
            // HttpException (Statuscode ausserhalb 2xx) und SerializationException.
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

    /** `null`, wenn für diese Eingabe nichts gespeichert ist. */
    private suspend fun fromCache(station: String): DepartureResult.Success? {
        val board = cache.findBoard(station.trim()) ?: return null
        val now = clock.instant()

        val departures = cache.departuresOf(board.stationId)
            .map { it.toDeparture() }
            // Was schon weg ist, hilft niemandem. Massgebend ist die
            // erwartete Zeit inklusive Verspätung, nicht der Fahrplan.
            .filter { !it.actualDeparture.isBefore(now) }

        return DepartureResult.Success(
            station = board.toStation(),
            departures = departures,
            cachedAt = Instant.ofEpochMilli(board.fetchedAt),
        )
    }

    private companion object {
        /** Ältere Tafeln haben ohnehin keine kommenden Abfahrten mehr. */
        val MAX_CACHE_AGE: Duration = Duration.ofDays(1)
    }
}
