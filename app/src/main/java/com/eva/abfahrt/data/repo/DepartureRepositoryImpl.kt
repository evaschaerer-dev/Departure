package com.eva.abfahrt.data.repo

import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.remote.mapper.toDepartures
import com.eva.abfahrt.data.remote.mapper.toStation
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.DepartureResult
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class DepartureRepositoryImpl(
    private val api: TransportApi,
) : DepartureRepository {

    override suspend fun getDepartures(station: String): DepartureResult =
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
}
